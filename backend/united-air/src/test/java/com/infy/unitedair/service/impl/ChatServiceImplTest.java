package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.infy.unitedair.agents.OrchestratorAgent;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.ChatRequest;
import com.infy.unitedair.dto.ChatResponse;
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.Citation;
import com.infy.unitedair.model.IntentResult;
import com.infy.unitedair.model.RoutingPlan;
import com.infy.unitedair.model.SynthesisResult;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.IntentClassificationService;
import com.infy.unitedair.service.PiiRedactionService;
import com.infy.unitedair.service.RequestAuditService;
import com.infy.unitedair.service.SessionService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatServiceImplTest {

    @Mock
    private PiiRedactionService piiRedactionService;
    @Mock
    private IntentClassificationService intentClassificationService;
    @Mock
    private SessionService sessionService;
    @Mock
    private OrchestratorAgent orchestratorAgent;
    @Mock
    private RequestAuditService requestAuditService;
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private UserContext userContext;
    @Mock
    private BiasChecker biasChecker;
    @Mock
    private ContentSafetyFilter contentSafetyFilter;
    @Mock
    private InjectionDetector injectionDetector;

    @InjectMocks
    private ChatServiceImpl chatService;

    @BeforeEach
    void setUp() {
        when(sessionService.getOrCreate(any())).thenReturn("sess-1");
        when(sessionService.history(anyString())).thenReturn(List.of());
        when(piiRedactionService.redact(anyString())).thenAnswer(inv -> inv.getArgument(0));
        when(injectionDetector.isInjectionAttempt(anyString())).thenReturn(false);
        when(contentSafetyFilter.shouldBlock(anyString())).thenReturn(false);
        when(biasChecker.hasPotentialBias(anyString())).thenReturn(false);
    }

    private ChatRequest req(String msg) {
        return new ChatRequest(null, msg);
    }

    @Test
    void injectionAttempt_blocked() throws InterruptedException {
        when(injectionDetector.isInjectionAttempt("hack this")).thenReturn(true);
        when(injectionDetector.getBlockedMessage()).thenReturn("[Security] blocked");

        ChatResponse r = chatService.handleChat(req("hack this"));

        assertThat(r.getAnswer()).isEqualTo("[Security] blocked");
        verify(requestAuditService).record(any());
    }

    @Test
    void contentUnsafe_blocked() throws InterruptedException {
        when(contentSafetyFilter.shouldBlock("make a bomb")).thenReturn(true);
        when(contentSafetyFilter.getBlockedMessage()).thenReturn("[Blocked] unsafe");

        ChatResponse r = chatService.handleChat(req("make a bomb"));

        assertThat(r.getAnswer()).isEqualTo("[Blocked] unsafe");
    }

    @Test
    void myBookings_notLoggedIn_promptsLogin() throws InterruptedException {
        when(userContext.username()).thenReturn(null);

        ChatResponse r = chatService.handleChat(req("show my bookings"));

        assertThat(r.getAnswer()).contains("Please login");
        assertThat(r.getToolsUsed()).contains("Booking Management Tool");
    }

    @Test
    void myBookings_userNotFound() throws InterruptedException {
        when(userContext.username()).thenReturn("alice");
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.empty());

        ChatResponse r = chatService.handleChat(req("my bookings"));

        assertThat(r.getAnswer()).contains("User account not found");
    }

    @Test
    void myBookings_empty() throws InterruptedException {
        UserAccount u = new UserAccount();
        u.setUserId("USR-1");
        when(userContext.username()).thenReturn("alice");
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.of(u));
        when(bookingRepository.findByUserUserId("USR-1")).thenReturn(List.of());

        ChatResponse r = chatService.handleChat(req("my bookings"));

        assertThat(r.getAnswer()).contains("No bookings found");
    }

    @Test
    void myBookings_listsPnrs() throws InterruptedException {
        UserAccount u = new UserAccount();
        u.setUserId("USR-1");
        Booking b = new Booking();
        b.setPnr("PNR001");
        when(userContext.username()).thenReturn("alice");
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.of(u));
        when(bookingRepository.findByUserUserId("USR-1")).thenReturn(List.of(b));

        ChatResponse r = chatService.handleChat(req("show me my bookings"));

        assertThat(r.getAnswer()).contains("PNR001");
    }

    @Test
    void lowConfidenceAndShort_clarifies() throws InterruptedException {
        IntentResult intent = new IntentResult("unknown", 0.1);
        intent.addFollowUp("Would you like to search flights?");
        when(intentClassificationService.classify(anyString())).thenReturn(intent);

        ChatResponse r = chatService.handleChat(req("hi"));

        assertThat(r.getAnswer()).contains("I need a bit more information");
        assertThat(r.getFollowUpQuestions()).isNotEmpty();
    }

    @Test
    void normalOrchestration_buildsResponse() throws InterruptedException {
        IntentResult intent = new IntentResult("baggage_policy", 0.9);
        when(intentClassificationService.classify(anyString())).thenReturn(intent);

        SynthesisResult synthesis = new SynthesisResult();
        synthesis.setAnswer("Baggage allowance is 15kg.");
        synthesis.setFollowUpQuestions(List.of("Show me baggage policy details"));

        AgentResult tools = new AgentResult("TOOLS", "tool output");
        tools.setEmpty(false);
        tools.setToolsUsed(List.of("Flight Search Tool"));

        AgentResult knowledge = new AgentResult("KNOWLEDGE", "kb output");
        knowledge.setEmpty(false);
        knowledge.getCitations().add(new Citation(1, "KB-AIR-003", "Baggage", 0.9));

        RoutingPlan plan = new RoutingPlan();
        plan.setUseToolsAgent(true);
        plan.setUseKnowledgeAgent(true);
        plan.setExecutionMode(RoutingPlan.ExecutionMode.PARALLEL);

        OrchestratorAgent.OrchestrationOutcome outcome =
                new OrchestratorAgent.OrchestrationOutcome(synthesis, tools, knowledge, plan);
        when(orchestratorAgent.orchestrate(eq("sess-1"), eq("baggage_policy"), anyString(), anyString(), any()))
                .thenReturn(outcome);

        ChatResponse r = chatService.handleChat(req("what is my baggage allowance"));

        assertThat(r.getAnswer()).isEqualTo("Baggage allowance is 15kg.");
        assertThat(r.isEscalated()).isFalse();
        assertThat(r.getToolsUsed()).contains("Flight Search Tool");
        assertThat(r.getCitations()).hasSize(1);
        assertThat(r.getFollowUpQuestions()).isNotEmpty();
        verify(requestAuditService).record(any());
    }

    @Test
    void orchestration_escalatesWhenEmpty() throws InterruptedException {
        IntentResult intent = new IntentResult("unknown_policy", 0.8);
        when(intentClassificationService.classify(anyString())).thenReturn(intent);

        SynthesisResult synthesis = new SynthesisResult();
        synthesis.setAnswer("nothing");
        RoutingPlan plan = new RoutingPlan();
        plan.setExecutionMode(RoutingPlan.ExecutionMode.SINGLE);

        OrchestratorAgent.OrchestrationOutcome outcome =
                new OrchestratorAgent.OrchestrationOutcome(synthesis, null, null, plan);
        when(orchestratorAgent.orchestrate(anyString(), anyString(), anyString(), anyString(), any()))
                .thenReturn(outcome);

        ChatResponse r = chatService.handleChat(req("some obscure unanswerable policy question"));

        assertThat(r.isEscalated()).isTrue();
        assertThat(r.getAnswer()).contains("No matching policy found");
    }
}
