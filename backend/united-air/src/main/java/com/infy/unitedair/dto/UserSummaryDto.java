package com.infy.unitedair.dto;

public class UserSummaryDto {

    private String userId;
    private String username;
    private String role;

    public UserSummaryDto() {}

    public UserSummaryDto(String userId, String username, String role) {
        this.userId = userId;
        this.username = username;
        this.role = role;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
