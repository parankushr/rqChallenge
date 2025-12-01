package com.reliaquest.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.reliaquest.api.config.CacheConfig.EmployeeCache;
import com.reliaquest.api.model.ApiResponse;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceCacheTest {

    @Mock
    private RestTemplate restTemplate;

    private EmployeeService employeeService;
    private EmployeeCache cache;
    private Employee employee1;
    private Employee employee2;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(restTemplate);
        cache = new EmployeeCache(300);
        ReflectionTestUtils.setField(employeeService, "cache", cache);

        employee1 = Employee.builder()
                .id("1")
                .employeeName("John Doe")
                .employeeSalary(100000)
                .employeeAge(30)
                .employeeTitle("Developer")
                .employeeEmail("john@company.com")
                .build();

        employee2 = Employee.builder()
                .id("2")
                .employeeName("Jane Smith")
                .employeeSalary(150000)
                .employeeAge(35)
                .employeeTitle("Senior Developer")
                .employeeEmail("jane@company.com")
                .build();
    }

    @Test
    void getAllEmployees_shouldCacheResults() {
        List<Employee> employees = Arrays.asList(employee1, employee2);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(employees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        List<Employee> result1 = employeeService.getAllEmployees();
        assertThat(result1).hasSize(2);

        List<Employee> result2 = employeeService.getAllEmployees();
        assertThat(result2).hasSize(2);

        verify(restTemplate, times(1))
                .exchange(eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getEmployeeById_shouldCacheResults() {
        String employeeId = "1";
        ApiResponse<Employee> apiResponse = new ApiResponse<>(employee1, "Success");
        ResponseEntity<ApiResponse<Employee>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee/" + employeeId),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        Employee result1 = employeeService.getEmployeeById(employeeId);
        assertThat(result1).isNotNull();
        assertThat(result1.getId()).isEqualTo(employeeId);

        Employee result2 = employeeService.getEmployeeById(employeeId);
        assertThat(result2).isNotNull();
        assertThat(result2.getId()).isEqualTo(employeeId);

        verify(restTemplate, times(1))
                .exchange(
                        eq("/api/v1/employee/" + employeeId),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class));
    }

    @Test
    void createEmployee_shouldEvictAllEmployeesCache() {
        List<Employee> employees = Arrays.asList(employee1, employee2);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(employees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        employeeService.getAllEmployees();
        assertThat(cache.size()).isGreaterThan(0);

        EmployeeInput input = EmployeeInput.builder()
                .name("New Employee")
                .salary(120000)
                .age(32)
                .title("Architect")
                .build();

        Employee createdEmployee = Employee.builder()
                .id("3")
                .employeeName("New Employee")
                .employeeSalary(120000)
                .employeeAge(32)
                .employeeTitle("Architect")
                .employeeEmail("new@company.com")
                .build();

        ApiResponse<Employee> createResponse = new ApiResponse<>(createdEmployee, "Success");
        ResponseEntity<ApiResponse<Employee>> createResponseEntity =
                new ResponseEntity<>(createResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.POST), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(createResponseEntity);

        employeeService.createEmployee(input);

        employeeService.getAllEmployees();
        verify(restTemplate, times(2))
                .exchange(eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void cacheEntry_shouldExpireAfterTTL() throws InterruptedException {
        EmployeeCache shortTTLCache = new EmployeeCache(1);
        ReflectionTestUtils.setField(employeeService, "cache", shortTTLCache);

        String employeeId = "1";
        ApiResponse<Employee> apiResponse = new ApiResponse<>(employee1, "Success");
        ResponseEntity<ApiResponse<Employee>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee/" + employeeId),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        employeeService.getEmployeeById(employeeId);

        Thread.sleep(1100);

        employeeService.getEmployeeById(employeeId);

        verify(restTemplate, times(2))
                .exchange(
                        eq("/api/v1/employee/" + employeeId),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class));
    }

    @Test
    void employeeService_shouldWorkWithoutCache() {
        EmployeeService serviceWithoutCache = new EmployeeService(restTemplate);

        List<Employee> employees = Arrays.asList(employee1, employee2);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(employees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        List<Employee> result = serviceWithoutCache.getAllEmployees();
        assertThat(result).hasSize(2);

        serviceWithoutCache.getAllEmployees();
        verify(restTemplate, times(2))
                .exchange(eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }
}
