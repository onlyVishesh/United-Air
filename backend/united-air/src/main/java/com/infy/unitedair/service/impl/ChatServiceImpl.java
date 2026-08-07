package com.infy.unitedair.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.infy.unitedair.agents.OrchestratorAgent;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.ChatMessageDto;
import com.infy.unitedair.dto.ChatRequest;
import com.infy.unitedair.dto.ChatResponse;
import com.infy.unitedair.dto.FollowUpQuestion;
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.IntentResult;
import com.infy.unitedair.model.RequestAuditEntry;
import com.infy.unitedair.model.SynthesisResult;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.ChatService;
import com.infy.unitedair.service.IntentClassificationService;
import com.infy.unitedair.service.PiiRedactionService;
import com.infy.unitedair.service.RequestAuditService;
import com.infy.unitedair.service.SessionService;

/**
 * Chat orchestration entry point implementing the agentic routing pattern:
 * <ol>
 * <li>ensure a session UUID and redact PII;</li>
 * <li>classify intent (and clarify when confidence is low);</li>
 * <li>delegate to the {@link OrchestratorAgent}, which routes the query to the
 * Tools agent and/or the Knowledge (RAG) agent — in parallel or sequenced
 * when one depends on the other — and synthesises a single answer;</li>
 * <li>assemble the final {@link ChatResponse} with citations, tools used and
 * follow-up questions.</li>
 * </ol>
 */
@Service
public class ChatServiceImpl implements ChatService {

    private static final String ESCALATION_MESSAGE = "No matching policy found. Please contact your UnitedAir Customer Support Manager.";

    private static final double LOW_CONFIDENCE_GATE = 0.25;
    private static final int CONTEXT_RECENT_MESSAGES = 8;
    private static final int CONTEXT_MAX_CHARS = 2200;
    private static final int CONTEXT_PER_MESSAGE_MAX_CHARS = 280;

    private final PiiRedactionService piiRedactionService;
    private final IntentClassificationService intentClassificationService;
    private final SessionService sessionService;
    private final OrchestratorAgent orchestratorAgent;
    private final RequestAuditService requestAuditService;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final UserContext userContext;
    private final BiasChecker biasChecker;
    private final ContentSafetyFilter contentSafetyFilter;
    private final InjectionDetector injectionDetector;

    public ChatServiceImpl(PiiRedactionService piiRedactionService,
            IntentClassificationService intentClassificationService,
            SessionService sessionService,
            OrchestratorAgent orchestratorAgent,
            RequestAuditService requestAuditService,
            UserAccountRepository userAccountRepository,
            BookingRepository bookingRepository,
            UserContext userContext,
            BiasChecker biasChecker,
            ContentSafetyFilter contentSafetyFilter,
            InjectionDetector injectionDetector) {
        this.piiRedactionService = piiRedactionService;
        this.intentClassificationService = intentClassificationService;
        this.sessionService = sessionService;
        this.orchestratorAgent = orchestratorAgent;
        this.requestAuditService = requestAuditService;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.userContext = userContext;
        this.biasChecker = biasChecker;
        this.contentSafetyFilter = contentSafetyFilter;
        this.injectionDetector = injectionDetector;
    }

