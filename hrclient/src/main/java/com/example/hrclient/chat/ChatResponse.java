package com.example.hrclient.chat;

import com.example.hrclient.leave.LeaveApplicationResponse;
import java.time.LocalDate;

public record ChatResponse(
        String conversationId,
        Status status,
        String message,
        LeaveProposal proposal,
        LeaveApplicationResponse leaveRequest) {

    public enum Status {
        NEED_DETAILS,
        AWAITING_CONFIRMATION,
        SUBMITTED,
        CANCELLED
    }

    public record LeaveProposal(
            LocalDate startDate,
            LocalDate endDate,
            String reason) {
    }
}
