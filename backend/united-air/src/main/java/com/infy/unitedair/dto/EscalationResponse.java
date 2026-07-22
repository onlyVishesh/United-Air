package com.infy.unitedair.dto;

public class EscalationResponse {
    private Long escalationId;
    private String status;
    private String target;
    private String message;

    public EscalationResponse() {
    }

    public EscalationResponse(Long escalationId, String status, String target, String message) {
        this.escalationId = escalationId;
        this.status = status;
        this.target = target;
        this.message = message;
    }

    public Long getEscalationId() {
        return escalationId;
    }

    public void setEscalationId(Long escalationId) {
        this.escalationId = escalationId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
