package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.Resource;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.tools.BookingManagementTool;

@ExtendWith(MockitoExtension.class)
class DBAgentTest {

    @Mock
    private ChatClient.Builder builder;
    @Mock
    private ChatClient chatClient;
    @Mock
    @SuppressWarnings("rawtypes")
    private ObjectProvider dbToolsProvider;
    @Mock
    private Resource queryPromptResource;
    @Mock
    private BookingManagementTool bookingManagementTool;
    @Mock
    private LlmExecutor llmExecutor;

    private DBAgent agent;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws IOException {
        lenient().when(builder.defaultAdvisors(any(org.springframework.ai.chat.client.advisor.api.Advisor[].class)))
                .thenReturn(builder);
        lenient().when(builder.build()).thenReturn(chatClient);
        lenient().when(dbToolsProvider.getIfAvailable()).thenReturn(null);
        lenient().when(queryPromptResource.getContentAsString(StandardCharsets.UTF_8)).thenReturn("system prompt");
        agent = new DBAgent(builder, dbToolsProvider, queryPromptResource, bookingManagementTool, llmExecutor);
    }

    @Test
    void execute_success_notEmpty() {
        doReturn("Booking data found").when(llmExecutor).call(any());

        AgentResult r = agent.execute("sess-1", "get my booking", null);

        assertThat(r.isEmpty()).isFalse();
        assertThat(r.getToolsUsed()).contains("DB-MCP");
        assertThat(r.getText()).contains("Booking data found");
    }

    @Test
    void execute_error_markedEmpty() {
        doThrow(new RuntimeException("db down")).when(llmExecutor).call(any());

        AgentResult r = agent.execute("sess-1", "get my booking", "prior context");

        assertThat(r.isEmpty()).isTrue();
        assertThat(r.getText()).contains("error");
    }

    @Test
    void query_blank_markedEmpty() {
        doReturn("").when(llmExecutor).call(any());

        AgentResult r = agent.execute("sess-1", "q", null);

        assertThat(r.isEmpty()).isTrue();
    }
}
