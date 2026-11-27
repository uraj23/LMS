package com.example.hrclient.chat;

import com.example.hrclient.leave.ApplyLeaveRequest;
import com.example.hrclient.leave.LeaveApplicationResponse;
import com.example.hrclient.leave.LeaveMcpService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai")
public class HrChatService {
    private static final Duration CONVERSATION_TTL = Duration.ofMinutes(15);
    private static final String EXTRACTION_INSTRUCTIONS = """
            Extract a leave request from the user's latest message.
            Return only facts the user stated. Do not invent a date, number of days, or reason.
            Use ISO format YYYY-MM-DD for startDate. Use a positive integer for numberOfDays.
            Set any missing value to null. The employee identity is supplied separately and must not be inferred.
            """;

    private final ChatClient proposalChatClient;
    private final LeaveMcpService leaveMcpService;
    private final ConcurrentHashMap<ConversationKey, ConversationState> conversations = new ConcurrentHashMap<>();

    public HrChatService(
            @Qualifier("proposalChatClient") ChatClient proposalChatClient,
            LeaveMcpService leaveMcpService) {
        this.proposalChatClient = proposalChatClient;
        this.leaveMcpService = leaveMcpService;
    }

    public ChatResponse handle(long employeeId, ChatRequest request) {
        Instant now = Instant.now();
        conversations.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
        String conversationId = StringUtils.hasText(request.conversationId())
                ? request.conversationId().trim()
                : UUID.randomUUID().toString();
        ConversationKey key = new ConversationKey(employeeId, conversationId);
        ConversationState state = conversations.get(key);

        if (state != null && state.status() == ChatResponse.Status.AWAITING_CONFIRMATION) {
            return handleConfirmation(key, conversationId, request.message(), state);
        }

        if (state == null && isConfirmation(request.message())) {
            return response(
                    conversationId,
                    ChatResponse.Status.NEED_DETAILS,
                    "There is no active leave proposal to confirm. Please describe the leave you need.",
                    null,
                    null);
        }

        return collectDetails(key, conversationId, employeeId, request.message(), state);
    }

    private ChatResponse handleConfirmation(
            ConversationKey key,
            String conversationId,
            String message,
            ConversationState state) {
        if (isConfirmation(message)) {
            if (!conversations.remove(key, state)) {
                return response(
                        conversationId,
                        ChatResponse.Status.NEED_DETAILS,
                        "This leave request is already being submitted. Please check the leave request list before trying again.",
                        null,
                        null);
            }
            LeaveApplicationResponse leaveRequest = leaveMcpService.applyLeave(state.leaveRequest());
            return response(
                    conversationId,
                    ChatResponse.Status.SUBMITTED,
                    "Your leave request was submitted and is pending approval.",
                    null,
                    leaveRequest);
        }

        if (isCancellation(message)) {
            conversations.remove(key, state);
            return response(
                    conversationId,
                    ChatResponse.Status.CANCELLED,
                    "The leave request was cancelled and was not submitted.",
                    null,
                    null);
        }

        return response(
                conversationId,
                ChatResponse.Status.AWAITING_CONFIRMATION,
                "Reply yes to submit this request, or no to cancel it.",
                state.proposal(),
                null);
    }

    private ChatResponse collectDetails(
            ConversationKey key,
            String conversationId,
            long employeeId,
            String message,
            ConversationState previousState) {
        LeaveIntent previous = previousState == null ? null : previousState.details();
        String knownDetails = previous == null
                ? "No details have been collected yet."
                : "Previously collected details: startDate=%s, numberOfDays=%s, reason=%s."
                        .formatted(previous.startDate(), previous.numberOfDays(), previous.reason());
        LeaveIntent extracted = proposalChatClient.prompt()
                .system(EXTRACTION_INSTRUCTIONS)
                .user(knownDetails + "\nLatest user message: " + message)
                .call()
                .entity(LeaveIntent.class);
        if (extracted == null) {
            throw new IllegalStateException("The chat model did not return leave details");
        }

        LeaveIntent details = merge(previous, extracted);
        if (details.numberOfDays() != null
                && (details.numberOfDays() < 1 || details.numberOfDays() > 365)) {
            conversations.put(key, collecting(details));
            return response(
                    conversationId,
                    ChatResponse.Status.NEED_DETAILS,
                    "Please provide a number of leave days between 1 and 365.",
                    null,
                    null);
        }

        if (details.startDate() == null || details.numberOfDays() == null || !StringUtils.hasText(details.reason())) {
            conversations.put(key, collecting(details));
            return response(
                    conversationId,
                    ChatResponse.Status.NEED_DETAILS,
                    missingDetailsMessage(details),
                    null,
                    null);
        }

        LocalDate endDate = details.startDate().plusDays(details.numberOfDays() - 1L);
        ApplyLeaveRequest leaveRequest = new ApplyLeaveRequest(
                employeeId,
                details.startDate(),
                endDate,
                details.reason().trim());
        ChatResponse.LeaveProposal proposal = new ChatResponse.LeaveProposal(
                leaveRequest.startDate(),
                leaveRequest.endDate(),
                leaveRequest.reason());
        ConversationState awaitingConfirmation = new ConversationState(
                details,
                leaveRequest,
                proposal,
                ChatResponse.Status.AWAITING_CONFIRMATION,
                Instant.now().plus(CONVERSATION_TTL));
        conversations.put(key, awaitingConfirmation);

        return response(
                conversationId,
                ChatResponse.Status.AWAITING_CONFIRMATION,
                "Please confirm: request leave from %s through %s for “%s”? Reply yes to submit or no to cancel."
                        .formatted(proposal.startDate(), proposal.endDate(), proposal.reason()),
                proposal,
                null);
    }

    private LeaveIntent merge(LeaveIntent previous, LeaveIntent extracted) {
        if (previous == null) {
            return extracted;
        }
        return new LeaveIntent(
                extracted.startDate() != null ? extracted.startDate() : previous.startDate(),
                extracted.numberOfDays() != null ? extracted.numberOfDays() : previous.numberOfDays(),
                StringUtils.hasText(extracted.reason()) ? extracted.reason() : previous.reason());
    }

    private ConversationState collecting(LeaveIntent details) {
        return new ConversationState(
                details,
                null,
                null,
                ChatResponse.Status.NEED_DETAILS,
                Instant.now().plus(CONVERSATION_TTL));
    }

    private String missingDetailsMessage(LeaveIntent details) {
        if (details.startDate() == null) {
            return "What date should the leave start?";
        }
        if (details.numberOfDays() == null) {
            return "How many days of leave do you need?";
        }
        return "What reason should I include in the leave request?";
    }

    private boolean isConfirmation(String message) {
        String normalized = normalize(message);
        return normalized.equals("yes") || normalized.equals("confirm") || normalized.equals("submit");
    }

    private boolean isCancellation(String message) {
        String normalized = normalize(message);
        return normalized.equals("no") || normalized.equals("cancel");
    }

    private String normalize(String message) {
        return message.trim().toLowerCase(Locale.ROOT).replaceAll("[.!?]+$", "");
    }

    private ChatResponse response(
            String conversationId,
            ChatResponse.Status status,
            String message,
            ChatResponse.LeaveProposal proposal,
            LeaveApplicationResponse leaveRequest) {
        return new ChatResponse(conversationId, status, message, proposal, leaveRequest);
    }

    private record ConversationKey(long employeeId, String conversationId) {
    }

    private record ConversationState(
            LeaveIntent details,
            ApplyLeaveRequest leaveRequest,
            ChatResponse.LeaveProposal proposal,
            ChatResponse.Status status,
            Instant expiresAt) {
    }
}