    @Override
    public ChatResponse handleChat(ChatRequest request) throws InterruptedException {
        String sessionId = sessionService.getOrCreate(request.getSessionId());

        String rawMessage = request.getMessage() == null ? "" : request.getMessage();
        sessionService.record(sessionId, "user", rawMessage);

        // Prompt-injection detection: block and record immediately
        try {
            if (injectionDetector != null && injectionDetector.isInjectionAttempt(rawMessage)) {
                RequestAuditEntry entry = new RequestAuditEntry();
                entry.setSessionId(sessionId);
                entry.setEvents(List.of("injection_blocked"));
                requestAuditService.record(entry);
                ChatResponse blocked = new ChatResponse();
                blocked.setSessionId(sessionId);
                blocked.setAnswer(injectionDetector.getBlockedMessage());
                blocked.setTimestamp(Instant.now().toString());
                return blocked;
            }
        } catch (Exception ignored) {

        }

        // Content safety filter: block harmful user requests
        try {
            if (contentSafetyFilter != null && contentSafetyFilter.shouldBlock(rawMessage)) {
                RequestAuditEntry entry = new RequestAuditEntry();
                entry.setSessionId(sessionId);
                entry.setEvents(List.of("input_blocked"));
                requestAuditService.record(entry);
                ChatResponse blocked = new ChatResponse();
                blocked.setSessionId(sessionId);
                blocked.setAnswer(contentSafetyFilter.getBlockedMessage());
                blocked.setTimestamp(Instant.now().toString());
                return blocked;
            }
        } catch (Exception ignored) {
        }

        // Fast-path: authenticated passenger asks for own bookings.
        if (isMyBookingsQuery(rawMessage)) {
            ChatResponse myBookings = myBookingsResponse(sessionId);
            sessionService.record(sessionId, "assistant", myBookings.getAnswer());
            return myBookings;
        }

        String priorContext = buildPriorContext(sessionId, CONTEXT_RECENT_MESSAGES);
        String contextualRawMessage = withContext(rawMessage, priorContext);

        List<String> events = new ArrayList<>();
        events.add("received: " + rawMessage);

        // Redact PII before it reaches intent classification and the KB/RAG path.
        String redactedMessage = piiRedactionService.redact(contextualRawMessage);
        events.add("redacted: " + redactedMessage);

        // Bias detection on the (redacted) user message — record event for auditing
        try {
            if (biasChecker != null && biasChecker.hasPotentialBias(redactedMessage)) {
                events.add("bias_detected: " + biasChecker.checkBias(redactedMessage));
            }
        } catch (Exception ignored) {
        }

        // Low-confidence intent -> ask clarifying questions before routing.
        IntentResult intentResult = intentClassificationService.classify(redactedMessage);

        events.add(String.format("intent_classified: id=%s confidence=%f", intentResult.getIntentId(),
                intentResult.getConfidence()));

        boolean tooShort = redactedMessage.split("\\s+").length < 2;
        if (intentResult.getConfidence() < LOW_CONFIDENCE_GATE && tooShort) {
            ChatResponse clarification = clarificationResponse(sessionId, intentResult);
            sessionService.record(sessionId, "assistant", clarification.getAnswer());

            // record audit for the request (clarification step)
            RequestAuditEntry entry = new RequestAuditEntry();
            entry.setSessionId(sessionId);
            entry.setIntentId(intentResult.getIntentId());
            entry.setConfidence(intentResult.getConfidence());
            entry.setEvents(events);
            requestAuditService.record(entry);

            return clarification;
        }

        // The Tools agent gets the raw message so it can extract identifiers (PNR,
        // flight, route, date); the KB path uses the redacted text.
        OrchestratorAgent.OrchestrationOutcome outcome = orchestratorAgent.orchestrate(sessionId,
                intentResult.getIntentId(), contextualRawMessage, redactedMessage, priorContext);

        // record routing plan
        if (outcome.plan() != null) {
            events.add("routing: plan=" + outcome.plan().getExecutionMode() + " useTools="
                    + outcome.plan().isUseToolsAgent() + " useKnowledge=" + outcome.plan().isUseKnowledgeAgent());
        }

        ChatResponse response = outcome.isEscalated()
                ? escalationResponse(sessionId)
                : buildResponse(sessionId, outcome);

        // tools and knowledge summary
        if (outcome.toolsResult() != null && outcome.toolsResult().getToolsUsed() != null) {
            events.add("tools: " + String.join(",", outcome.toolsResult().getToolsUsed()));
        } else {
            events.add("tools: none");
        }

        boolean ragPerformed = outcome.knowledgeResult() != null && outcome.knowledgeResult().getCitations() != null
                && !outcome.knowledgeResult().getCitations().isEmpty();
        events.add("rag: " + (ragPerformed ? "performed" : "none"));

        // Record the request audit as a single summary entry
        RequestAuditEntry entry = new RequestAuditEntry();
        entry.setSessionId(sessionId);
        entry.setIntentId(intentResult.getIntentId());
        entry.setConfidence(intentResult.getConfidence());
        if (outcome.plan() != null) {
            entry.setRoutingPlan(outcome.plan().toString());
            entry.setExecutionMode(outcome.plan().getExecutionMode().name());
        }
        if (outcome.toolsResult() != null && outcome.toolsResult().getToolsUsed() != null) {
            entry.setToolsCalled(new ArrayList<>(outcome.toolsResult().getToolsUsed()));
        }
        entry.setRagPerformed(ragPerformed);
        entry.setEvents(events);
        requestAuditService.record(entry);

        sessionService.record(sessionId, "assistant", response.getAnswer());
        return response;
    }

