package com.infy.unitedair.dto;

/**
 * Represents conversation volume metrics for a specific day.
 */
public class ConversationMetricDto {

    private String day;
    private int conversations;

    public ConversationMetricDto(String day, int conversations) {
        this.day = day;
        this.conversations = conversations;
    }

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = day;
    }

    public int getConversations() {
        return conversations;
    }

    public void setConversations(int conversations) {
        this.conversations = conversations;
    }
}
