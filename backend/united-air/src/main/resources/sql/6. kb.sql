-- Schema for KB document registry and simple chunk excerpts
-- Keeps a record of ingested documents and a small excerpt per chunk

CREATE TABLE IF NOT EXISTS kb_documents (
  document_id VARCHAR(128) PRIMARY KEY,
  file_name VARCHAR(512) NOT NULL,
  doc_type VARCHAR(128),
  audience VARCHAR(64),
  version VARCHAR(64),
  chunks_created INT NOT NULL DEFAULT 0,
  ingested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS kb_chunks (
  chunk_id VARCHAR(128) PRIMARY KEY,
  document_id VARCHAR(128) NOT NULL,
  chunk_index INT NOT NULL,
  excerpt TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (document_id) REFERENCES kb_documents(document_id) ON DELETE CASCADE
);
