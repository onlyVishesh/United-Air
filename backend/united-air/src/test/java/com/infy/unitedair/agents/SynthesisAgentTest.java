package com.infy.unitedair.agents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.model.ChatModel;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.SynthesisResult;

@ExtendWith(MockitoExtension.class)
class SynthesisAgentTest {

    @Mock
    private ChatModel chatModel;
    @Mock
    private LlmExecutor llmExecutor;

    private SynthesisAgent agent;

    @BeforeEach
    void setUp() {
        agent = new SynthesisAgent(chatModel, llmExecutor);
    }

    @Test
    void synthesize_returnsLlmResult_whenValid() {
        SynthesisResult res = new SynthesisResult();
        res.setAnswer("Combined answer");
        res.setFollowUpQuestions(List.of("Show me A", "Show me B"));
        doReturn(res).when(llmExecutor).call(any());

        AgentResult tools = new AgentResult("TOOLS", "tool text");
        SynthesisResult out = agent.synthesize("query", tools, null);

        assertThat(out.getAnswer()).isEqualTo("Combined answer");
        assertThat(out.getFollowUpQuestions()).hasSize(2);
    }

    @Test
    void synthesize_fewFollowUps_defaultsAdded() {
        SynthesisResult res = new SynthesisResult();
        res.setAnswer("Answer");
        res.setFollowUpQuestions(List.of("only one"));
        doReturn(res).when(llmExecutor).call(any());

        SynthesisResult out = agent.synthesize("q", new AgentResult("TOOLS", "t"), null);

        assertThat(out.getFollowUpQuestions()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void synthesize_nullResult_fallsBackToText() {
        doReturn(null).when(llmExecutor).call(any());

        AgentResult tools = new AgentResult("TOOLS", "tool findings");
        AgentResult knowledge = new AgentResult("KNOWLEDGE", "policy findings");
        SynthesisResult out = agent.synthesize("q", tools, knowledge);

        assertThat(out.getAnswer()).contains("tool findings").contains("policy findings");
        assertThat(out.getFollowUpQuestions()).hasSize(2);
    }

    @Test
    void synthesize_exception_fallsBack() {
        doThrow(new RuntimeException("boom")).when(llmExecutor).call(any());

        SynthesisResult out = agent.synthesize("q", null, null);

        assertThat(out.getAnswer()).contains("couldn't find the information");
    }
}
