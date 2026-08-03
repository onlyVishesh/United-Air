package com.infy.unitedair.agents;

import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.RoutingPlan;
import com.infy.unitedair.model.SynthesisResult;
import com.infy.unitedair.service.PiiRedactionService;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Orchestrator for the agentic routing pattern. It asks the {@link RoutingAgent}
 * how to handle a query, then coordinates the {@link ToolsAgent} and
 * {@link KnowledgeAgent} accordingly — running them concurrently when they are
 * independent, or sequentially when one agent depends on the other's output —
 * and finally hands both results to the {@link SynthesisAgent}.
 */
@Component
public class OrchestratorAgent {

    private final RoutingAgent routingAgent;
    private final ToolsAgent toolsAgent;
    private final DBAgent dbAgent;
    private final KnowledgeAgent knowledgeAgent;
    private final SynthesisAgent synthesisAgent;
    private final PiiRedactionService piiRedactionService;

    public OrchestratorAgent(RoutingAgent routingAgent,
                             ToolsAgent toolsAgent,
                             DBAgent dbAgent,
                             KnowledgeAgent knowledgeAgent,
                             SynthesisAgent synthesisAgent,
                             PiiRedactionService piiRedactionService) {
        this.routingAgent = routingAgent;
        this.toolsAgent = toolsAgent;
        this.dbAgent = dbAgent;
        this.knowledgeAgent = knowledgeAgent;
        this.synthesisAgent = synthesisAgent;
        this.piiRedactionService = piiRedactionService;
    }

    /**
     * Outcome of an orchestrated turn: the synthesised answer plus the raw
     * specialist results so the caller can attach citations and tools-used.
     */
    public record OrchestrationOutcome(SynthesisResult synthesis,
                                       AgentResult toolsResult,
                                       AgentResult knowledgeResult,
                                       RoutingPlan plan) {

        /** True when neither specialist produced anything useful. */
        public boolean isEscalated() {
            boolean toolsEmpty = toolsResult == null || toolsResult.isEmpty();
            boolean knowledgeEmpty = knowledgeResult == null || knowledgeResult.isEmpty();
            return toolsEmpty && knowledgeEmpty;
        }
    }

    /**
     * Route and orchestrate a single turn.
     *
     * @param sessionId       session id (used for audit attribution)
     * @param intentId        classified intent id (drives fallback routing)
     * @param toolQuery       query for the Tools agent (retains identifiers such as PNR)
     * @param knowledgeQuery  PII-redacted query for the Knowledge agent
     * @param priorContext    recent conversation context for multi-turn continuity
     * @return the orchestrated outcome
     */
    public OrchestrationOutcome orchestrate(String sessionId, String intentId, String toolQuery, String knowledgeQuery, String priorContext) {
        RoutingPlan plan = routingAgent.route(knowledgeQuery, intentId);

        AgentResult toolsResult = null;
        AgentResult knowledgeResult = null;

        System.out.println("Routing plan: " + plan.getReasoning() + " (tools=" + plan.isUseToolsAgent() + ", knowledge=" + plan.isUseKnowledgeAgent() + ", mode=" + plan.getExecutionMode() + ")");

        switch (plan.getExecutionMode()) {
            case TOOLS_THEN_KNOWLEDGE -> {
                toolsResult = plan.isUseToolsAgent() ? runToolsFirstThenDbFallback(sessionId, toolQuery, priorContext) : null;
                String bridge = toolsResult == null ? null : piiRedactionService.redact(toolsResult.getText());
                knowledgeResult = plan.isUseKnowledgeAgent() ? knowledgeAgent.execute(knowledgeQuery, bridge) : null;
            }
            case KNOWLEDGE_THEN_TOOLS -> {
                knowledgeResult = plan.isUseKnowledgeAgent() ? knowledgeAgent.execute(knowledgeQuery, priorContext) : null;
                String bridge = knowledgeResult == null ? null : knowledgeResult.getText();
                toolsResult = plan.isUseToolsAgent() ? runToolsFirstThenDbFallback(sessionId, toolQuery, bridge) : null;
            }
            case PARALLEL -> {
                CompletableFuture<AgentResult> toolsFuture = plan.isUseToolsAgent()
                        ? CompletableFuture.supplyAsync(() -> runToolsFirstThenDbFallback(sessionId, toolQuery, priorContext))
                        : CompletableFuture.completedFuture(null);
                CompletableFuture<AgentResult> knowledgeFuture = plan.isUseKnowledgeAgent()
                        ? CompletableFuture.supplyAsync(() -> knowledgeAgent.execute(knowledgeQuery, priorContext))
                        : CompletableFuture.completedFuture(null);
                CompletableFuture.allOf(toolsFuture, knowledgeFuture).join();
                toolsResult = toolsFuture.join();
                knowledgeResult = knowledgeFuture.join();
            }
            case SINGLE -> {
                if (plan.isUseToolsAgent()) {
                    toolsResult = runToolsFirstThenDbFallback(sessionId, toolQuery, priorContext);
                }
                if (plan.isUseKnowledgeAgent()) {
                    knowledgeResult = knowledgeAgent.execute(knowledgeQuery, priorContext);
                }
            }
        }

        SynthesisResult synthesis = synthesize(knowledgeQuery, toolsResult, knowledgeResult);
        return new OrchestrationOutcome(synthesis, toolsResult, knowledgeResult, plan);
    }

