package com.motorph.payroll.service;

import com.motorph.payroll.model.employee.Employee;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Service interface for employee-related business operations
 * Handles employee profile, search, and management operations
 */
public interface EmployeeService {
    
    Map<String, Object> getEmployeeProfile(String employeeId);

    boolean updateEmployeeProfile(String employeeId, Map<String, Object> profileData);

    List<Map<String, Object>> searchEmployees(String searchTerm, String department, String position);

    Map<String, Object> getEmployeeSupervisor(String employeeId);

    List<String> getDepartments();

    List<String> getPositions();

    boolean updateContactInfo(String employeeId, String phone, String email);

    Map<String, Object> getAttendanceSummary(String employeeId, LocalDate startDate, LocalDate endDate);

    boolean employeeExists(String employeeId);

    List<String[]> getAllEmployeesForManagement();

    String deleteEmployees(List<String> empIds);

    int saveNewEmployee(Map<String, Object> data);

    void updateEmployee(String empId, Map<String, Object> data);

    Map<String, String> getEmployeeFormDetails(String empId);

    int generateNextEmployeeId();

    List<String[]> getSupervisors();

    List<String[]> getSupervisorsByDept(String dept);
}
