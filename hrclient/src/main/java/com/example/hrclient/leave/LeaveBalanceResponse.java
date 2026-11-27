package com.example.hrclient.leave;

public record LeaveBalanceResponse(
        Long employeeId,
        String employeeName,
        int annualLeaveBalance) {
}
