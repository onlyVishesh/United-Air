package com.infy.unitedair.model;

/**
 * Routing decision produced by the {@code RoutingAgent}. Describes which
 * specialist agents should handle a query and how they should be coordinated
 * (in parallel, or sequentially when one agent depends on the other's output).
 */
public class RoutingPlan {

    /** Execution strategy across the two specialist agents. */
    public enum ExecutionMode {
        /** Only one agent is used. */
        SINGLE,
        /** Both agents run independently and concurrently. */
        PARALLEL,
        /** Tools agent runs first; its findings feed the Knowledge agent. */
        TOOLS_THEN_KNOWLEDGE,
        /** Knowledge agent runs first; its findings feed the Tools agent. */
        KNOWLEDGE_THEN_TOOLS
    }

    private boolean useToolsAgent;
    private boolean useKnowledgeAgent;
    private ExecutionMode executionMode = ExecutionMode.SINGLE;
    private String reasoning;

    public RoutingPlan() {
    }

    public boolean isUseToolsAgent() {
        return useToolsAgent;
    }

    public void setUseToolsAgent(boolean useToolsAgent) {
        this.useToolsAgent = useToolsAgent;
    }

    public boolean isUseKnowledgeAgent() {
        return useKnowledgeAgent;
    }

    public void setUseKnowledgeAgent(boolean useKnowledgeAgent) {
        this.useKnowledgeAgent = useKnowledgeAgent;
    }

    public ExecutionMode getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(ExecutionMode executionMode) {
        this.executionMode = executionMode;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }
}
