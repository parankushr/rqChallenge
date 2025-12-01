package com.reliaquest.api.service;

import com.reliaquest.api.config.CacheConfig.EmployeeCache;
import com.reliaquest.api.model.ApiResponse;
import com.reliaquest.api.model.DeleteEmployeeInput;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
public class EmployeeService {

    private static final String EMPLOYEE_API_PATH = "/api/v1/employee";
    private static final String CACHE_KEY_ALL_EMPLOYEES = "all_employees";
    private static final String CACHE_KEY_EMPLOYEE_PREFIX = "employee_";

    private final RestTemplate restTemplate;

    @Autowired(required = false)
    private EmployeeCache cache;

    public EmployeeService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Retrieves all employees from the external API
     *
     * @return List of all employees
     */
    public List<Employee> getAllEmployees() {
        log.info("Fetching all employees");

        if (cache != null) {
            List<Employee> cachedEmployees = cache.get(CACHE_KEY_ALL_EMPLOYEES);
            if (cachedEmployees != null) {
                log.info("Returning {} employees from cache", cachedEmployees.size());
                return cachedEmployees;
            }
        }

        try {
            ResponseEntity<ApiResponse<List<Employee>>> response = restTemplate.exchange(
                    EMPLOYEE_API_PATH,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<ApiResponse<List<Employee>>>() {});

            if (response.getBody() != null && response.getBody().getData() != null) {
                List<Employee> employees = response.getBody().getData();
                log.info("Successfully fetched {} employees", employees.size());

                if (cache != null) {
                    cache.put(CACHE_KEY_ALL_EMPLOYEES, employees);
                }

                return employees;
            }

            log.warn("Received empty response when fetching employees");
            return Collections.emptyList();
        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("Rate limited by external API when fetching all employees");
            throw e;
        } catch (RestClientException e) {
            log.error("Error fetching employees from external API", e);
            throw new RuntimeException("Failed to fetch employees", e);
        }
    }

    /**
     * Searches for employees whose name contains the search string
     *
     * @param searchString The string to search for in employee names
     * @return List of employees matching the search criteria
     */
    public List<Employee> getEmployeesByNameSearch(String searchString) {
        log.info("Searching for employees with name containing: {}", searchString);

        if (searchString == null || searchString.trim().isEmpty()) {
            log.warn("Search string is empty, returning empty list");
            return Collections.emptyList();
        }

        List<Employee> allEmployees = getAllEmployees();
        List<Employee> matchingEmployees = allEmployees.stream()
                .filter(employee -> employee.getEmployeeName() != null
                        && employee.getEmployeeName().toLowerCase().contains(searchString.toLowerCase()))
                .collect(Collectors.toList());

        log.info("Found {} employees matching search string: {}", matchingEmployees.size(), searchString);
        return matchingEmployees;
    }

    /**
     * Retrieves a single employee by ID
     *
     * @param id The employee ID
     * @return The employee with the specified ID
     */
    public Employee getEmployeeById(String id) {
        log.info("Fetching employee with id: {}", id);

        String cacheKey = CACHE_KEY_EMPLOYEE_PREFIX + id;
        if (cache != null) {
            Employee cachedEmployee = cache.get(cacheKey);
            if (cachedEmployee != null) {
                log.info("Returning employee from cache: {}", cachedEmployee.getEmployeeName());
                return cachedEmployee;
            }
        }

        try {
            ResponseEntity<ApiResponse<Employee>> response = restTemplate.exchange(
                    EMPLOYEE_API_PATH + "/" + id,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<ApiResponse<Employee>>() {});

            if (response.getBody() != null && response.getBody().getData() != null) {
                Employee employee = response.getBody().getData();
                log.info("Successfully fetched employee: {}", employee.getEmployeeName());

                if (cache != null) {
                    cache.put(cacheKey, employee);
                }

                return employee;
            }

            log.warn("No employee found with id: {}", id);
            return null;
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("Employee not found with id: {}", id);
            throw e; // Let it propagate for proper 404 handling
        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("Rate limited by external API when fetching employee by id");
            throw e; // Let GlobalExceptionHandler handle it with proper 429 response
        } catch (RestClientException e) {
            log.error("Error fetching employee with id: {}", id, e);
            throw new RuntimeException("Failed to fetch employee", e);
        }
    }