    /**
     * Merge specialist results into a final answer. To conserve upstream model
     * calls (and avoid HTTP 429), the LLM synthesis step is only invoked when
     * BOTH specialists produced usable output and therefore need reconciling.
     * When a single specialist answered, its text is returned directly.
     */
    private SynthesisResult synthesize(String query, AgentResult toolsResult, AgentResult knowledgeResult) {
        // boolean toolsUsable = toolsResult != null && !toolsResult.isEmpty()
        //         && toolsResult.getText() != null && !toolsResult.getText().isBlank();
        // boolean knowledgeUsable = knowledgeResult != null && !knowledgeResult.isEmpty()
        //         && knowledgeResult.getText() != null && !knowledgeResult.getText().isBlank();

        return synthesisAgent.synthesize(query, toolsResult, knowledgeResult);

        // AgentResult single = toolsUsable ? toolsResult : (knowledgeUsable ? knowledgeResult : null);
        // SynthesisResult result = new SynthesisResult();
        // result.setAnswer(single == null
        //         ? "I couldn't find the information needed to answer that."
        //         : single.getText());
        // List<String> followUps = new ArrayList<>();
        // followUps.add("Is there anything else about your booking I can help with?");
        // followUps.add("Would you like details on a specific policy or fare rule?");
        // result.setFollowUpQuestions(followUps);
        // return result;
    }

    /**
     * Runs live tools and DB-MCP analysis concurrently, then merges their outputs.
     */
    private AgentResult runToolsAndDb(String sessionId, String message, String priorContext) {
        CompletableFuture<AgentResult> liveToolsFuture =
                CompletableFuture.supplyAsync(() -> toolsAgent.execute(sessionId, message, priorContext));
        CompletableFuture<AgentResult> dbFuture =
                CompletableFuture.supplyAsync(() -> dbAgent.execute(sessionId, message, priorContext));

        CompletableFuture.allOf(liveToolsFuture, dbFuture).join();
        AgentResult liveTools = liveToolsFuture.join();
        AgentResult db = dbFuture.join();

        if (liveTools == null || liveTools.isEmpty()) {
            return db;
        }
        if (db == null || db.isEmpty()) {
            return liveTools;
        }

        AgentResult merged = new AgentResult("TOOLS", liveTools.getText() + "\n\nDB analysis:\n" + db.getText());
        List<String> combined = new ArrayList<>();
        if (liveTools.getToolsUsed() != null) {
            combined.addAll(liveTools.getToolsUsed());
        }
        if (db.getToolsUsed() != null) {
            combined.addAll(db.getToolsUsed());
        }
        merged.setToolsUsed(combined);
        merged.setEmpty(false);
        return merged;
    }

    /**
     * Prefer fast operational tool-calls for booking/PNR requests; only use
     * DB-MCP SQL generation as fallback when no tool fired or no useful output.
     */
    private AgentResult runToolsFirstThenDbFallback(String sessionId, String message, String priorContext) {
        AgentResult tools = toolsAgent.execute(sessionId, message, priorContext);
        boolean toolsUsable = tools != null
                && !tools.isEmpty()
                && tools.getText() != null
                && !tools.getText().isBlank();
        if (toolsUsable) {
            return tools;
        }
        return dbAgent.execute(sessionId, message, priorContext);
    }
}
