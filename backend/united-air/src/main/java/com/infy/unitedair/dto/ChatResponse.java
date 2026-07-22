package com.infy.unitedair.dto;

import com.infy.unitedair.model.Citation;
import java.util.ArrayList;
import java.util.List;

public class ChatResponse {
    private String sessionId;
    private String answer;
    private List<Citation> citations = new ArrayList<>();
    private List<FollowUpQuestion> followUpQuestions = new ArrayList<>();
    private List<String> toolsUsed = new ArrayList<>();
    private String timestamp;
    private boolean escalated;

    public ChatResponse() {}

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<Citation> getCitations() {
        return citations;
    }

    public void setCitations(List<Citation> citations) {
        this.citations = citations;
    }

    public List<FollowUpQuestion> getFollowUpQuestions() {
        return followUpQuestions;
    }

    public void setFollowUpQuestions(List<FollowUpQuestion> followUpQuestions) {
        this.followUpQuestions = followUpQuestions;
    }

    public List<String> getToolsUsed() {
        return toolsUsed;
    }

    public void setToolsUsed(List<String> toolsUsed) {
        this.toolsUsed = toolsUsed;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isEscalated() {
        return escalated;
    }

    public void setEscalated(boolean escalated) {
        this.escalated = escalated;
    }
}
