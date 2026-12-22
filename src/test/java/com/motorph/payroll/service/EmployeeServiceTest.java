package com.motorph.payroll.service;

import com.motorph.payroll.service.impl.EmployeeServiceImpl;
import com.motorph.payroll.testutil.RequiresDatabase;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RequiresDatabase
public class EmployeeServiceTest {

    @Test
    public void testGetEmployeeProfile_ReturnsProfile() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        Map<String, Object> profile = service.getEmployeeProfile("10001");
        assertNotNull(profile);
        assertFalse(profile.isEmpty());
    }

    @Test
    public void testSearchEmployees_ReturnsList() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        List<Map<String, Object>> results = service.searchEmployees("John", null, null);
        assertNotNull(results);
    }

    @Test
    public void testSearchEmployees_WithFilters_ReturnsList() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        List<Map<String, Object>> results = service.searchEmployees("John", "IT", null);
        assertNotNull(results);
    }

    @Test
    public void testGetDepartments_ReturnsNonEmptyList() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        List<String> departments = service.getDepartments();
        assertNotNull(departments);
        assertFalse(departments.isEmpty());
    }

    @Test
    public void testGetPositions_ReturnsNonEmptyList() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        List<String> positions = service.getPositions();
        assertNotNull(positions);
        assertFalse(positions.isEmpty());
    }

    @Test
    public void testGetEmployeeSupervisor_ReturnsSupervisor() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        Map<String, Object> supervisor = service.getEmployeeSupervisor("10001");
        assertNotNull(supervisor);
    }

    @Test
    public void testGetAttendanceSummary_ReturnsSummary() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        Map<String, Object> summary = service.getAttendanceSummary("10001", startDate, endDate);
        assertNotNull(summary);
        assertFalse(summary.isEmpty());
    }

    @Test
    public void testEmployeeExists_KnownEmployee_ReturnsTrue() {
        assertTrue(new EmployeeServiceImpl().employeeExists("10001"));
    }

    @Test
    public void testEmployeeExists_UnknownEmployee_ReturnsFalse() {
        assertFalse(new EmployeeServiceImpl().employeeExists("99999"));
    }

    @Test
    public void testGetAllEmployeesForManagement_ReturnsList() {
        assertNotNull(new EmployeeServiceImpl().getAllEmployeesForManagement());
    }

    @Test
    public void testGetAllEmployeesForManagement_ListIsNotEmpty() {
        assertFalse(new EmployeeServiceImpl().getAllEmployeesForManagement().isEmpty());
    }

    @Test
    public void testGetEmployeeFormDetails_KnownEmployee_ReturnsMap() {
        Map<String, String> details = new EmployeeServiceImpl().getEmployeeFormDetails("10001");
        assertNotNull(details);
        assertFalse(details.isEmpty());
    }

    @Test
    public void testGetEmployeeFormDetails_UnknownEmployee_ReturnsEmptyMap() {
        Map<String, String> details = new EmployeeServiceImpl().getEmployeeFormDetails("99999");
        assertNotNull(details);
        assertTrue(details.isEmpty());
    }

    @Test
    public void testGenerateNextEmployeeId_ReturnsPositiveId() {
        assertTrue(new EmployeeServiceImpl().generateNextEmployeeId() > 0);
    }

    @Test
    public void testGetSupervisors_ReturnsList() {
        assertNotNull(new EmployeeServiceImpl().getSupervisors());
    }

    @Test
    public void testGetSupervisorsByDept_ReturnsList() {
        assertNotNull(new EmployeeServiceImpl().getSupervisorsByDept("IT"));
    }

}
