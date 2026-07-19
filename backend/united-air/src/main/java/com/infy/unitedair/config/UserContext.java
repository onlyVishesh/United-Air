package com.infy.unitedair.config;

import org.springframework.stereotype.Component;

@Component
public class UserContext {

    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();

    public void bind(String userId, String username, String role) {
        USER_ID.set(userId);
        USERNAME.set(username);
        ROLE.set(role);
    }

    public String userId() {
        return USER_ID.get();
    }

    public String username() {
        return USERNAME.get();
    }

    public String role() {
        return ROLE.get();
    }

    public void clear() {
        USER_ID.remove();
        USERNAME.remove();
        ROLE.remove();
    }
}
