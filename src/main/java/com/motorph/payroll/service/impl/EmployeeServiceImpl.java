package com.motorph.payroll.service.impl;

import com.motorph.payroll.service.EmployeeService;
import com.motorph.payroll.dao.EmployeeDAO;
import com.motorph.payroll.dao.impl.EmployeeDAOImpl;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Implementation of EmployeeService
 * Handles employee-related business logic; delegates persistence to
 * {@link EmployeeDAO} rather than calling {@code IDatabaseConnection}
 * directly. The one exception is {@link #getAttendanceSummary}, which
 * still calls {@code IDatabaseConnection}'s attendance methods directly
 * &mdash; those are genuinely attendance data, not employee data, and
 * there is no {@code AttendanceDAO} yet to route through. That gap is
 * tracked separately rather than folded into {@code EmployeeDAO}.
 */
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeDAO employeeDAO;
    private final IDatabaseConnection databaseConnection;

    public EmployeeServiceImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
        this.employeeDAO = (databaseConnection instanceof MySQLDatabaseConnection)
            ? new EmployeeDAOImpl((MySQLDatabaseConnection) databaseConnection)
            : new EmployeeDAOImpl();
    }

    public EmployeeServiceImpl() {
        this(new MySQLDatabaseConnection());
    }

    @Override
    public Map<String, Object> getEmployeeProfile(String employeeId) {
        try {
            return employeeDAO.getProfileData(employeeId);
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return null;
        }
    }

    @Override
    public boolean updateEmployeeProfile(String employeeId, Map<String, Object> profileData) {
        try {
            return employeeDAO.commitProfileUpdate(employeeId);
        } catch (Exception e) {
            System.err.println("Error updating employee profile: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Map<String, Object>> searchEmployees(String searchTerm, String department, String position) {
        try {
            return employeeDAO.search(searchTerm, department, position);
        } catch (Exception e) {
            System.err.println("Error searching employees: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public Map<String, Object> getEmployeeSupervisor(String employeeId) {
        try {
            return employeeDAO.findSupervisor(employeeId);
        } catch (Exception e) {
            System.err.println("Error getting supervisor: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return null;
        }
    }

    @Override
    public List<String> getDepartments() {
        try {
            return employeeDAO.findAllDepartmentNames();
        } catch (Exception e) {
            System.err.println("Error getting departments: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public List<String> getPositions() {
        try {
            return employeeDAO.findAllPositionNames();
        } catch (Exception e) {
            System.err.println("Error getting positions: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public boolean updateContactInfo(String employeeId, String phone, String email) {
        try {
            return employeeDAO.updateContactInfo(employeeId, phone, email);
        } catch (Exception e) {
            System.err.println("Error updating contact info: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    @Override
    public Map<String, Object> getAttendanceSummary(String employeeId, LocalDate startDate, LocalDate endDate) {
        // NOTE: intentionally still calls IDatabaseConnection directly.
        // This is attendance data, not employee data, and there is no
        // AttendanceDAO yet (see Milestone 1 Design Log open question).
        Map<String, Object> summary = new java.util.HashMap<>();

        try {
            int daysWorked = databaseConnection.getActualDaysWorked(employeeId, startDate, endDate);
            double overtimeHours = databaseConnection.getActualOvertimeHours(employeeId, startDate, endDate);
            int lateMinutes = databaseConnection.getActualLateMinutes(employeeId, startDate, endDate);

            summary.put("daysWorked", daysWorked);
            summary.put("overtimeHours", overtimeHours);
            summary.put("lateMinutes", lateMinutes);
            summary.put("periodStart", startDate);
            summary.put("periodEnd", endDate);

        } catch (Exception e) {
            System.err.println("Error getting attendance summary: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }

        return summary;
    }

    @Override
    public boolean employeeExists(String employeeId) {
        try {
            return employeeDAO.existsById(employeeId);
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<String[]> getAllEmployeesForManagement() {
        try {
            return employeeDAO.getAllForManagement();
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public String deleteEmployees(List<String> empIds) {
        try {
            return employeeDAO.deleteMultiple(empIds);
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return "Error: " + e.getMessage();
        }
    }

    @Override
    public int saveNewEmployee(Map<String, Object> data) {
        try {
            return employeeDAO.saveNew(data);
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return -1;
        }
    }

    @Override
    public void updateEmployee(String empId, Map<String, Object> data) {
        try {
            employeeDAO.updateFull(empId, data);
        } catch (Exception e) {
            throw new RuntimeException("Could not save employee: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, String> getEmployeeFormDetails(String empId) {
        try {
            return employeeDAO.getFormDetails(empId);
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return new java.util.LinkedHashMap<>();
        }
    }

    @Override
    public int generateNextEmployeeId() {
        try {
            return employeeDAO.generateNextId();
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return 10001;
        }
    }

    @Override
    public List<String[]> getSupervisors() {
        try {
            return employeeDAO.getSupervisors();
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public List<String[]> getSupervisorsByDept(String dept) {
        try {
            return employeeDAO.getSupervisorsByDept(dept);
        } catch (Exception e) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }
}
