package com.infy.unitedair.config;

import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ResilienceConfig {

    @Bean
    public RateLimiterRegistry rateLimiterRegistry() {
        RateLimiterConfig config = RateLimiterConfig.custom()
                .limitForPeriod(12)
                .limitRefreshPeriod(Duration.ofSeconds(60))
                .timeoutDuration(Duration.ofSeconds(60))
                .build();

        RateLimiterRegistry registry = RateLimiterRegistry.of(config);
        // Ensure named limiters exist for both embeddings and general LLM calls
        registry.rateLimiter("embeddingLimiter", config);
        registry.rateLimiter("llmLimiter", config);
        return registry;
    }

}
