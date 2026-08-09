package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.AgentResult;

@ExtendWith(MockitoExtension.class)
class KnowledgeAgentTest {

    @Mock
    private ChatModel chatModel;
    @Mock
    private VectorStore vectorStore;
    @Mock
    private LlmExecutor llmExecutor;

    private KnowledgeAgent agent;

    @BeforeEach
    void setUp() {
        agent = new KnowledgeAgent(chatModel, vectorStore, llmExecutor);
    }

    @Test
    void execute_noDocs_returnsEmpty() {
        doReturn(List.of()).when(llmExecutor).call(any());

        AgentResult r = agent.execute("baggage policy", null);

        assertThat(r.isEmpty()).isTrue();
    }

    @Test
    void execute_vectorStoreException_returnsEmpty() {
        doThrow(new RuntimeException("down")).when(llmExecutor).call(any());

        AgentResult r = agent.execute("baggage policy", null);

        assertThat(r.isEmpty()).isTrue();
    }

    @Test
    void execute_docsAndText_returnsGroundedResult() {
        Document doc = new Document("Baggage allowance is 15kg", Map.of("source", "KB-AIR-003", "page", 2));
        // first call returns docs, second returns the LLM answer text
        doReturn(List.of(doc)).doReturn("Your allowance is 15kg.")
                .when(llmExecutor).call(any());

        AgentResult r = agent.execute("baggage policy", "economy fare");

        assertThat(r.isEmpty()).isFalse();
        assertThat(r.getText()).isEqualTo("Your allowance is 15kg.");
        assertThat(r.getCitations()).hasSize(1);
        assertThat(r.getCitations().get(0).fileName()).isEqualTo("KB-AIR-003");
        assertThat(r.getCitations().get(0).pageNumber()).isEqualTo(2);
    }

    @Test
    void execute_docsButBlankText_markedEmpty() {
        Document doc = new Document("some text", Map.of());
        doReturn(List.of(doc)).doReturn("   ").when(llmExecutor).call(any());

        AgentResult r = agent.execute("q", null);

        assertThat(r.isEmpty()).isTrue();
    }
}