    private ChatResponse buildResponse(String sessionId, OrchestratorAgent.OrchestrationOutcome outcome) {
        SynthesisResult synthesis = outcome.synthesis();

        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setAnswer(synthesis.getAnswer());
        response.setEscalated(false);
        response.setTimestamp(Instant.now().toString());

        // Citations come from the Knowledge (RAG) agent.
        AgentResult knowledge = outcome.knowledgeResult();
        if (knowledge != null && knowledge.getCitations() != null) {
            response.setCitations(new ArrayList<>(knowledge.getCitations()));
        }

        // Tools used come from the Tools agent.
        AgentResult tools = outcome.toolsResult();
        if (tools != null && tools.getToolsUsed() != null) {
            response.setToolsUsed(new ArrayList<>(tools.getToolsUsed()));
        }

        response.setFollowUpQuestions(toFollowUps(synthesis.getFollowUpQuestions()));
        return response;
    }

    private ChatResponse clarificationResponse(String sessionId, IntentResult intentResult) {
        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setAnswer("I need a bit more information to help you.");
        response.setFollowUpQuestions(toFollowUps(intentResult.getFollowUpQuestions()));
        response.setEscalated(false);
        response.setTimestamp(Instant.now().toString());
        return response;
    }

    private ChatResponse escalationResponse(String sessionId) {
        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setAnswer(ESCALATION_MESSAGE);
        response.setEscalated(true);
        response.setToolsUsed(new ArrayList<>(List.of("EscalationFallback")));
        response.setTimestamp(Instant.now().toString());
        return response;
    }

    private List<FollowUpQuestion> toFollowUps(List<String> questions) {
        List<FollowUpQuestion> followUps = new ArrayList<>();
        if (questions == null || questions.isEmpty()) {
            return followUps;
        }

        Set<String> unique = new LinkedHashSet<>();
        for (String question : questions) {
            String transformed = transformToUserPrompt(question);
            if (transformed != null && !transformed.isBlank()) {
                unique.add(transformed);
            }
        }

        for (String prompt : unique) {
            followUps.add(new FollowUpQuestion(prompt));
        }
        return followUps;
    }

    private String transformToUserPrompt(String rawQuestion) {
        if (rawQuestion == null || rawQuestion.isBlank()) {
            return null;
        }

        String normalized = rawQuestion.trim()
                .replaceAll("^[\\\"'`]+|[\\\"'`]+$", "")
                .replaceAll("\\s+", " ")
                .replaceAll("[?.!]+$", "");

        String lower = normalized.toLowerCase(Locale.ROOT);
        if (lower.contains("check flight status")) {
            return "Show me flight status for one of my bookings";
        }
        if (lower.contains("specific pnr")) {
            return "Show booking details for PNR <PNR>";
        }
        if (lower.contains("login")) {
            return "Help me login to my account";
        }
        if (lower.contains("register")) {
            return "Register a new account for me";
        }
        if (lower.contains("search flights")) {
            return "Search flights from <ORIGIN> to <DESTINATION> on <DATE>";
        }
        if (lower.contains("baggage policy")) {
            return "Show me baggage policy details";
        }
        if (lower.contains("policy") || lower.contains("fare rule")) {
            return "Show fare rule details for booking class <CLASS>";
        }
        if (lower.startsWith("is there anything else")) {
            return "Show me booking details for PNR <PNR>";
        }

        String imperative = normalized
                .replaceAll("(?i)^would you like to\\s+", "")
                .replaceAll("(?i)^would you like\\s+", "")
                .replaceAll("(?i)^do you want to\\s+", "")
                .replaceAll("(?i)^do you want\\s+", "")
                .replaceAll("(?i)^can you\\s+", "")
                .replaceAll("(?i)^could you\\s+", "")
                .replaceAll("(?i)^please\\s+", "")
                .trim();

        if (imperative.isBlank()) {
            return null;
        }

        String lowerImperative = imperative.toLowerCase(Locale.ROOT);
        if (lowerImperative.startsWith("show")
                || lowerImperative.startsWith("check")
                || lowerImperative.startsWith("track")
                || lowerImperative.startsWith("update")
                || lowerImperative.startsWith("view")
                || lowerImperative.startsWith("get")
                || lowerImperative.startsWith("find")
                || lowerImperative.startsWith("help")
                || lowerImperative.startsWith("search")
                || lowerImperative.startsWith("cancel")
                || lowerImperative.startsWith("reschedule")) {
            return capitalizeFirst(imperative);
        }

        return "Show me " + imperative;
    }

