package com.example.hrclient.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai")
public class ChatConfiguration {
    @Bean
    ChatClient chatClient(
            ChatClient.Builder builder,
            @Qualifier("loggingToolCallbackProvider") ToolCallbackProvider toolCallbackProvider) {
        return builder.defaultToolCallbacks(toolCallbackProvider).build();
    }

    @Bean
    @Qualifier("proposalChatClient")
    ChatClient proposalChatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
