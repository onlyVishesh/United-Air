package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.RoutingPlan;
import com.infy.unitedair.model.SynthesisResult;
import com.infy.unitedair.service.PiiRedactionService;

@ExtendWith(MockitoExtension.class)
class OrchestratorAgentTest {

    @Mock
    private RoutingAgent routingAgent;
    @Mock
    private ToolsAgent toolsAgent;
    @Mock
    private DBAgent dbAgent;
    @Mock
    private KnowledgeAgent knowledgeAgent;
    @Mock
    private SynthesisAgent synthesisAgent;
    @Mock
    private PiiRedactionService piiRedactionService;

    @InjectMocks
    private OrchestratorAgent orchestrator;

    private SynthesisResult synthesis;

    @BeforeEach
    void setUp() {
        synthesis = new SynthesisResult();
        synthesis.setAnswer("final");
        lenient().when(synthesisAgent.synthesize(anyString(), any(), any())).thenReturn(synthesis);
        lenient().when(piiRedactionService.redact(anyString())).thenAnswer(inv -> inv.getArgument(0));
    }

    private AgentResult usableTools() {
        AgentResult r = new AgentResult("TOOLS", "tool text");
        r.setEmpty(false);
        return r;
    }

    private AgentResult usableKnowledge() {
        AgentResult r = new AgentResult("KNOWLEDGE", "kb text");
        r.setEmpty(false);
        return r;
    }

    private RoutingPlan plan(RoutingPlan.ExecutionMode mode, boolean tools, boolean knowledge) {
        RoutingPlan p = new RoutingPlan();
        p.setExecutionMode(mode);
        p.setUseToolsAgent(tools);
        p.setUseKnowledgeAgent(knowledge);
        return p;
    }

    @Test
    void single_toolsOnly() {
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.SINGLE, true, false));
        when(toolsAgent.execute(anyString(), anyString(), any())).thenReturn(usableTools());

        var outcome = orchestrator.orchestrate("s", "flight_search", "tool q", "kb q", "ctx");

        assertThat(outcome.isEscalated()).isFalse();
        assertThat(outcome.toolsResult()).isNotNull();
        assertThat(outcome.synthesis().getAnswer()).isEqualTo("final");
    }

    @Test
    void single_knowledgeOnly() {
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.SINGLE, false, true));
        when(knowledgeAgent.execute(anyString(), any())).thenReturn(usableKnowledge());

        var outcome = orchestrator.orchestrate("s", "baggage_policy", "tool q", "kb q", "ctx");

        assertThat(outcome.knowledgeResult()).isNotNull();
        assertThat(outcome.isEscalated()).isFalse();
    }

    @Test
    void toolsThenKnowledge_bridgesContext() {
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.TOOLS_THEN_KNOWLEDGE, true, true));
        when(toolsAgent.execute(anyString(), anyString(), any())).thenReturn(usableTools());
        when(knowledgeAgent.execute(anyString(), any())).thenReturn(usableKnowledge());

        var outcome = orchestrator.orchestrate("s", "refund", "tool q", "kb q", "ctx");

        assertThat(outcome.toolsResult()).isNotNull();
        assertThat(outcome.knowledgeResult()).isNotNull();
        verify(piiRedactionService).redact("tool text");
    }

    @Test
    void knowledgeThenTools() {
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.KNOWLEDGE_THEN_TOOLS, true, true));
        when(knowledgeAgent.execute(anyString(), any())).thenReturn(usableKnowledge());
        when(toolsAgent.execute(anyString(), anyString(), any())).thenReturn(usableTools());

        var outcome = orchestrator.orchestrate("s", "seat", "tool q", "kb q", "ctx");

        assertThat(outcome.toolsResult()).isNotNull();
        assertThat(outcome.knowledgeResult()).isNotNull();
    }

    @Test
    void parallel_bothAgents() {
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.PARALLEL, true, true));
        when(toolsAgent.execute(anyString(), anyString(), any())).thenReturn(usableTools());
        when(knowledgeAgent.execute(anyString(), any())).thenReturn(usableKnowledge());

        var outcome = orchestrator.orchestrate("s", "mixed", "tool q", "kb q", "ctx");

        assertThat(outcome.toolsResult()).isNotNull();
        assertThat(outcome.knowledgeResult()).isNotNull();
    }

    @Test
    void toolsUnusable_fallsBackToDb() {
        AgentResult emptyTools = new AgentResult("TOOLS", "NO_RESULT");
        emptyTools.setEmpty(true);
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.SINGLE, true, false));
        when(toolsAgent.execute(anyString(), anyString(), any())).thenReturn(emptyTools);
        when(dbAgent.execute(anyString(), anyString(), any())).thenReturn(usableTools());

        var outcome = orchestrator.orchestrate("s", "flight_search", "tool q", "kb q", "ctx");

        assertThat(outcome.toolsResult()).isNotNull();
        verify(dbAgent).execute(anyString(), anyString(), any());
    }

    @Test
    void bothEmpty_escalates() {
        when(routingAgent.route(anyString(), anyString()))
                .thenReturn(plan(RoutingPlan.ExecutionMode.SINGLE, false, false));

        var outcome = orchestrator.orchestrate("s", "unknown", "tool q", "kb q", "ctx");

        assertThat(outcome.isEscalated()).isTrue();
    }
}
