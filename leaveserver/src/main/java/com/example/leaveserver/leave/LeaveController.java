package com.example.leaveserver.leave;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {
    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping
    public List<LeaveDtos.LeaveResponse> getAll() {
        return leaveService.findAll().stream()
                .map(LeaveDtos.LeaveResponse::from)
                .toList();
    }

    @GetMapping("/employee/{employeeId}")
    public List<LeaveDtos.LeaveResponse> getByEmployee(@PathVariable Long employeeId) {
        return leaveService.findByEmployee(employeeId).stream()
                .map(LeaveDtos.LeaveResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveDtos.LeaveResponse create(@Valid @RequestBody LeaveDtos.CreateLeaveRequest request) {
        return LeaveDtos.LeaveResponse.from(leaveService.create(request));
    }

    @PutMapping("/{id}/approve")
    public LeaveDtos.LeaveResponse approve(@PathVariable Long id) {
        return LeaveDtos.LeaveResponse.from(leaveService.approve(id));
    }

    @PutMapping("/{id}/reject")
    public LeaveDtos.LeaveResponse reject(@PathVariable Long id) {
        return LeaveDtos.LeaveResponse.from(leaveService.reject(id));
    }
}