    private String capitalizeFirst(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String buildPriorContext(String sessionId, int maxMessages) {
        List<ChatMessageDto> history = sessionService.history(sessionId);
        if (history == null || history.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        int endExclusive = Math.max(0, history.size() - 1); // exclude current message already recorded
        int start = Math.max(0, endExclusive - maxMessages);
        int omittedCount = start;

        if (omittedCount > 0) {
            sb.append("Earlier conversation turns omitted for compact context: ")
                    .append(omittedCount)
                    .append("\n");
        }

        String lastNormalized = null;
        String lastRole = null;
        int repeatCount = 1;
        for (int i = start; i < endExclusive; i++) {
            ChatMessageDto m = history.get(i);
            if (m == null || m.getContent() == null || m.getContent().isBlank()) {
                continue;
            }

            String role = m.getRole() == null ? "message" : m.getRole();
            String compact = compactMessage(m.getContent(), CONTEXT_PER_MESSAGE_MAX_CHARS);

            if (lastNormalized != null && lastNormalized.equals(compact) && lastRole != null && lastRole.equals(role)) {
                repeatCount++;
                continue;
            }

            if (lastNormalized != null) {
                sb.append(lastRole).append(": ").append(lastNormalized);
                if (repeatCount > 1) {
                    sb.append(" (repeated ").append(repeatCount).append("x)");
                }
                sb.append("\n");
                if (sb.length() >= CONTEXT_MAX_CHARS) {
                    sb.append("[context compacted due to length]");
                    break;
                }
            }

            lastRole = role;
            lastNormalized = compact;
            repeatCount = 1;
        }

        if (sb.length() < CONTEXT_MAX_CHARS && lastNormalized != null && lastRole != null) {
            sb.append(lastRole).append(": ").append(lastNormalized);
            if (repeatCount > 1) {
                sb.append(" (repeated ").append(repeatCount).append("x)");
            }
        }

        String compacted = sb.toString().trim();
        if (compacted.length() <= CONTEXT_MAX_CHARS) {
            return compacted;
        }
        return compacted.substring(0, CONTEXT_MAX_CHARS) + "... [context compacted]";
    }

    private String compactMessage(String content, int maxChars) {
        String normalized = content.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= maxChars) {
            return normalized;
        }
        return normalized.substring(0, maxChars) + "...";
    }

    private String withContext(String currentMessage, String priorContext) {
        if (priorContext == null || priorContext.isBlank()) {
            return currentMessage;
        }
        return "Conversation so far:\n" + priorContext + "\n\nCurrent user request:\n" + currentMessage;
    }

    private boolean isMyBookingsQuery(String message) {
        if (message == null) {
            return false;
        }
        String lower = message.toLowerCase(Locale.ROOT);
        return lower.contains("my bookings") || lower.contains("show my bookings")
                || lower.contains("show me my bookings");
    }

    private ChatResponse myBookingsResponse(String sessionId) {
        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setEscalated(false);
        response.setTimestamp(Instant.now().toString());
        response.setToolsUsed(new ArrayList<>(List.of("Booking Management Tool")));

        String username = userContext.username();
        if (username == null || username.isBlank()) {
            response.setAnswer("Please login to view your bookings.");
            response.setFollowUpQuestions(
                    toFollowUps(List.of("Would you like to login now?", "Do you want help with a specific PNR?")));
            return response;
        }

        UserAccount user = userAccountRepository.findByUsername(username).orElse(null);
        if (user == null) {
            response.setAnswer("User account not found.");
            response.setFollowUpQuestions(
                    toFollowUps(List.of("Would you like to register?", "Do you want to search flights instead?")));
            return response;
        }

        List<Booking> bookings = bookingRepository.findByUserUserId(user.getUserId());
        if (bookings.isEmpty()) {
            response.setAnswer("No bookings found for your account.");
            response.setFollowUpQuestions(
                    toFollowUps(List.of("Would you like to search flights?", "Do you want baggage policy details?")));
            return response;
        }

        StringBuilder answer = new StringBuilder("Your bookings: ");
        for (int i = 0; i < bookings.size(); i++) {
            if (i > 0) {
                answer.append(", ");
            }
            answer.append(bookings.get(i).getPnr());
        }
        response.setAnswer(answer.toString());
        response.setFollowUpQuestions(toFollowUps(List.of("Do you want details for a specific PNR?",
                "Would you like to check flight status for one of these bookings?")));
        return response;
    }
}
