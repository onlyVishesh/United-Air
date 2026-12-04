package com.infy.unitedair.config;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MultiProviderChatModelTest {

    @Test
    void primarySucceeds_doesNotInvokeFallback() {
        ChatModel primary = mock(ChatModel.class);
        ChatModel fallback = mock(ChatModel.class);
        ChatResponse expected = new ChatResponse(List.of(new Generation(new AssistantMessage("primary-ok"))));
        when(primary.call(any(Prompt.class))).thenReturn(expected);

        MultiProviderChatModel model = new MultiProviderChatModel(List.of(
                new MultiProviderChatModel.NamedProvider("gemini", primary),
                new MultiProviderChatModel.NamedProvider("openai", fallback)
        ));

        ChatResponse actual = model.call(new Prompt("Hello"));
        assertThat(actual.getResult().getOutput().getText()).isEqualTo("primary-ok");
        verify(fallback, never()).call(any(Prompt.class));
    }

    @Test
    void primaryFails_fallsBackToSecondary() {
        ChatModel primary = mock(ChatModel.class);
        ChatModel fallback = mock(ChatModel.class);
        when(primary.call(any(Prompt.class))).thenThrow(new RuntimeException("429 quota exceeded"));
        ChatResponse expected = new ChatResponse(List.of(new Generation(new AssistantMessage("fallback-ok"))));
        when(fallback.call(any(Prompt.class))).thenReturn(expected);

        MultiProviderChatModel model = new MultiProviderChatModel(List.of(
                new MultiProviderChatModel.NamedProvider("gemini", primary),
                new MultiProviderChatModel.NamedProvider("openai", fallback)
        ));

        ChatResponse actual = model.call(new Prompt("Hello"));
        assertThat(actual.getResult().getOutput().getText()).isEqualTo("fallback-ok");
        verify(fallback).call(any(Prompt.class));
    }

    @Test
    void allProvidersFail_rethrowsLastException() {
        ChatModel primary = mock(ChatModel.class);
        ChatModel fallback = mock(ChatModel.class);
        when(primary.call(any(Prompt.class))).thenThrow(new RuntimeException("primary down"));
        when(fallback.call(any(Prompt.class))).thenThrow(new RuntimeException("fallback down"));

        MultiProviderChatModel model = new MultiProviderChatModel(List.of(
                new MultiProviderChatModel.NamedProvider("gemini", primary),
                new MultiProviderChatModel.NamedProvider("openai", fallback)
        ));

        assertThatThrownBy(() -> model.call(new Prompt("Hello")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("fallback down");
    }
}
