package com.infy.unitedair.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;

/**
 * Provides a ChatMemoryRepository bean early to satisfy Spring AI auto-configuration
 * requirements. Naming and primary qualification reduce the chance of bean lookup
 * or ordering issues.
 */
@Configuration
public class ChatMemoryRepositoryConfig {

    @Bean
    @Primary
    public ChatMemoryRepository chatMemoryRepository() {
        return new InMemoryChatMemoryRepository();
    }
}
