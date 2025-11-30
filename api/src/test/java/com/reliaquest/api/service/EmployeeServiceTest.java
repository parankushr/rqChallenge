package com.reliaquest.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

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
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private EmployeeService employeeService;

    private Employee employee1;
    private Employee employee2;
    private Employee employee3;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(restTemplate);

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

        employee3 = Employee.builder()
                .id("3")
                .employeeName("Bob Johnson")
                .employeeSalary(80000)
                .employeeAge(28)
                .employeeTitle("Junior Developer")
                .employeeEmail("bob@company.com")
                .build();
    }

    @Test
    void getAllEmployees_shouldReturnAllEmployees() {
        List<Employee> employees = Arrays.asList(employee1, employee2, employee3);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(employees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        List<Employee> result = employeeService.getAllEmployees();

        assertThat(result).hasSize(3);
        assertThat(result).containsExactly(employee1, employee2, employee3);
    }

    @Test
    void getEmployeesByNameSearch_shouldReturnMatchingEmployees() {
        String searchString = "John";
        List<Employee> allEmployees = Arrays.asList(employee1, employee2, employee3);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(allEmployees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        List<Employee> result = employeeService.getEmployeesByNameSearch(searchString);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getEmployeeName()).contains(searchString);
    }

    @Test
    void getEmployeeById_shouldReturnEmployee() {
        String employeeId = "1";
        ApiResponse<Employee> apiResponse = new ApiResponse<>(employee1, "Success");
        ResponseEntity<ApiResponse<Employee>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee/" + employeeId),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        Employee result = employeeService.getEmployeeById(employeeId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(employeeId);
        assertThat(result.getEmployeeName()).isEqualTo("John Doe");
    }

    @Test
    void getHighestSalaryOfEmployees_shouldReturnHighestSalary() {
        List<Employee> employees = Arrays.asList(employee1, employee2, employee3);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(employees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        Integer result = employeeService.getHighestSalaryOfEmployees();

        assertThat(result).isEqualTo(150000);
    }

    @Test
    void getTopTenHighestEarningEmployeeNames_shouldReturnTopTenNames() {
        List<Employee> employees = Arrays.asList(employee2, employee1, employee3);
        ApiResponse<List<Employee>> apiResponse = new ApiResponse<>(employees, "Success");
        ResponseEntity<ApiResponse<List<Employee>>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        List<String> result = employeeService.getTopTenHighestEarningEmployeeNames();

        assertThat(result).hasSize(3);
        assertThat(result.get(0)).isEqualTo("Jane Smith");
        assertThat(result.get(1)).isEqualTo("John Doe");
        assertThat(result.get(2)).isEqualTo("Bob Johnson");
    }

    @Test
    void createEmployee_shouldReturnCreatedEmployee() {
        EmployeeInput input = EmployeeInput.builder()
                .name("New Employee")
                .salary(120000)
                .age(32)
                .title("Architect")
                .build();

        Employee createdEmployee = Employee.builder()
                .id("4")
                .employeeName("New Employee")
                .employeeSalary(120000)
                .employeeAge(32)
                .employeeTitle("Architect")
                .employeeEmail("new@company.com")
                .build();

        ApiResponse<Employee> apiResponse = new ApiResponse<>(createdEmployee, "Success");
        ResponseEntity<ApiResponse<Employee>> responseEntity = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.POST), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        Employee result = employeeService.createEmployee(input);

        assertThat(result).isNotNull();
        assertThat(result.getEmployeeName()).isEqualTo("New Employee");
        assertThat(result.getEmployeeSalary()).isEqualTo(120000);
    }

    @Test
    void deleteEmployeeById_shouldReturnEmployeeName() {
        String employeeId = "1";
        ApiResponse<Employee> getApiResponse = new ApiResponse<>(employee1, "Success");
        ResponseEntity<ApiResponse<Employee>> getResponseEntity = new ResponseEntity<>(getApiResponse, HttpStatus.OK);

        ApiResponse<Boolean> deleteApiResponse = new ApiResponse<>(true, "Success");
        ResponseEntity<ApiResponse<Boolean>> deleteResponseEntity =
                new ResponseEntity<>(deleteApiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                        eq("/api/v1/employee/" + employeeId),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(getResponseEntity);

        when(restTemplate.exchange(
                        eq("/api/v1/employee"), eq(HttpMethod.DELETE), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(deleteResponseEntity);

        String result = employeeService.deleteEmployeeById(employeeId);

        assertThat(result).isEqualTo("John Doe");
    }
}
