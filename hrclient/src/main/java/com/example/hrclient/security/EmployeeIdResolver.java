package com.example.hrclient.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class EmployeeIdResolver {
    private final String employeeIdClaim;

    public EmployeeIdResolver(
            @Value("${hrclient.security.employee-id-claim:employee_id}") String employeeIdClaim) {
        this.employeeIdClaim = employeeIdClaim;
    }

    public long resolve(Jwt jwt) {
        Object claim = jwt.getClaims().get(employeeIdClaim);
        if (claim == null) {
            throw new AccessDeniedException("The access token is missing the employee identity claim");
        }

        try {
            long employeeId = Long.parseLong(claim.toString());
            if (employeeId <= 0) {
                throw new NumberFormatException("Employee ID must be positive");
            }
            return employeeId;
        } catch (NumberFormatException exception) {
            throw new AccessDeniedException("The access token has an invalid employee identity claim");
        }
    }
}
