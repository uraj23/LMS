package com.example.hrclient.leave;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hr")
public class LeaveController {
    private final LeaveMcpService leaveMcpService;

    public LeaveController(LeaveMcpService leaveMcpService) {
        this.leaveMcpService = leaveMcpService;
    }

    @PostMapping("/leave-requests")
    public LeaveApplicationResponse applyLeave(@Valid @RequestBody ApplyLeaveRequest request) {
        return leaveMcpService.applyLeave(request);
    }

    @GetMapping("/employees/{employeeId}/leave-balance")
    public LeaveBalanceResponse getLeaveBalance(@PathVariable long employeeId) {
        return leaveMcpService.getLeaveBalance(employeeId);
    }
}
