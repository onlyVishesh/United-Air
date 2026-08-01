package com.infy.unitedair.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.ai.document.Document;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.infy.unitedair.dto.KBDocumentInfo;

/**
 * Database-backed registry of ingested knowledge-base documents. This persists
 * KB inventory across restarts and keeps source file metadata for vector-chunk
 * purge operations.
 */
@Component
public class KBDocumentRegistry {

    private final JdbcTemplate jdbcTemplate;

    public KBDocumentRegistry(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS kb_documents (
                  document_id VARCHAR(128) PRIMARY KEY,
                  file_name VARCHAR(512) NOT NULL,
                  doc_type VARCHAR(128),
                  audience VARCHAR(64),
                  version VARCHAR(64),
                  chunks_created INT NOT NULL DEFAULT 0,
                  ingested_at DATETIME NOT NULL,
                  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
                )
                """);
                // Create a simple chunks table to keep small excerpts for each chunk
                this.jdbcTemplate.execute("""
                                CREATE TABLE IF NOT EXISTS kb_chunks (
                                    chunk_id VARCHAR(128) PRIMARY KEY,
                                    document_id VARCHAR(128) NOT NULL,
                                    chunk_index INT NOT NULL,
                                    excerpt TEXT,
                                    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    FOREIGN KEY (document_id) REFERENCES kb_documents(document_id) ON DELETE CASCADE
                                )
                                """);
    }

    public void register(KBDocumentInfo info) {
        if (info == null || info.getDocumentId() == null || info.getDocumentId().isBlank()) {
            return;
        }

        String status = info.getStatus() == null || info.getStatus().isBlank() ? "ACTIVE" : info.getStatus();
        Timestamp ingestedAt = parseTimestamp(info.getIngestedAt());

        jdbcTemplate.update("""
                INSERT INTO kb_documents
                (document_id, file_name, doc_type, audience, version, chunks_created, ingested_at, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                  file_name = VALUES(file_name),
                  doc_type = VALUES(doc_type),
                  audience = VALUES(audience),
                  version = VALUES(version),
                  chunks_created = VALUES(chunks_created),
                  ingested_at = VALUES(ingested_at),
                  status = VALUES(status)
                """,
                info.getDocumentId(),
                info.getFileName(),
                info.getDocType(),
                info.getAudience(),
                info.getVersion(),
                info.getChunksCreated(),
                ingestedAt,
                status);
    }

    /**
     * Register a document and persist small excerpts for each chunk.
     */
    public void register(KBDocumentInfo info, List<Document> chunks) {
        // Insert/update the document row first
        register(info);
        if (info == null || info.getDocumentId() == null || info.getDocumentId().isBlank()) {
            return;
        }

        // Remove any existing chunks for this document and insert new excerpts
        jdbcTemplate.update("DELETE FROM kb_chunks WHERE document_id = ?", info.getDocumentId());

        int idx = 0;
        for (Document d : chunks) {
            idx++;
            String chunkId = UUID.randomUUID().toString();
            String text = d == null || d.getText() == null ? "" : d.getText();
            String excerpt = text.length() <= 1000 ? text : text.substring(0, 1000);
            jdbcTemplate.update(
                    "INSERT INTO kb_chunks (chunk_id, document_id, chunk_index, excerpt, created_at) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)",
                    chunkId, info.getDocumentId(), idx, excerpt);
        }
    }

    public List<KBDocumentInfo> list() {
        return jdbcTemplate.query(
                """
                        SELECT document_id, file_name, doc_type, audience, version, chunks_created, ingested_at, status
                        FROM kb_documents
                        ORDER BY ingested_at DESC
                        """,
                this::mapRow);
    }

    public KBDocumentInfo get(String documentId) {
        try {
            return jdbcTemplate.queryForObject(
                    """
                            SELECT document_id, file_name, doc_type, audience, version, chunks_created, ingested_at, status
                            FROM kb_documents
                            WHERE document_id = ?
                            """,
                    this::mapRow,
                    documentId);
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }

    public KBDocumentInfo remove(String documentId) {
        KBDocumentInfo existing = get(documentId);
        if (existing == null) {
            return null;
        }
        jdbcTemplate.update("DELETE FROM kb_documents WHERE document_id = ?", documentId);
        return existing;
    }

    private KBDocumentInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
        KBDocumentInfo info = new KBDocumentInfo();
        info.setDocumentId(rs.getString("document_id"));
        info.setFileName(rs.getString("file_name"));
        info.setDocType(rs.getString("doc_type"));
        info.setAudience(rs.getString("audience"));
        info.setVersion(rs.getString("version"));
        info.setChunksCreated(rs.getInt("chunks_created"));

        Timestamp ts = rs.getTimestamp("ingested_at");
        info.setIngestedAt(ts == null ? Instant.now().toString() : ts.toInstant().toString());
        info.setStatus(rs.getString("status"));
        return info;
    }

    private Timestamp parseTimestamp(String value) {
        if (value == null || value.isBlank()) {
            return Timestamp.from(Instant.now());
        }
        try {
            return Timestamp.from(Instant.parse(value));
        } catch (Exception ignored) {
            return Timestamp.from(Instant.now());
        }
    }
}
