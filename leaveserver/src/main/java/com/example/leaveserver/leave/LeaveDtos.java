package com.example.leaveserver.leave;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class LeaveDtos {
    public record CreateLeaveRequest(
            @NotNull Long employeeId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotBlank String reason
    ) {}

    public record LeaveResponse(
            Long id,
            Long employeeId,
            LocalDate startDate,
            LocalDate endDate,
            String reason,
            LeaveStatus status
    ) {
        public static LeaveResponse from(LeaveRequest leaveRequest) {
            return new LeaveResponse(
                    leaveRequest.getId(),
                    leaveRequest.getEmployee().getId(),
                    leaveRequest.getStartDate(),
                    leaveRequest.getEndDate(),
                    leaveRequest.getReason(),
                    leaveRequest.getStatus()
            );
        }
    }
}
