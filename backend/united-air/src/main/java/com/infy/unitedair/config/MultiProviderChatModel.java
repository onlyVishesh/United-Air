package com.infy.unitedair.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * Primary {@link ChatModel} that routes calls across multiple configured LLM providers
 * (e.g. Google GenAI Gemini and OpenAI-compatible / Groq) with automatic failover.
 */
public class MultiProviderChatModel implements ChatModel {

    private static final Logger log = LoggerFactory.getLogger(MultiProviderChatModel.class);

    public record NamedProvider(String name, ChatModel model) {
    }

    private final List<NamedProvider> providers;

    public MultiProviderChatModel(List<NamedProvider> providers) {
        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException("At least one ChatModel provider must be configured");
        }
        this.providers = List.copyOf(providers);
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        RuntimeException lastError = null;
        for (int i = 0; i < providers.size(); i++) {
            NamedProvider provider = providers.get(i);
            Prompt adapted = i == 0 ? prompt : adaptPromptForTarget(prompt, provider.model());
            try {
                return provider.model().call(adapted);
            } catch (RuntimeException ex) {
                lastError = ex;
                if (i + 1 < providers.size()) {
                    log.warn("LLM provider '{}' failed ({}). Falling back to '{}'.",
                            provider.name(), ex.getMessage(), providers.get(i + 1).name());
                }
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("All LLM providers failed");
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        Flux<ChatResponse> chain = providers.get(0).model().stream(prompt);
        for (int i = 1; i < providers.size(); i++) {
            NamedProvider fallback = providers.get(i);
            chain = chain.onErrorResume(err -> {
                log.warn("Streaming provider failed ({}). Falling back to '{}'.",
                        err.getMessage(), fallback.name());
                return fallback.model().stream(adaptPromptForTarget(prompt, fallback.model()));
            });
        }
        return chain;
    }

    @Override
    public ChatOptions getDefaultOptions() {
        return providers.get(0).model().getDefaultOptions();
    }

    public List<String> providerNames() {
        return providers.stream().map(NamedProvider::name).toList();
    }

    private Prompt adaptPromptForTarget(Prompt source, ChatModel target) {
        ChatOptions sourceOpts = source.getOptions();
        ChatOptions targetDefaults = target.getDefaultOptions();
        ChatOptions copiedDefaults = targetDefaults != null ? targetDefaults.copy() : null;

        if (sourceOpts instanceof ToolCallingChatOptions toolSource) {
            if (copiedDefaults instanceof ToolCallingChatOptions targetToolOpts) {
                if (toolSource.getToolCallbacks() != null && !toolSource.getToolCallbacks().isEmpty()) {
                    targetToolOpts.setToolCallbacks(toolSource.getToolCallbacks());
                }
                if (toolSource.getToolNames() != null && !toolSource.getToolNames().isEmpty()) {
                    targetToolOpts.setToolNames(toolSource.getToolNames());
                }
                if (toolSource.getInternalToolExecutionEnabled() != null) {
                    targetToolOpts.setInternalToolExecutionEnabled(toolSource.getInternalToolExecutionEnabled());
                }
                if (toolSource.getToolContext() != null && !toolSource.getToolContext().isEmpty()) {
                    targetToolOpts.setToolContext(toolSource.getToolContext());
                }
                return new Prompt(source.getInstructions(), targetToolOpts);
            }
            ToolCallingChatOptions neutral = ToolCallingChatOptions.builder()
                    .toolCallbacks(toolSource.getToolCallbacks())
                    .toolNames(toolSource.getToolNames())
                    .internalToolExecutionEnabled(toolSource.getInternalToolExecutionEnabled())
                    .toolContext(toolSource.getToolContext())
                    .build();
            return new Prompt(source.getInstructions(), neutral);
        }

        return copiedDefaults != null
                ? new Prompt(source.getInstructions(), copiedDefaults)
                : new Prompt(source.getInstructions());
    }
}
