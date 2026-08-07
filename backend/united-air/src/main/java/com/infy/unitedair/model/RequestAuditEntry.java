package com.infy.unitedair.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class RequestAuditEntry {

    private long id;
    private String sessionId;
    private String timestamp = Instant.now().toString();

    private String intentId;
    private double confidence;

    private String routingPlan;
    private String executionMode;

    private List<String> toolsCalled = new ArrayList<>();
    private boolean ragPerformed = false;

    private List<String> events = new ArrayList<>();

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getIntentId() {
        return intentId;
    }

    public void setIntentId(String intentId) {
        this.intentId = intentId;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public String getRoutingPlan() {
        return routingPlan;
    }

    public void setRoutingPlan(String routingPlan) {
        this.routingPlan = routingPlan;
    }

    public String getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(String executionMode) {
        this.executionMode = executionMode;
    }

    public List<String> getToolsCalled() {
        return toolsCalled;
    }

    public void setToolsCalled(List<String> toolsCalled) {
        this.toolsCalled = toolsCalled;
    }

    public boolean isRagPerformed() {
        return ragPerformed;
    }

    public void setRagPerformed(boolean ragPerformed) {
        this.ragPerformed = ragPerformed;
    }

    public List<String> getEvents() {
        return events;
    }

    public void setEvents(List<String> events) {
        this.events = events;
    }
}
