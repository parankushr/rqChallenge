package com.reliaquest.api.controller;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import com.reliaquest.api.service.EmployeeService;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmployeeService employeeService;

    private Employee employee1;
    private Employee employee2;

    @BeforeEach
    void setUp() {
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
    void getAllEmployees_shouldReturnListOfEmployees() throws Exception {
        List<Employee> employees = Arrays.asList(employee1, employee2);
        when(employeeService.getAllEmployees()).thenReturn(employees);

        mockMvc.perform(get("/api/v1/employee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is("1")))
                .andExpect(jsonPath("$[0].employee_name", is("John Doe")))
                .andExpect(jsonPath("$[1].id", is("2")))
                .andExpect(jsonPath("$[1].employee_name", is("Jane Smith")));
    }

    @Test
    void getEmployeesByNameSearch_shouldReturnMatchingEmployees() throws Exception {
        String searchString = "John";
        List<Employee> matchingEmployees = Arrays.asList(employee1);
        when(employeeService.getEmployeesByNameSearch(eq(searchString))).thenReturn(matchingEmployees);

        mockMvc.perform(get("/api/v1/employee/search/{searchString}", searchString))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].employee_name", is("John Doe")));
    }

    @Test
    void getEmployeeById_shouldReturnEmployee() throws Exception {
        String employeeId = "1";
        when(employeeService.getEmployeeById(eq(employeeId))).thenReturn(employee1);

        mockMvc.perform(get("/api/v1/employee/{id}", employeeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is("1")))
                .andExpect(jsonPath("$.employee_name", is("John Doe")))
                .andExpect(jsonPath("$.employee_salary", is(100000)));
    }

    @Test
    void getEmployeeById_shouldReturn404WhenNotFound() throws Exception {
        String employeeId = "999";
        when(employeeService.getEmployeeById(eq(employeeId))).thenReturn(null);

        mockMvc.perform(get("/api/v1/employee/{id}", employeeId)).andExpect(status().isNotFound());
    }

    @Test
    void getHighestSalaryOfEmployees_shouldReturnHighestSalary() throws Exception {
        when(employeeService.getHighestSalaryOfEmployees()).thenReturn(150000);

        mockMvc.perform(get("/api/v1/employee/highestSalary"))
                .andExpect(status().isOk())
                .andExpect(content().string("150000"));
    }

    @Test
    void getTopTenHighestEarningEmployeeNames_shouldReturnTopTenNames() throws Exception {
        List<String> topNames = Arrays.asList("Jane Smith", "John Doe");
        when(employeeService.getTopTenHighestEarningEmployeeNames()).thenReturn(topNames);

        mockMvc.perform(get("/api/v1/employee/topTenHighestEarningEmployeeNames"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0]", is("Jane Smith")))
                .andExpect(jsonPath("$[1]", is("John Doe")));
    }

    @Test
    void createEmployee_shouldReturnCreatedEmployee() throws Exception {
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

        when(employeeService.createEmployee(any(EmployeeInput.class))).thenReturn(createdEmployee);

        mockMvc.perform(post("/api/v1/employee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is("3")))
                .andExpect(jsonPath("$.employee_name", is("New Employee")))
                .andExpect(jsonPath("$.employee_salary", is(120000)));
    }

    @Test
    void createEmployee_shouldReturn400WhenInvalidInput() throws Exception {
        EmployeeInput invalidInput =
                EmployeeInput.builder().name("").salary(-1000).age(10).title("").build();

        mockMvc.perform(post("/api/v1/employee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidInput)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteEmployeeById_shouldReturnEmployeeName() throws Exception {
        String employeeId = "1";
        when(employeeService.deleteEmployeeById(eq(employeeId))).thenReturn("John Doe");

        mockMvc.perform(delete("/api/v1/employee/{id}", employeeId))
                .andExpect(status().isOk())
                .andExpect(content().string("John Doe"));
    }

    @Test
    void deleteEmployeeById_shouldReturn404WhenNotFound() throws Exception {
        String employeeId = "999";
        when(employeeService.deleteEmployeeById(eq(employeeId)))
                .thenThrow(new RuntimeException("Employee not found with id: " + employeeId));

        mockMvc.perform(delete("/api/v1/employee/{id}", employeeId)).andExpect(status().isNotFound());
    }
}
