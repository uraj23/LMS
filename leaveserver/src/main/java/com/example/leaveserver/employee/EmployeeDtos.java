package com.example.leaveserver.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class EmployeeDtos {
    public record CreateEmployeeRequest(
            @NotBlank String name,
            @NotBlank @Email String email
    ) {}

    public record EmployeeResponse(
            Long id,
            String name,
            String email,
            int annualLeaveBalance
    ) {
        public static EmployeeResponse from(Employee employee) {
            return new EmployeeResponse(
                    employee.getId(),
                    employee.getName(),
                    employee.getEmail(),
                    employee.getAnnualLeaveBalance()
            );
        }
    }
}
