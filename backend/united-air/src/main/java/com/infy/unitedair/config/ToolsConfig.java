package com.infy.unitedair.config;

import org.springaicommunity.agent.tools.SmartWebFetchTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolsConfig {

    @Bean
    public SmartWebFetchTool smartWebFetchTool(ChatModel chatModel) {
        ChatClient innerClient = ChatClient.builder(chatModel).build();
        return SmartWebFetchTool.builder(innerClient).build();
    }

}
