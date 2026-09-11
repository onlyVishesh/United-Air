package com.infy.unitedair.agents;

import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.tools.BookingManagementTool;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import com.infy.unitedair.config.LlmExecutor;

@Component
public class DBAgent {

    private final ChatClient chatClient;
    private final LlmExecutor llmExecutor;
    private final ToolCallbackProvider dbTools;
    private final Resource queryPromptResource;

    BookingManagementTool bookingManagementTool;

    public DBAgent(
            ChatClient.Builder builder,
            ObjectProvider<ToolCallbackProvider> dbToolsProvider,
            @Value("classpath:prompts/db-prompt.st") Resource queryPromptResource,
            BookingManagementTool bookingManagementTool,
            LlmExecutor llmExecutor) {
        this.chatClient = builder.defaultAdvisors(SimpleLoggerAdvisor.builder().order(5).build()).build();
        this.dbTools = dbToolsProvider.getIfAvailable();
        this.queryPromptResource = queryPromptResource;
        this.bookingManagementTool = bookingManagementTool;
        this.llmExecutor = llmExecutor;
    }

    public String query(String question) {
        try {
            // Reload on each request so prompt edits are picked up without recompiling.
            String systemPrompt = queryPromptResource.getContentAsString(StandardCharsets.UTF_8);

                if (dbTools != null) {
                return llmExecutor.call(() -> chatClient.prompt()
                    .system(systemPrompt)
                    .user(question)
                    .tools(bookingManagementTool)
                    // Enables the model to execute SQL through MCP instead of hallucinating data.
                    .toolCallbacks(dbTools)
                    .call()
                    .content());
                }

                return llmExecutor.call(() -> chatClient.prompt()
                    .system(systemPrompt)
                    .user(question)
                    .call()
                    .content());
        } catch (Exception e) {
            // Keep response JSON-shaped so clients can handle both success and failure consistently.
            return "{\"error\": \"Query failed: " + e.getMessage() + "\"}";
        }
    }

    /**
     * Execute the DB agent in the same calling style as other specialist agents.
     * This keeps {@link #query(String)} unchanged while enabling orchestration with
     * session id and prior context.
     */
    public AgentResult execute(String sessionId, String message, String priorContext) {
        String userPrompt = (priorContext == null || priorContext.isBlank())
                ? message
                : "Context from a previous step:\n" + priorContext + "\n\nUser request:\n" + message;

        String text = query(userPrompt);

        AgentResult result = new AgentResult("DB", text);
        List<String> tools = new ArrayList<>();
        tools.add("DB-MCP");
        result.setToolsUsed(tools);

        boolean failed = text == null || text.isBlank() || text.contains("\"error\"");
        result.setEmpty(failed);
        return result;
    }

}
