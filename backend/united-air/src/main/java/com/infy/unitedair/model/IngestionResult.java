package com.infy.unitedair.model;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

public class IngestionResult {

    @JsonProperty("documentId")
    private String documentId;

    @JsonProperty("chunks_created")
    private int chunksCreated;

    @JsonProperty("ingestion_time_ms")
    private long ingestionTimeMs;

    @JsonProperty("metadata")
    private Map<String, Object> metadata;

    public IngestionResult(String documentId, int chunksCreated, long ingestionTimeMs, Map<String, Object> metadata) {
        this.documentId = documentId;
        this.chunksCreated = chunksCreated;
        this.ingestionTimeMs = ingestionTimeMs;
        this.metadata = metadata;
    }

    public String getDocumentId() {
        return documentId;
    }

    public int getChunksCreated() {
        return chunksCreated;
    }

    public long getIngestionTimeMs() {
        return ingestionTimeMs;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

}
