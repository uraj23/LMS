package com.example.leaveserver.mcp;

import com.example.leaveserver.employee.Employee;
import com.example.leaveserver.employee.EmployeeService;
import com.example.leaveserver.leave.LeaveDtos;
import com.example.leaveserver.leave.LeaveRequest;
import com.example.leaveserver.leave.LeaveService;
import java.time.LocalDate;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class LeaveMcpTools {
    private final EmployeeService employeeService;
    private final LeaveService leaveService;

    public LeaveMcpTools(EmployeeService employeeService, LeaveService leaveService) {
        this.employeeService = employeeService;
        this.leaveService = leaveService;
    }

    @McpTool(
            name = "apply_leave",
            description = "Submit a leave request for an employee",
            generateOutputSchema = true)
    public LeaveDtos.LeaveResponse applyLeave(
            @McpToolParam(description = "Employee ID", required = true) long employeeId,
            @McpToolParam(description = "Leave start date in YYYY-MM-DD format", required = true) String startDate,
            @McpToolParam(description = "Leave end date in YYYY-MM-DD format", required = true) String endDate,
            @McpToolParam(description = "Reason for the leave", required = true) String reason) {
        LeaveRequest leaveRequest = leaveService.create(new LeaveDtos.CreateLeaveRequest(
                employeeId,
                LocalDate.parse(startDate),
                LocalDate.parse(endDate),
                reason));
        return LeaveDtos.LeaveResponse.from(leaveRequest);
    }

    @McpTool(
            name = "get_leave_balance",
            description = "Get the remaining annual leave balance for an employee",
            generateOutputSchema = true,
            annotations = @McpTool.McpAnnotations(
                    readOnlyHint = true,
                    destructiveHint = false,
                    idempotentHint = true,
                    openWorldHint = false))
    public LeaveBalanceResponse getLeaveBalance(
            @McpToolParam(description = "Employee ID", required = true) long employeeId) {
        Employee employee = employeeService.findById(employeeId);
        return new LeaveBalanceResponse(
                employee.getId(),
                employee.getName(),
                employee.getAnnualLeaveBalance());
    }

    public record LeaveBalanceResponse(
            long employeeId,
            String employeeName,
            int annualLeaveBalance) {
    }
}
