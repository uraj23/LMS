package com.example.hrclient.chat;

import com.example.hrclient.leave.ApplyLeaveRequest;
import com.example.hrclient.leave.LeaveApplicationResponse;
import com.example.hrclient.leave.LeaveMcpService;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.ai.chat.client.ChatClient;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HrChatServiceTest {
    @Mock
    private ChatClient proposalChatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    @Mock
    private LeaveMcpService leaveMcpService;

    @InjectMocks
    private HrChatService hrChatService;

    @BeforeEach
    void setUp() {
        when(proposalChatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
    }

    @Test
    void submitsOnlyAfterTheUserConfirmsTheProposal() {
        LocalDate startDate = LocalDate.of(2026, 12, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 3);
        when(responseSpec.entity(LeaveIntent.class))
                .thenReturn(new LeaveIntent(startDate, 3, "Personal leave"));
        LeaveApplicationResponse submitted = new LeaveApplicationResponse(
                7L, 42L, startDate, endDate, "Personal leave", "PENDING");
        when(leaveMcpService.applyLeave(new ApplyLeaveRequest(
                42L, startDate, endDate, "Personal leave"))).thenReturn(submitted);

        ChatResponse proposal = hrChatService.handle(
                42L,
                new ChatRequest(null, "I want three days starting December 1 for personal leave"));

        assertEquals(ChatResponse.Status.AWAITING_CONFIRMATION, proposal.status());
        assertEquals(LocalDate.of(2026, 12, 3), proposal.proposal().endDate());
        assertNull(proposal.leaveRequest());
        verify(leaveMcpService, never()).applyLeave(org.mockito.ArgumentMatchers.any());

        ChatResponse result = hrChatService.handle(
                42L,
                new ChatRequest(proposal.conversationId(), "yes"));

        assertEquals(ChatResponse.Status.SUBMITTED, result.status());
        assertEquals(7L, result.leaveRequest().id());
        verify(leaveMcpService).applyLeave(new ApplyLeaveRequest(
                42L, startDate, endDate, "Personal leave"));
    }

    @Test
    void asksForMissingReasonWithoutCallingTheLeaveTool() {
        when(responseSpec.entity(LeaveIntent.class))
                .thenReturn(new LeaveIntent(LocalDate.of(2026, 12, 1), 3, null));

        ChatResponse result = hrChatService.handle(
                42L,
                new ChatRequest("conversation-2", "I want three days starting 2026-12-01"));

        assertEquals(ChatResponse.Status.NEED_DETAILS, result.status());
        verify(leaveMcpService, never()).applyLeave(org.mockito.ArgumentMatchers.any());
    }
}
