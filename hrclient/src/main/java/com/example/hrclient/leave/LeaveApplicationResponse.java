package com.example.hrclient.leave;

import java.time.LocalDate;

public record LeaveApplicationResponse(
        Long id,
        Long employeeId,
        LocalDate startDate,
        LocalDate endDate,
        String reason,
        String status) {
}
