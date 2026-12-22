package com.motorph.payroll.dao;

import com.motorph.payroll.model.employee.Employee;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data access interface for employee records.
 *
 * <p>The methods below {@link #countByDepartment} were added to close a gap
 * found while preparing the codebase for Milestone 2: {@code EmployeeServiceImpl}
 * ran several raw, ad-hoc queries (profile lookup, search, supervisor lookup,
 * department/position lists, contact-info updates) directly against
 * {@code IDatabaseConnection} instead of through this DAO, because those
 * queries return loosely-typed {@code Map} rows rather than {@code Employee}
 * domain objects and didn't fit the original CRUD-oriented shape of this
 * interface. They are added here, verbatim from where they previously lived,
 * so that {@code EmployeeServiceImpl} no longer needs a direct dependency on
 * {@code IDatabaseConnection}.
 */
public interface EmployeeDAO {

    Optional<Employee> findById(String employeeId) throws Exception;

    List<Employee> findAll() throws Exception;

    List<Employee> findByDepartment(String department) throws Exception;

    List<Employee> findByPosition(String position) throws Exception;

    boolean save(Employee employee) throws Exception;

    boolean update(Employee employee) throws Exception;

    boolean deleteById(String employeeId) throws Exception;

    boolean existsById(String employeeId) throws Exception;

    int countByDepartment(String department) throws Exception;

    /** Returns a flat profile view of one employee, as used by the employee dashboard. */
    Map<String, Object> getProfileData(String employeeId) throws Exception;

    /** Commits any pending profile changes for the given employee. */
    boolean commitProfileUpdate(String employeeId) throws Exception;

    /** Searches employees by name/ID, optionally filtered by department and/or position. */
    List<Map<String, Object>> search(String searchTerm, String department, String position) throws Exception;

    /** Returns the supervisor record for the given employee, or null if none is set. */
    Map<String, Object> findSupervisor(String employeeId) throws Exception;

    /** Returns all distinct department names. */
    List<String> findAllDepartmentNames() throws Exception;

    /** Returns all distinct position names. */
    List<String> findAllPositionNames() throws Exception;

    /** Updates an employee's phone number and email address. */
    boolean updateContactInfo(String employeeId, String phone, String email) throws Exception;

    /** Returns all employees for the HR management table. */
    List<String[]> getAllForManagement() throws Exception;

    /** Deletes a batch of employees. Returns null on success, or an error message on failure. */
    String deleteMultiple(List<String> empIds) throws Exception;

    /** Inserts a new employee with all related records. Returns the new emp_id, or -1 on failure. */
    int saveNew(Map<String, Object> data) throws Exception;

    /** Updates an existing employee and all related records. Throws RuntimeException on failure. */
    void updateFull(String empId, Map<String, Object> data) throws Exception;

    /** Returns all field values for an employee, keyed by field name, for populating edit forms. */
    Map<String, String> getFormDetails(String empId) throws Exception;

    /** Returns the next available employee ID (max existing + 1). */
    int generateNextId() throws Exception;

    /** Returns all supervisor-eligible employees as [empId, fullName, departmentName] rows. */
    List<String[]> getSupervisors() throws Exception;

    /** Returns supervisor-eligible employees for a specific department as [empId, fullName] rows. */
    List<String[]> getSupervisorsByDept(String dept) throws Exception;

    /**
     * Returns the full profile view of one employee (personal info, address,
     * government IDs, compensation) as a display-ready map. Salary keys hold
     * raw decimal strings; callers format for display.
     */
    Map<String, String> getFullProfileMap(String employeeId) throws Exception;
}
