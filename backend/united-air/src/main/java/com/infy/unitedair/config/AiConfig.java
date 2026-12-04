package com.infy.unitedair.config;

import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


@Configuration
public class AiConfig {

    // ChatMemoryRepository bean moved to ChatMemoryRepositoryConfig to avoid
    // auto-configuration ordering issues. See ChatMemoryRepositoryConfig.java
    // which provides a `chatMemoryRepository` bean.

    @Bean
    @Primary
    public ChatModel multiProviderChatModel(
            ObjectProvider<GoogleGenAiChatModel> geminiProvider,
            ObjectProvider<OpenAiChatModel> openAiProvider,
            @Value("${app.ai.providers:gemini,openai}") List<String> providerOrder,
            @Value("${spring.ai.google.genai.api-key:}") String geminiKey,
            @Value("${spring.ai.openai.api-key:}") String openAiKey
    ) {
        GoogleGenAiChatModel gemini = geminiProvider.getIfAvailable();
        OpenAiChatModel openAi = openAiProvider.getIfAvailable();

        List<MultiProviderChatModel.NamedProvider> ordered = new ArrayList<>();
        for (String raw : providerOrder) {
            String key = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
            if (("gemini".equals(key) || "google-genai".equals(key)) && gemini != null && !geminiKey.isBlank()) {
                ordered.add(new MultiProviderChatModel.NamedProvider("gemini", gemini));
            } else if (("openai".equals(key) || "groq".equals(key)) && openAi != null && !openAiKey.isBlank()) {
                ordered.add(new MultiProviderChatModel.NamedProvider("openai", openAi));
            }
        }
        if (ordered.isEmpty()) {
            if (gemini != null) ordered.add(new MultiProviderChatModel.NamedProvider("gemini", gemini));
            if (openAi != null) ordered.add(new MultiProviderChatModel.NamedProvider("openai", openAi));
        }
        return new MultiProviderChatModel(ordered);
    }

    @Bean
    public ChatClient chatClient(
            ChatModel chatModel,
            VectorStore vectorStore,
            ChatMemory chatMemory
    ) {

        return ChatClient.builder(chatModel)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                            .order(1).build(),
                        QuestionAnswerAdvisor.builder(vectorStore)
                            .searchRequest(SearchRequest.builder()
                                .similarityThreshold(0.5)
                                .topK(5)
                                .build()
                            )
                                .build()
                )
                .defaultSystem("You are UnitedAir AI. Always ground responses in KB and cite sources.")
                .build();
    }
}
