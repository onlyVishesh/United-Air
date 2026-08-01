package com.infy.unitedair.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Result produced by a specialist agent (Tools agent or Knowledge/RAG agent).
 * Carries the natural-language findings plus any structured metadata the
 * orchestrator needs to synthesise a final response.
 */
public class AgentResult {

    /** Logical name of the agent that produced this result, e.g. "TOOLS" or "KNOWLEDGE". */
    private String agentName;

    /** Natural-language output of the agent. */
    private String text;

    /** KB citations gathered by the Knowledge agent (empty for the Tools agent). */
    private List<Citation> citations = new ArrayList<>();

    /** Tools invoked by the Tools agent (empty for the Knowledge agent). */
    private List<String> toolsUsed = new ArrayList<>();

    /** True when the agent found nothing useful (no tools fired / no KB matches). */
    private boolean empty;

    public AgentResult() {
    }

    public AgentResult(String agentName, String text) {
        this.agentName = agentName;
        this.text = text;
    }

    public String getAgentName() {
        return agentName;
    }

    public void setAgentName(String agentName) {
        this.agentName = agentName;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public List<Citation> getCitations() {
        return citations;
    }

    public void setCitations(List<Citation> citations) {
        this.citations = citations;
    }

    public List<String> getToolsUsed() {
        return toolsUsed;
    }

    public void setToolsUsed(List<String> toolsUsed) {
        this.toolsUsed = toolsUsed;
    }

    public boolean isEmpty() {
        return empty;
    }

    public void setEmpty(boolean empty) {
        this.empty = empty;
    }
}
