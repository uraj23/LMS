package com.example.leaveserver.employee;

import com.example.leaveserver.common.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {
    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public List<Employee> findAll() {
        return employeeRepository.findAll();
    }

    public Employee findById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    @Transactional
    public Employee create(EmployeeDtos.CreateEmployeeRequest request) {
        if (employeeRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalArgumentException("An employee already exists with that email");
        }
        return employeeRepository.save(new Employee(request.name(), request.email()));
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = findById(id);
        employeeRepository.delete(employee);
    }
}
