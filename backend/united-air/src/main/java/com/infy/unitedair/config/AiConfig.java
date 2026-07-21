package com.infy.unitedair.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;


@Configuration
public class AiConfig {

    // ChatMemoryRepository bean moved to ChatMemoryRepositoryConfig to avoid
    // auto-configuration ordering issues. See ChatMemoryRepositoryConfig.java
    // which provides a `chatMemoryRepository` bean.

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
