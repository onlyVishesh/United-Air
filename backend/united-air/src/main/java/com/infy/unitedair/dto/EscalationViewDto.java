package com.infy.unitedair.dto;

import java.time.LocalDateTime;

public class EscalationViewDto {
    private Long escalationId;
    private String passengerUserId;
    private String raisedByUserId;
    private String pnr;
    private String issueType;
    private String summary;
    private String conversationHistory;
    private String target;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getEscalationId() {
        return escalationId;
    }

    public void setEscalationId(Long escalationId) {
        this.escalationId = escalationId;
    }

    public String getPassengerUserId() {
        return passengerUserId;
    }

    public void setPassengerUserId(String passengerUserId) {
        this.passengerUserId = passengerUserId;
    }

    public String getRaisedByUserId() {
        return raisedByUserId;
    }

    public void setRaisedByUserId(String raisedByUserId) {
        this.raisedByUserId = raisedByUserId;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public String getIssueType() {
        return issueType;
    }

    public void setIssueType(String issueType) {
        this.issueType = issueType;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getConversationHistory() {
        return conversationHistory;
    }

    public void setConversationHistory(String conversationHistory) {
        this.conversationHistory = conversationHistory;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
