package com.example.leaveserver.leave;

import com.example.leaveserver.employee.Employee;
import com.example.leaveserver.employee.EmployeeService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {
    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private LeaveService leaveService;

    @Test
    void approvingLeaveDeductsTheRequestedDaysFromBalance() {
        Employee employee = new Employee("Asha Patel", "asha@example.com");
        LeaveRequest leaveRequest = new LeaveRequest(
                employee,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 3),
                "Personal leave");

        when(leaveRequestRepository.findById(1L)).thenReturn(java.util.Optional.of(leaveRequest));

        LeaveRequest approved = leaveService.approve(1L);

        assertEquals(LeaveStatus.APPROVED, approved.getStatus());
        assertEquals(17, employee.getAnnualLeaveBalance());
    }

    @Test
    void endDateBeforeStartDateIsRejected() {
        LeaveDtos.CreateLeaveRequest request = new LeaveDtos.CreateLeaveRequest(
                1L,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 3),
                "Invalid leave");

        assertThrows(IllegalArgumentException.class, () -> leaveService.create(request));
    }
}