    /**
     * Retrieves the highest salary among all employees
     *
     * @return The highest salary value
     */
    public Integer getHighestSalaryOfEmployees() {
        log.info("Calculating highest salary of all employees");
        List<Employee> employees = getAllEmployees();

        if (employees.isEmpty()) {
            log.warn("No employees found, returning 0");
            return 0;
        }

        Integer highestSalary = employees.stream()
                .map(Employee::getEmployeeSalary)
                .filter(salary -> salary != null)
                .max(Integer::compareTo)
                .orElse(0);

        log.info("Highest salary found: {}", highestSalary);
        return highestSalary;
    }

    /**
     * Retrieves the names of the top 10 highest earning employees
     *
     * @return List of employee names sorted by salary (highest first)
     */
    public List<String> getTopTenHighestEarningEmployeeNames() {
        log.info("Fetching top 10 highest earning employee names");
        List<Employee> employees = getAllEmployees();

        List<String> topTenNames = employees.stream()
                .filter(employee -> employee.getEmployeeSalary() != null)
                .sorted(Comparator.comparing(Employee::getEmployeeSalary).reversed())
                .limit(10)
                .map(Employee::getEmployeeName)
                .collect(Collectors.toList());

        log.info("Found {} top earning employees", topTenNames.size());
        return topTenNames;
    }

    /**
     * Creates a new employee
     *
     * @param employeeInput The employee data to create
     * @return The created employee
     */
    public Employee createEmployee(EmployeeInput employeeInput) {
        log.info("Creating new employee: {}", employeeInput.getName());
        try {
            HttpEntity<EmployeeInput> request = new HttpEntity<>(employeeInput);
            ResponseEntity<ApiResponse<Employee>> response = restTemplate.exchange(
                    EMPLOYEE_API_PATH,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<ApiResponse<Employee>>() {});

            if (response.getBody() != null && response.getBody().getData() != null) {
                Employee createdEmployee = response.getBody().getData();
                log.info("Successfully created employee with id: {}", createdEmployee.getId());

                if (cache != null) {
                    cache.delete(CACHE_KEY_ALL_EMPLOYEES);
                    log.debug("Evicted all employees cache after creating new employee");
                }

                return createdEmployee;
            }

            log.error("Failed to create employee, received empty response");
            throw new RuntimeException("Failed to create employee");
        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("Rate limited by external API when creating employee");
            throw e; // Let GlobalExceptionHandler handle it with proper 429 response
        } catch (RestClientException e) {
            log.error("Error creating employee: {}", employeeInput.getName(), e);
            throw new RuntimeException("Failed to create employee", e);
        }
    }

    /**
     * Deletes an employee by ID
     *
     * @param id The employee ID to delete
     * @return The name of the deleted employee
     */
    public String deleteEmployeeById(String id) {
        log.info("Deleting employee with id: {}", id);

        // First, get the employee to retrieve their name
        Employee employee = getEmployeeById(id);
        if (employee == null) {
            log.error("Cannot delete employee, employee not found with id: {}", id);
            throw new RuntimeException("Employee not found with id: " + id);
        }

        String employeeName = employee.getEmployeeName();

        try {
            DeleteEmployeeInput deleteInput = new DeleteEmployeeInput(employeeName);
            HttpEntity<DeleteEmployeeInput> request = new HttpEntity<>(deleteInput);

            ResponseEntity<ApiResponse<Boolean>> response = restTemplate.exchange(
                    EMPLOYEE_API_PATH,
                    HttpMethod.DELETE,
                    request,
                    new ParameterizedTypeReference<ApiResponse<Boolean>>() {});

            if (response.getBody() != null
                    && Boolean.TRUE.equals(response.getBody().getData())) {
                log.info("Successfully deleted employee: {}", employeeName);

                if (cache != null) {
                    cache.delete(CACHE_KEY_ALL_EMPLOYEES);
                    cache.delete(CACHE_KEY_EMPLOYEE_PREFIX + id);
                    log.debug("Evicted cache entries after deleting employee with id: {}", id);
                }

                return employeeName;
            }

            log.error("Failed to delete employee with id: {}", id);
            throw new RuntimeException("Failed to delete employee");
        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("Rate limited by external API when deleting employee");
            throw e; // Let GlobalExceptionHandler handle it with proper 429 response
        } catch (RestClientException e) {
            log.error("Error deleting employee with id: {}", id, e);
            throw new RuntimeException("Failed to delete employee", e);
        }
    }
}
