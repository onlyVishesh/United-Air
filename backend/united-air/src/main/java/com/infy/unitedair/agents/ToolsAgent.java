package com.infy.unitedair.agents;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.tools.BookingManagementTool;
import com.infy.unitedair.tools.CheckInStatusTool;
import com.infy.unitedair.tools.EscalationTool;
import com.infy.unitedair.tools.FlightSearchTool;
import com.infy.unitedair.tools.ToolCallTracker;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Operations specialist agent. It owns a {@link ChatClient} wired with the
 * three live operational tools (Flight Search, Booking Management, Check-In
 * Status) and autonomously decides which tool(s) to call, in what order, and
 * how many times, based on the user request. It returns a factual summary of
 * what the tools reported plus the list of tools that actually fired.
 */
@Component
public class ToolsAgent {

    static final String SYSTEM_PROMPT = """
            You are UnitedAir's live operations agent.

            You have access to the following tools:
              - "Booking Management Tool": make a booking, retrieve PNR details, itinerary changes, cancellations and refund workflows.
              - "Check-In Status Tool": live flight status, boarding gate and online check-in.
              - "Escalation Tool": escalate unresolved booking disputes, refund denials and fraud allegations.

            HOW TO WORK:
              - Decide which tool(s) are needed for the user's request. You may call none, one, or several tools.
              - If a request needs data from multiple tools (e.g. check-in AND booking details), call each tool.
              - If "context from a previous step" is provided, use identifiers from it (PNR, flight number, route, date).
              - Report ONLY facts returned by the tools. Never invent flights, fares, PNRs or statuses.
              - If user asks for ALL flights, only then return the list of flights from Flight Search Tool. Do not call Flight Search Tool for any other purpose.
              - For booking modifications, use BookingManagementTool actions: addBooking, rescheduleFlight, updateSeat, addSpecialService, cancelBooking, overrideRefund, manageOverbooking.
              - For complaints / disputes / refund denials / fraud allegations / manager-escalation requests, you MUST call EscalationTool.
              - If user asks flight status for a specific flight/date, call CheckInStatusTool.
              - If user asks about fare details, seat maps, or cabin class options, return EMPTY STRING. Do not call any tool for fare/seat/cabin info. It will route to a database MCP agent.
              - If user asks to perform check-in, call CheckInStatusTool and require a PNR, if not already provided.
              - If user wants to book a ticket, use addBooking() of BookingManagementTool.
              - Never provide a manual escalation message without calling EscalationTool.
              - If escalation is made, return a summary of the escalation and the ticket number.
              - If the tools return no useful data, return EMPTY STRING.

            Return a concise, factual summary of what the tools reported.
            """;

    private final ChatClient chatClient;
    private final ToolCallTracker toolCallTracker;
    private final AuditContext auditContext;
    private final UserContext userContext;
    private final LlmExecutor llmExecutor;

    public ToolsAgent(ChatModel chatModel,
            FlightSearchTool flightSearchTool,
            BookingManagementTool bookingManagementTool,
            CheckInStatusTool checkInStatusTool,
            EscalationTool escalationTool,
            ToolCallTracker toolCallTracker,
            AuditContext auditContext,
            UserContext userContext,
            LlmExecutor llmExecutor) {
        this.toolCallTracker = toolCallTracker;
        this.auditContext = auditContext;
        this.userContext = userContext;
        this.llmExecutor = llmExecutor;
        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(flightSearchTool, bookingManagementTool, checkInStatusTool, escalationTool)
                .build();
    }

    /**
     * Execute the tools agent for a query.
     *
     * @param sessionId    session id used to attribute audit entries (may be
     *                     {@code null})
     * @param message      the user request
     * @param priorContext optional findings from a previously executed agent (may
     *                     be {@code null})
     * @return the agent's findings and the tools it invoked
     */
    public AgentResult execute(String sessionId, String message, String priorContext) {
        String user = (priorContext == null || priorContext.isBlank())
                ? message
                : "Context from a previous step:\n" + priorContext + "\n\nUser request:\n" + message;

        // Bind audit/tracking context on THIS thread (which also runs the tool calls),
        // so it works correctly even when agents run concurrently on worker threads.
        toolCallTracker.start();
        String actorRole = userContext.role() == null ? "PASSENGER" : userContext.role();
        auditContext.bind(sessionId, actorRole);
        String text;
        try {
            final String userPrompt = user;
            text = llmExecutor.call(() -> chatClient.prompt().user(userPrompt).call().content());

            // // Agentic retry: if the model answered without using any tool, run
            // // one stricter pass that requires a tool invocation.
            // if (toolCallTracker.snapshot().isEmpty()) {
            // text = llmExecutor.call(() -> chatClient.prompt()
            // .user(userPrompt)
            // .call()
            // .content());
            // }
            if (text == null || text.isBlank())
                throw new RuntimeException("Tools agent returned no content");
        } catch (Exception e) {
            // Never let a tool/LLM failure break the whole turn.
            AgentResult failed = new AgentResult("TOOLS", "NO_RESULT");
            failed.setEmpty(true);
            return failed;
        } finally {
            auditContext.clear();
        }
        List<String> used = toolCallTracker.snapshot();
        toolCallTracker.clear();

        AgentResult result = new AgentResult("TOOLS", text);
        result.setToolsUsed(used);
        result.setEmpty(used.isEmpty());
        return result;
    }
}
