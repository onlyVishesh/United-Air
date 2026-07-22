package com.infy.unitedair.dto;

import java.time.Instant;

/**
 * A single turn in a conversation history (user or assistant message).
 */
public class ChatMessageDto {
    private String role;
    private String content;
    private String timestamp;

    public ChatMessageDto() {}

    public ChatMessageDto(String role, String content) {
        this.role = role;
        this.content = content;
        this.timestamp = Instant.now().toString();
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
