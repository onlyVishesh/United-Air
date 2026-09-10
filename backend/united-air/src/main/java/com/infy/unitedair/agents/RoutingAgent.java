package com.infy.unitedair.agents;

import com.infy.unitedair.model.Citation;
import com.infy.unitedair.model.RoutingPlan;

import org.springframework.ai.chat.client.ChatClient;
import com.infy.unitedair.config.LlmExecutor;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Routing agent (the "router" in the agentic routing pattern). Given the
 * classified intent, it decides which specialist agents should handle the
 * request and how they should be coordinated.
 *
 * <p>
 * This router is intentionally <b>deterministic</b> (no LLM call): the intent
 * classifier already made the semantic decision, so deriving the plan from the
 * intent avoids an extra upstream model call per turn — a key measure to stay
 * within the provider's rate limits (HTTP 429).
 */
@Component
public class RoutingAgent {

    private final String SYSTEM_PROMPT = """
            You are a routing specialist, who analyzes a task and routes it to the appropriate agent based on the intent.

            POSSIBLE PATHS:
            - The user may want information which can be retrived from the knowledge base alone (Use knowledge agent)
            - The user may want to know their itenary; live information from the database (Use tools agent)
            - The user may want information specific to their data (Fetch from tools agent then use knowledge agent)
            - The user may want to know more information regarding their data (Fetch from knowledge agent then use tools agent)
            - The user may want both the knowledge base and live information (Use both agents in parallel)

            EXAMPLES:
            - user wants to know about baggage policy (Use knowledge agent)
            - user wants to know about their flight status (Use tools agent)
            - user wants to know about their refund policy (Fetch from tools agent then use knowledge agent)
            - user wants to know about their seat availability (Fetch from knowledge agent then use tools agent)
            - user wants to know about their flight status and baggage policy (Use both agents in parallel)

            ADDITIONAL PATHS:
            - If the user wants to escalate their issue, use the tools agent to escalate the issue and provide a ticket number.
            - If the user wants to know more about their escalation details, use both the tools agent and knowledge agent to provide the details.
            - Examples: "i have complaint, connect me with the manager", "i want to escalate my issue", "i want to know more about my escalation details", "i have a complaint", "dispute", "refund denial", "fraud allegation", "manager escalation request"

            YOUR WORK:
            - Analyze the 1-liner user intent, and figure out what the outcome is.
            - Decide which path to route it in.

            OUTPUT FORMAT:
            Respond ONLY as JSON:
            {
              "useToolsAgent": true|false,
              "useKnowledgeAgent": true|false,
              "executionMode": "SINGLE"|"PARALLEL"|"TOOLS_THEN_KNOWLEDGE"|"KNOWLEDGE_THEN_TOOLS",
              "reasoning": "<your reasoning for the routing decision. keep it short and concise>"
            }

            RULES:
            - Do not response any other format other than mentioned.
            """;

    private final ChatClient chatClient;
    private final LlmExecutor llmExecutor;

    public RoutingAgent(
            ChatClient.Builder builder,
            LlmExecutor llmExecutor) {
                this.chatClient = builder.build();
                this.llmExecutor = llmExecutor;
    }

    /**
     * Produce a routing plan for a query.
     *
     * @param message  the (PII-redacted) user query
     * @param intentId the intent id from the intent classifier
     * @return a routing plan derived deterministically from the intent
     */
    public RoutingPlan route(String message, String intentId) {
        
        RoutingPlan routingPlan = new RoutingPlan();

        String USER_PROMPT = """
            User intent: %s

            Original query: %s
            """.formatted(intentId, message);

        routingPlan = llmExecutor.call(() -> chatClient.prompt()
            .system(SYSTEM_PROMPT)
            .user(USER_PROMPT)
            .call()
            .entity(RoutingPlan.class));

        if (routingPlan == null) {
            routingPlan = fallback(intentId);
        }

        return routingPlan;

    }

    /**
     * Maps the classified intent to the most appropriate specialist agent(s).
     */
    private RoutingPlan fallback(String intentId) {
        RoutingPlan plan = new RoutingPlan();
        plan.setReasoning("Fallback routing based on intent id.");
        if ("flight_search".equals(intentId) || "checkin_status".equals(intentId)) {
            plan.setUseToolsAgent(true);
            plan.setUseKnowledgeAgent(false);
            plan.setExecutionMode(RoutingPlan.ExecutionMode.SINGLE);
        } else if ("baggage_policy".equals(intentId)) {
            plan.setUseToolsAgent(false);
            plan.setUseKnowledgeAgent(true);
            plan.setExecutionMode(RoutingPlan.ExecutionMode.SINGLE);
        } else {
            // unknown / mixed — engage both agents in parallel
            plan.setUseToolsAgent(true);
            plan.setUseKnowledgeAgent(true);
            plan.setExecutionMode(RoutingPlan.ExecutionMode.PARALLEL);
        }
        return plan;
    }
}
