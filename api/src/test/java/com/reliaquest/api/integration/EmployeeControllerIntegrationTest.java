package com.reliaquest.api.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

/**
 * Integration tests that require the mock server to be running at localhost:8112
 *
 * To run these tests:
 * 1. Start the mock server: ./gradlew server:bootRun
 * 2. Run these integration tests: ./gradlew api:test --tests "*IntegrationTest"
 *
 * Note: These tests are disabled by default. Uncomment @Test annotations to enable.
 * They may fail due to rate limiting on the mock server.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"employee.api.base-url=http://localhost:8112", "employee.api.timeout=10000"})
class EmployeeControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    // @Test
    void getAllEmployees_shouldReturnEmployeesFromMockServer() {
        ResponseEntity<List<Employee>> response =
                restTemplate.exchange("/api/v1/employee", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull().isNotEmpty();

        Employee firstEmployee = response.getBody().getFirst();
        assertThat(firstEmployee.getId()).isNotNull();
        assertThat(firstEmployee.getEmployeeName()).isNotNull();
        assertThat(firstEmployee.getEmployeeSalary()).isNotNull();
    }

    // @Test
    void getEmployeeById_shouldReturnSpecificEmployee() {
        ResponseEntity<List<Employee>> allResponse =
                restTemplate.exchange("/api/v1/employee", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

        assertThat(allResponse.getBody()).isNotEmpty();
        String validId = allResponse.getBody().getFirst().getId();

        ResponseEntity<Employee> response =
                restTemplate.exchange("/api/v1/employee/" + validId, HttpMethod.GET, null, Employee.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(validId);
    }

    // @Test
    void getEmployeesByNameSearch_shouldReturnMatchingEmployees() {
        ResponseEntity<List<Employee>> allResponse =
                restTemplate.exchange("/api/v1/employee", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

        assertThat(allResponse.getBody()).isNotEmpty();
        String searchString = allResponse.getBody().getFirst().getEmployeeName().substring(0, 3);

        ResponseEntity<List<Employee>> response = restTemplate.exchange(
                "/api/v1/employee/search/" + searchString, HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        response.getBody()
                .forEach(employee ->
                        assertThat(employee.getEmployeeName().toLowerCase()).contains(searchString.toLowerCase()));
    }

    // @Test
    void getHighestSalaryOfEmployees_shouldReturnPositiveNumber() {
        ResponseEntity<Integer> response =
                restTemplate.exchange("/api/v1/employee/highestSalary", HttpMethod.GET, null, Integer.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull().isGreaterThan(0);
    }

    // @Test
    void getTopTenHighestEarningEmployeeNames_shouldReturnUpToTenNames() {
        ResponseEntity<List<String>> response = restTemplate.exchange(
                "/api/v1/employee/topTenHighestEarningEmployeeNames",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull().hasSizeLessThanOrEqualTo(10);
        assertThat(response.getBody()).allMatch(name -> name != null && !name.isEmpty());
    }

    // @Test
    void createEmployee_shouldCreateNewEmployee() {
        EmployeeInput input = EmployeeInput.builder()
                .name("Integration Test Employee")
                .salary(95000)
                .age(28)
                .title("QA Engineer")
                .build();

        ResponseEntity<Employee> response =
                restTemplate.exchange("/api/v1/employee", HttpMethod.POST, new HttpEntity<>(input), Employee.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isNotNull();
        assertThat(response.getBody().getEmployeeName()).isEqualTo("Integration Test Employee");
        assertThat(response.getBody().getEmployeeSalary()).isEqualTo(95000);
    }

    // @Test
    void deleteEmployee_shouldDeleteExistingEmployee() {
        EmployeeInput input = EmployeeInput.builder()
                .name("To Be Deleted")
                .salary(50000)
                .age(25)
                .title("Temp")
                .build();

        ResponseEntity<Employee> createResponse =
                restTemplate.exchange("/api/v1/employee", HttpMethod.POST, new HttpEntity<>(input), Employee.class);

        assertThat(createResponse.getBody()).isNotNull();
        String employeeId = createResponse.getBody().getId();

        ResponseEntity<String> response =
                restTemplate.exchange("/api/v1/employee/" + employeeId, HttpMethod.DELETE, null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("To Be Deleted");
    }

    // @Test
    void getEmployeeById_withInvalidId_shouldReturn500() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/employee/invalid-id-that-does-not-exist", HttpMethod.GET, null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // @Test
    void createEmployee_withInvalidData_shouldReturn400() {
        EmployeeInput invalidInput = EmployeeInput.builder()
                .name("Invalid Employee")
                .salary(50000)
                .age(10)
                .title("Test")
                .build();

        ResponseEntity<Employee> response = restTemplate.exchange(
                "/api/v1/employee", HttpMethod.POST, new HttpEntity<>(invalidInput), Employee.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
