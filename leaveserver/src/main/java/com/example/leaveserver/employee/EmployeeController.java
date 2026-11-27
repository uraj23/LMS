package com.example.leaveserver.employee;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    public List<EmployeeDtos.EmployeeResponse> getAll() {
        return employeeService.findAll().stream()
                .map(EmployeeDtos.EmployeeResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public EmployeeDtos.EmployeeResponse getById(@PathVariable Long id) {
        return EmployeeDtos.EmployeeResponse.from(employeeService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDtos.EmployeeResponse create(
            @Valid @RequestBody EmployeeDtos.CreateEmployeeRequest request) {
        return EmployeeDtos.EmployeeResponse.from(employeeService.create(request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        employeeService.delete(id);
    }
}
