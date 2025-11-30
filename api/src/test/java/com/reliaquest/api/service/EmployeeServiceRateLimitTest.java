package com.reliaquest.api.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

import com.reliaquest.api.model.ApiResponse;
import com.reliaquest.api.model.Employee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

/**
 * Tests that HttpClientErrorException.TooManyRequests (429) propagates correctly to GlobalExceptionHandler.
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceRateLimitTest {

    @Mock
    private RestTemplate restTemplate;

    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(restTemplate);
    }

    @Test
    void getAllEmployees_shouldPropagateTooManyRequestsException() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenThrow(HttpClientErrorException.TooManyRequests.create(
                        org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", null, null, null));

        assertThatThrownBy(() -> employeeService.getAllEmployees())
                .isInstanceOf(HttpClientErrorException.TooManyRequests.class)
                .hasMessageContaining("429");
    }

    @Test
    void createEmployee_shouldPropagateTooManyRequestsException() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(), any(ParameterizedTypeReference.class)))
                .thenThrow(HttpClientErrorException.TooManyRequests.create(
                        org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", null, null, null));

        assertThatThrownBy(() -> employeeService.createEmployee(com.reliaquest.api.model.EmployeeInput.builder()
                        .name("Test")
                        .salary(50000)
                        .age(30)
                        .title("Engineer")
                        .build()))
                .isInstanceOf(HttpClientErrorException.TooManyRequests.class);
    }

    @Test
    void deleteEmployeeById_shouldPropagateTooManyRequestsException() {
        Employee employee = Employee.builder()
                .id("123")
                .employeeName("John Doe")
                .employeeSalary(50000)
                .employeeAge(30)
                .employeeTitle("Engineer")
                .build();

        ApiResponse<Employee> getResponse = new ApiResponse<>(employee, "Success");
        org.springframework.http.ResponseEntity<ApiResponse<Employee>> getResponseEntity =
                new org.springframework.http.ResponseEntity<>(getResponse, org.springframework.http.HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee/123"),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(getResponseEntity);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.DELETE), any(), any(ParameterizedTypeReference.class)))
                .thenThrow(HttpClientErrorException.TooManyRequests.create(
                        org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", null, null, null));

        assertThatThrownBy(() -> employeeService.deleteEmployeeById("123"))
                .isInstanceOf(HttpClientErrorException.TooManyRequests.class);
    }
}
