package com.infy.unitedair.dto;

/**
 * Simplified chat request. Only a session id (optional) and the free-text
 * message are accepted — any identifiers the assistant needs (PNR, flight
 * number, route, dates) are extracted from the message itself.
 */
public class ChatRequest {
    private String sessionId;
    private String message;

    public ChatRequest() {}

    public ChatRequest(String sessionId, String message) {
        this.sessionId = sessionId;
        this.message = message;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
