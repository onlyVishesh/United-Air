package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.model.ChatModel;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.tools.BookingManagementTool;
import com.infy.unitedair.tools.CheckInStatusTool;
import com.infy.unitedair.tools.EscalationTool;
import com.infy.unitedair.tools.FlightSearchTool;
import com.infy.unitedair.tools.ToolCallTracker;

@ExtendWith(MockitoExtension.class)
class ToolsAgentTest {

    @Mock
    private ChatModel chatModel;
    @Mock
    private FlightSearchTool flightSearchTool;
    @Mock
    private BookingManagementTool bookingManagementTool;
    @Mock
    private CheckInStatusTool checkInStatusTool;
    @Mock
    private EscalationTool escalationTool;
    @Mock
    private ToolCallTracker toolCallTracker;
    @Mock
    private AuditContext auditContext;
    @Mock
    private UserContext userContext;
    @Mock
    private LlmExecutor llmExecutor;

    private ToolsAgent agent;

    @BeforeEach
    void setUp() {
        agent = new ToolsAgent(chatModel, flightSearchTool, bookingManagementTool, checkInStatusTool,
                escalationTool, toolCallTracker, auditContext, userContext, llmExecutor);
        lenient().when(userContext.role()).thenReturn("PASSENGER");
    }

    @Test
    void execute_success_returnsToolsUsed() {
        doReturn("Flight UA401 is on time.").when(llmExecutor).call(any());
        when(toolCallTracker.snapshot()).thenReturn(List.of("Check-In Status Tool"));

        AgentResult r = agent.execute("sess-1", "status of UA401", null);

        assertThat(r.isEmpty()).isFalse();
        assertThat(r.getText()).contains("on time");
        assertThat(r.getToolsUsed()).contains("Check-In Status Tool");
    }

    @Test
    void execute_noToolFired_markedEmpty() {
        doReturn("Some answer without tools").when(llmExecutor).call(any());
        when(toolCallTracker.snapshot()).thenReturn(List.of());

        AgentResult r = agent.execute("sess-1", "hi", null);

        assertThat(r.isEmpty()).isTrue();
    }

    @Test
    void execute_blankContent_returnsNoResult() {
        doReturn("  ").when(llmExecutor).call(any());

        AgentResult r = agent.execute("sess-1", "q", "prior");

        assertThat(r.getText()).isEqualTo("NO_RESULT");
        assertThat(r.isEmpty()).isTrue();
    }

    @Test
    void execute_exception_returnsNoResult() {
        doThrow(new RuntimeException("boom")).when(llmExecutor).call(any());

        AgentResult r = agent.execute("sess-1", "q", null);

        assertThat(r.getText()).isEqualTo("NO_RESULT");
        assertThat(r.isEmpty()).isTrue();
    }
}
