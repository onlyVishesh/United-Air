package com.infy.unitedair.controller;

import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight system health endpoint. Reports best-effort status of the vector
 * store; failures are reported as DOWN rather than throwing.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final VectorStore vectorStore;

    public HealthController(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("vectorStore", checkVectorStore());
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(body);
    }

    private String checkVectorStore() {
        try {
            vectorStore.similaritySearch(SearchRequest.builder().query("health").topK(1).build());
            return "CONNECTED";
        } catch (Exception e) {
            return "DOWN";
        }
    }
}
