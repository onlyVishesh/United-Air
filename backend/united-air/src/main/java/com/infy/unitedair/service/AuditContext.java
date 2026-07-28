package com.infy.unitedair.service;

import org.springframework.stereotype.Component;

/**
 * Thread-scoped holder for the current session id and actor role so tools can
 * attribute their audit entries without threading these values through every
 * tool signature. The Tools agent binds this on the exact thread that will
 * execute the tool calls (including async worker threads in parallel mode).
 */
@Component
public class AuditContext {

    private static final ThreadLocal<String> SESSION_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> ACTOR_ROLE = new ThreadLocal<>();

    public void bind(String sessionId, String actorRole) {
        SESSION_ID.set(sessionId);
        ACTOR_ROLE.set(actorRole);
    }

    public String sessionId() {
        return SESSION_ID.get();
    }

    public String actorRole() {
        String role = ACTOR_ROLE.get();
        return role == null ? "PASSENGER" : role;
    }

    public void clear() {
        SESSION_ID.remove();
        ACTOR_ROLE.remove();
    }
}
