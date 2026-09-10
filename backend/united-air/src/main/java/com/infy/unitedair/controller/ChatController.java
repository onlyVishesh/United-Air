package com.infy.unitedair.controller;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.ChatRequest;
import com.infy.unitedair.dto.ChatResponse;
import com.infy.unitedair.service.AuditService;
import com.infy.unitedair.service.ChatService;
import com.infy.unitedair.service.RequestAuditService;
import com.infy.unitedair.service.SessionService;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;
    private final SessionService sessionService;
    private final UserContext userContext;
    private final RequestAuditService requestAuditService;
    private final AuditService auditService;

    public ChatController(ChatService chatService, SessionService sessionService, UserContext userContext,
            RequestAuditService requestAuditService, AuditService auditService) {
        this.chatService = chatService;
        this.sessionService = sessionService;
        this.userContext = userContext;
        this.requestAuditService = requestAuditService;
        this.auditService = auditService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) throws InterruptedException {
        ChatResponse response = chatService.handleChat(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/chat/async", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatAsync(@RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(0L);
        final String currentUserId = userContext.userId();
        final String currentUsername = userContext.username();
        final String currentRole = userContext.role();

        CompletableFuture.runAsync(() -> {
            try {
                userContext.bind(currentUserId, currentUsername, currentRole);
                ChatResponse response = chatService.handleChat(request);

                String answer = response.getAnswer() == null ? "" : response.getAnswer();
                String[] tokens = answer.split("\\s+");
                for (String token : tokens) {
                    if (token == null || token.isBlank()) {
                        continue;
                    }
                    emitter.send(SseEmitter.event().name("token").data(token));
                }

                Map<String, Object> donePayload = new LinkedHashMap<>();
                donePayload.put("sessionId", response.getSessionId());
                donePayload.put("answer", response.getAnswer());
                donePayload.put("citations", response.getCitations());
                donePayload.put("followUpQuestions", response.getFollowUpQuestions());
                donePayload.put("toolsUsed", response.getToolsUsed());
                donePayload.put("timestamp", response.getTimestamp());
                donePayload.put("escalated", response.isEscalated());

                emitter.send(SseEmitter.event().name("done").data(donePayload));
                emitter.complete();
            } catch (IOException | InterruptedException e) {
                try {
                    emitter.send(SseEmitter.event().name("error").data("Streaming failed: " + e.getMessage()));
                } catch (IOException ignored) {
                    // ignore secondary transport errors
                }
                emitter.completeWithError(e);
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event().name("error").data("Unexpected error: " + e.getMessage()));
                } catch (IOException ignored) {
                    // ignore secondary transport errors
                }
                emitter.completeWithError(e);
            } finally {
                userContext.clear();
            }
        });

        return emitter;
    }

    @GetMapping("/audit/{sessionId}")
    public ResponseEntity<?> history(@PathVariable String sessionId) {
        if (!isStaffOrAdmin()) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied. Audit trail read is restricted to AIRLINE_STAFF and ADMIN."));
        }
        Map<String, Object> out = new LinkedHashMap<>();

        // session chat history
        out.put("sessionHistory", sessionService.history(sessionId));

        // request-level audits (orchestration, routing plan, tools called, events)
        try {
            out.put("requestAudits", requestAuditService == null ? List.of() : requestAuditService.query(sessionId));
        } catch (Exception e) {
            out.put("requestAudits", List.of());
        }

        // tool-level audit entries (individual tool invocations)
        try {
            out.put("toolAudits", auditService == null ? List.of() : auditService.query(sessionId, null, null, null));
        } catch (Exception e) {
            out.put("toolAudits", List.of());
        }

        return ResponseEntity.ok(out);
    }

    @GetMapping("/audit")
    public ResponseEntity<?> allHistory() {
        if (!isStaffOrAdmin()) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Access denied. Audit trail read is restricted to AIRLINE_STAFF and ADMIN."));
        }
        return ResponseEntity.ok(sessionService.allHistories());
    }

    @DeleteMapping("/audit/{sessionId}")
    public ResponseEntity<?> endSession(@PathVariable String sessionId) {
        if (!isStaffOrAdmin()) {
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Access denied. Audit trail delete is restricted to AIRLINE_STAFF and ADMIN."));
        }
        sessionService.clear(sessionId);
        return ResponseEntity.noContent().build();
    }

    private boolean isStaffOrAdmin() {
        String role = userContext.role();
        return role != null && ("AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role));
    }
}
