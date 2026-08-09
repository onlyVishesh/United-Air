package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.client.ChatClient;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.RoutingPlan;

@ExtendWith(MockitoExtension.class)
class RoutingAgentTest {

    @Mock
    private ChatClient.Builder builder;
    @Mock
    private ChatClient chatClient;
    @Mock
    private LlmExecutor llmExecutor;

    private RoutingAgent agent;

    @BeforeEach
    void setUp() {
        lenient().when(builder.build()).thenReturn(chatClient);
        agent = new RoutingAgent(builder, llmExecutor);
    }

    @Test
    void route_usesLlmPlan_whenPresent() {
        RoutingPlan plan = new RoutingPlan();
        plan.setUseToolsAgent(true);
        plan.setExecutionMode(RoutingPlan.ExecutionMode.SINGLE);
        doReturn(plan).when(llmExecutor).call(any());

        RoutingPlan result = agent.route("baggage?", "baggage_policy");

        assertThat(result).isSameAs(plan);
    }

    @Test
    void route_fallback_flightSearch_usesTools() {
        doReturn(null).when(llmExecutor).call(any());

        RoutingPlan result = agent.route("flights?", "flight_search");

        assertThat(result.isUseToolsAgent()).isTrue();
        assertThat(result.isUseKnowledgeAgent()).isFalse();
        assertThat(result.getExecutionMode()).isEqualTo(RoutingPlan.ExecutionMode.SINGLE);
    }

    @Test
    void route_fallback_baggagePolicy_usesKnowledge() {
        doReturn(null).when(llmExecutor).call(any());

        RoutingPlan result = agent.route("baggage?", "baggage_policy");

        assertThat(result.isUseKnowledgeAgent()).isTrue();
        assertThat(result.isUseToolsAgent()).isFalse();
    }

    @Test
    void route_fallback_unknown_usesParallelBoth() {
        doReturn(null).when(llmExecutor).call(any());

        RoutingPlan result = agent.route("something", "unknown");

        assertThat(result.isUseToolsAgent()).isTrue();
        assertThat(result.isUseKnowledgeAgent()).isTrue();
        assertThat(result.getExecutionMode()).isEqualTo(RoutingPlan.ExecutionMode.PARALLEL);
    }

    @Test
    void route_checkinStatus_fallbackUsesTools() {
        doReturn(null).when(llmExecutor).call(any());
        RoutingPlan result = agent.route("checkin", "checkin_status");
        assertThat(result.isUseToolsAgent()).isTrue();
    }
}
