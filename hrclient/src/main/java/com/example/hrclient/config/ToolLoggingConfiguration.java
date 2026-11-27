package com.example.hrclient.config;

import java.util.Arrays;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ToolLoggingConfiguration {
    @Bean
    ToolCallbackProvider loggingToolCallbackProvider(SyncMcpToolCallbackProvider mcpToolCallbacks) {
        ToolCallback[] callbacks = Arrays.stream(mcpToolCallbacks.getToolCallbacks())
                .map(LoggedToolCallback::new)
                .toArray(ToolCallback[]::new);
        return ToolCallbackProvider.from(callbacks);
    }

    private static final class LoggedToolCallback implements ToolCallback {
        private static final Logger logger = LoggerFactory.getLogger(LoggedToolCallback.class);

        private final ToolCallback delegate;
        private final String toolName;

        private LoggedToolCallback(ToolCallback delegate) {
            this.delegate = delegate;
            this.toolName = delegate.getToolDefinition().name();
        }

        @Override
        public org.springframework.ai.tool.definition.ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public org.springframework.ai.tool.metadata.ToolMetadata getToolMetadata() {
            return delegate.getToolMetadata();
        }

        @Override
        public String call(String toolInput) {
            return logCall(() -> delegate.call(toolInput));
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            return logCall(() -> delegate.call(toolInput, toolContext));
        }

        private String logCall(Supplier<String> operation) {
            long start = System.nanoTime();
            logger.info("Invoking MCP tool {}", toolName);
            try {
                String result = operation.get();
                logger.info("MCP tool {} completed in {} ms", toolName, elapsedMillis(start));
                return result;
            } catch (RuntimeException exception) {
                logger.warn("MCP tool {} failed after {} ms", toolName, elapsedMillis(start));
                throw exception;
            }
        }

        private long elapsedMillis(long start) {
            return (System.nanoTime() - start) / 1_000_000;
        }
    }
}
