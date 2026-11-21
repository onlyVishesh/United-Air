package com.infy.unitedair.controller;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.KBDocumentInfo;
import com.infy.unitedair.model.IngestionResult;
import com.infy.unitedair.service.KBDocumentRegistry;
import com.infy.unitedair.service.KBService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Knowledge Base management endpoints.
 */
@RestController
@RequestMapping("/api/kb")
public class KBController {

    private static final String PDF = "application/pdf";
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final String MARKDOWN = "text/markdown";
    private static final String TEXT_PLAIN = "text/plain";

    private final KBService kbService;
    private final KBDocumentRegistry documentRegistry;
    private final UserContext userContext;

    public KBController(KBService kbService, KBDocumentRegistry documentRegistry, UserContext userContext) {
        this.kbService = kbService;
        this.documentRegistry = documentRegistry;
        this.userContext = userContext;
    }

    @PostMapping(value = "/ingest", consumes = { "multipart/form-data" })
    public ResponseEntity<?> ingest(@RequestPart("file") MultipartFile file,
                                    @RequestParam(value = "docType", required = false) String docType,
                                    @RequestParam(value = "audience", required = false) String audience,
                                    @RequestParam(value = "version", required = false) String version) {
        String role = userContext.role();
        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied. KB ingestion is restricted to Admin role users."));
        }
        String fileType = file.getContentType();
        String originalName = file.getOriginalFilename();
        boolean isMarkdown = MARKDOWN.equals(fileType)
                || TEXT_PLAIN.equals(fileType)
                || (originalName != null && originalName.toLowerCase().endsWith(".md"));
        try {
            if (PDF.equals(fileType)) {
                IngestionResult result = kbService.ingestPDF(file, docType, audience, version);
                return ResponseEntity.status(201).body(result);
            } else if (DOCX.equals(fileType)) {
                IngestionResult result = kbService.ingestDOCX(file, docType, audience, version);
                return ResponseEntity.status(201).body(result);
            } else if (isMarkdown) {
                IngestionResult result = kbService.ingestMarkdown(file, docType, audience, version);
                return ResponseEntity.status(201).body(result);
            }
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Unsupported file type", "message", "Only PDF, DOCX, and Markdown (.md) are supported: " + fileType));
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of("error", "Ingestion failed", "message", String.valueOf(e.getMessage())));
        }
    }

    @GetMapping("/documents")
    public ResponseEntity<?> listDocuments() {
        String role = userContext.role();
        if (!("AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role))) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied. Listing KB documents requires AIRLINE_STAFF or ADMIN role."));
        }
        List<KBDocumentInfo> docs = documentRegistry.list();
        return ResponseEntity.ok(docs);
    }

    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<?> deleteDocument(@PathVariable String documentId) {
        String role = userContext.role();
        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied. Deleting KB documents requires Admin role."));
        }
        boolean removed = kbService.deleteDocument(documentId);
        if (!removed) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "Not found", "message", "No KB document with id " + documentId));
        }
        return ResponseEntity.noContent().build();
    }
}
