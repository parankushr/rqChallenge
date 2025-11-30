package com.reliaquest.api.controller;

import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import com.reliaquest.api.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/employee")
@RequiredArgsConstructor
public class EmployeeController implements IEmployeeController<Employee, EmployeeInput> {

    private final EmployeeService employeeService;

    @Override
    public ResponseEntity<List<Employee>> getAllEmployees() {
        log.info("GET request to fetch all employees");
        try {
            List<Employee> employees = employeeService.getAllEmployees();
            log.info("Successfully retrieved {} employees", employees.size());
            return ResponseEntity.ok(employees);
        } catch (Exception e) {
            log.error("Error fetching all employees", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Override
    public ResponseEntity<List<Employee>> getEmployeesByNameSearch(String searchString) {
        log.info("GET request to search employees by name: {}", searchString);
        try {
            List<Employee> employees = employeeService.getEmployeesByNameSearch(searchString);
            log.info("Found {} employees matching search string: {}", employees.size(), searchString);
            return ResponseEntity.ok(employees);
        } catch (Exception e) {
            log.error("Error searching employees by name: {}", searchString, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Override
    public ResponseEntity<Employee> getEmployeeById(String id) {
        log.info("GET request to fetch employee by id: {}", id);
        Employee employee = employeeService.getEmployeeById(id);
        if (employee == null) {
            log.warn("Employee not found with id: {}", id);
            return ResponseEntity.notFound().build();
        }
        log.info("Successfully retrieved employee: {}", employee.getEmployeeName());
        return ResponseEntity.ok(employee);
    }

    @Override
    public ResponseEntity<Integer> getHighestSalaryOfEmployees() {
        log.info("GET request to fetch highest salary");
        try {
            Integer highestSalary = employeeService.getHighestSalaryOfEmployees();
            log.info("Highest salary: {}", highestSalary);
            return ResponseEntity.ok(highestSalary);
        } catch (Exception e) {
            log.error("Error fetching highest salary", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Override
    public ResponseEntity<List<String>> getTopTenHighestEarningEmployeeNames() {
        log.info("GET request to fetch top 10 highest earning employee names");
        try {
            List<String> topTenNames = employeeService.getTopTenHighestEarningEmployeeNames();
            log.info("Successfully retrieved {} top earning employee names", topTenNames.size());
            return ResponseEntity.ok(topTenNames);
        } catch (Exception e) {
            log.error("Error fetching top 10 highest earning employee names", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Override
    public ResponseEntity<Employee> createEmployee(@Valid EmployeeInput employeeInput) {
        log.info("POST request to create employee: {}", employeeInput.getName());
        try {
            Employee createdEmployee = employeeService.createEmployee(employeeInput);
            log.info("Successfully created employee with id: {}", createdEmployee.getId());
            return ResponseEntity.ok(createdEmployee);
        } catch (Exception e) {
            log.error("Error creating employee: {}", employeeInput.getName(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Override
    public ResponseEntity<String> deleteEmployeeById(String id) {
        log.info("DELETE request to delete employee by id: {}", id);
        try {
            String deletedEmployeeName = employeeService.deleteEmployeeById(id);
            log.info("Successfully deleted employee: {}", deletedEmployeeName);
            return ResponseEntity.ok(deletedEmployeeName);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                log.warn("Employee not found with id: {}", id);
                return ResponseEntity.notFound().build();
            }
            log.error("Error deleting employee by id: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        } catch (Exception e) {
            log.error("Error deleting employee by id: {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
