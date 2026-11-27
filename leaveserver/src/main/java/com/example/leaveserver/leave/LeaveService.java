package com.example.leaveserver.leave;

import com.example.leaveserver.common.ResourceNotFoundException;
import com.example.leaveserver.employee.Employee;
import com.example.leaveserver.employee.EmployeeService;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaveService {
    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeService employeeService;

    public LeaveService(
            LeaveRequestRepository leaveRequestRepository,
            EmployeeService employeeService) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeService = employeeService;
    }

    public List<LeaveRequest> findAll() {
        return leaveRequestRepository.findAll();
    }

    public List<LeaveRequest> findByEmployee(Long employeeId) {
        employeeService.findById(employeeId);
        return leaveRequestRepository.findByEmployeeId(employeeId);
    }

    public LeaveRequest findById(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request", id));
    }

    @Transactional
    public LeaveRequest create(LeaveDtos.CreateLeaveRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        Employee employee = employeeService.findById(request.employeeId());
        int requestedDays = (int) ChronoUnit.DAYS.between(request.startDate(), request.endDate()) + 1;
        if (requestedDays > employee.getAnnualLeaveBalance()) {
            throw new IllegalArgumentException("Insufficient annual leave balance");
        }
        return leaveRequestRepository.save(
                new LeaveRequest(employee, request.startDate(), request.endDate(), request.reason()));
    }

    @Transactional
    public LeaveRequest approve(Long id) {
        LeaveRequest leaveRequest = findById(id);
        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Only pending leave requests can be approved");
        }
        int requestedDays = (int) ChronoUnit.DAYS.between(
                leaveRequest.getStartDate(), leaveRequest.getEndDate()) + 1;
        Employee employee = leaveRequest.getEmployee();
        if (requestedDays > employee.getAnnualLeaveBalance()) {
            throw new IllegalArgumentException("Insufficient annual leave balance");
        }
        leaveRequest.approve();
        employee.deductLeave(requestedDays);
        return leaveRequest;
    }

    @Transactional
    public LeaveRequest reject(Long id) {
        LeaveRequest leaveRequest = findById(id);
        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Only pending leave requests can be rejected");
        }
        leaveRequest.reject();
        return leaveRequest;
    }
}
