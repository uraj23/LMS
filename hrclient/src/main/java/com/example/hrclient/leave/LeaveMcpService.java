package com.example.hrclient.leave;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import java.time.LocalDate;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LeaveMcpService {
    private static final Logger logger = LoggerFactory.getLogger(LeaveMcpService.class);

    private final McpSyncClient mcpClient;
    private final ObjectMapper objectMapper;

    public LeaveMcpService(McpSyncClient mcpClient, ObjectMapper objectMapper) {
        this.mcpClient = mcpClient;
        this.objectMapper = objectMapper;
    }

    public LeaveApplicationResponse applyLeave(ApplyLeaveRequest request) {
        McpSchema.CallToolResult result = callTool("apply_leave", () -> mcpClient.callTool(new McpSchema.CallToolRequest(
                "apply_leave",
                Map.of(
                        "employeeId", request.employeeId(),
                        "startDate", request.startDate().toString(),
                        "endDate", request.endDate().toString(),
                        "reason", request.reason()))));
        return readResult(result, LeaveApplicationResponse.class);
    }

    public LeaveBalanceResponse getLeaveBalance(long employeeId) {
        McpSchema.CallToolResult result = callTool("get_leave_balance", () -> mcpClient.callTool(new McpSchema.CallToolRequest(
                "get_leave_balance",
                Map.of("employeeId", employeeId))));
        return readResult(result, LeaveBalanceResponse.class);
    }

    private McpSchema.CallToolResult callTool(
            String toolName,
            Supplier<McpSchema.CallToolResult> operation) {
        long start = System.nanoTime();
        logger.info("Invoking MCP tool {}", toolName);
        try {
            McpSchema.CallToolResult result = operation.get();
            long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
            if (result.isError()) {
                logger.warn("MCP tool {} returned an error after {} ms", toolName, elapsedMillis);
            } else {
                logger.info("MCP tool {} completed in {} ms", toolName, elapsedMillis);
            }
            return result;
        } catch (RuntimeException exception) {
            long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
            logger.warn("MCP tool {} failed after {} ms", toolName, elapsedMillis);
            throw exception;
        }
    }

    private <T> T readResult(McpSchema.CallToolResult result, Class<T> responseType) {
        if (result.isError()) {
            String message = result.content().stream()
                    .filter(McpSchema.TextContent.class::isInstance)
                    .map(McpSchema.TextContent.class::cast)
                    .map(McpSchema.TextContent::text)
                    .findFirst()
                    .orElse("The leave server returned an MCP tool error");
            throw new LeaveServerException(message);
        }

        Object structuredContent = result.structuredContent();
        if (structuredContent != null) {
            return objectMapper.convertValue(structuredContent, responseType);
        }

        String text = result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(McpSchema.TextContent.class::cast)
                .map(McpSchema.TextContent::text)
                .findFirst()
                .orElseThrow(() -> new LeaveServerException("The leave server returned an empty MCP result"));
        try {
            return objectMapper.readValue(text, responseType);
        } catch (JsonProcessingException exception) {
            throw new LeaveServerException("The leave server returned an unexpected MCP response", exception);
        }
    }
}
