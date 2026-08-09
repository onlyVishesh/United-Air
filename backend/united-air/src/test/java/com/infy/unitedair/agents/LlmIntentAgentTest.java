package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.model.ChatModel;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.IntentResult;
import com.infy.unitedair.service.Intent;

@ExtendWith(MockitoExtension.class)
class LlmIntentAgentTest {

    @Mock
    private ChatModel chatModel;
    @Mock
    private LlmExecutor llmExecutor;

    private LlmIntentAgent agent;

    @BeforeEach
    void setUp() {
        agent = new LlmIntentAgent(chatModel, llmExecutor);
    }

    @Test
    void classify_blank_returnsUnknown() {
        IntentResult r = agent.classify("  ");
        assertThat(r.getIntentId()).isEqualTo(Intent.UNKNOWN.id());
        assertThat(r.getConfidence()).isZero();
        assertThat(r.getFollowUpQuestions()).isNotEmpty();
    }

    @Test
    void classify_null_returnsUnknown() {
        assertThat(agent.classify(null).getIntentId()).isEqualTo(Intent.UNKNOWN.id());
    }

    @Test
    void classify_llmResult_returned() {
        IntentResult classified = new IntentResult("flight_search", 0.9);
        doReturn(classified).when(llmExecutor).call(any());

        IntentResult r = agent.classify("find flights to bom");

        assertThat(r.getIntentId()).isEqualTo("flight_search");
        assertThat(r.getConfidence()).isEqualTo(0.9);
    }

    @Test
    void classify_nullLlm_fallsBackToUnknown() {
        doReturn(null).when(llmExecutor).call(any());
        assertThat(agent.classify("gibberish").getIntentId()).isEqualTo(Intent.UNKNOWN.id());
    }

    @Test
    void classify_nullIntentId_fallsBack() {
        doReturn(new IntentResult()).when(llmExecutor).call(any());
        assertThat(agent.classify("hello").getIntentId()).isEqualTo(Intent.UNKNOWN.id());
    }

    @Test
    void classify_exception_fallsBack() {
        doThrow(new RuntimeException("boom")).when(llmExecutor).call(any());
        assertThat(agent.classify("hello").getIntentId()).isEqualTo(Intent.UNKNOWN.id());
    }
}
