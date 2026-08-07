package com.infy.unitedair.model;

import java.util.ArrayList;
import java.util.List;

public class IntentResult {
    private String intentId;
    private double confidence;
    private List<String> followUpQuestions = new ArrayList<>();

    public IntentResult() {}

    public IntentResult(String intentId, double confidence) {
        this.intentId = intentId;
        this.confidence = confidence;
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

    public List<String> getFollowUpQuestions() {
        return followUpQuestions;
    }

    public void setFollowUpQuestions(List<String> followUpQuestions) {
        this.followUpQuestions = followUpQuestions;
    }

    public void addFollowUp(String q) { this.followUpQuestions.add(q); }
}
