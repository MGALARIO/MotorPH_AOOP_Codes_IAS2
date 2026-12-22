package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.DashboardDAO;
import com.motorph.payroll.dao.EmployeeDAO;
import com.motorph.payroll.model.employee.Department;
import com.motorph.payroll.model.employee.Employee;
import com.motorph.payroll.model.employee.EmployeeLevel;
import com.motorph.payroll.model.employee.RankAndFile;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EmployeeDAOImpl implements EmployeeDAO {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmployeeDAOImpl.class);

    
    private final IDatabaseConnection dbConnection;
    
    public EmployeeDAOImpl() {
        this.dbConnection = MySQLDatabaseConnection.getInstance();
    }
    
    public EmployeeDAOImpl(IDatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }
    
    @Override
    public Optional<Employee> findById(String employeeId) throws Exception {
        String sql = "SELECT * FROM employee WHERE emp_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapResultSetToEmployee(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding employee by ID: " + e.getMessage(), e);
        }

        return Optional.empty();
    }
    
    @Override
    public List<Employee> findAll() throws Exception {
        List<Employee> employees = new ArrayList<>();
        String sql = "SELECT * FROM employee ORDER BY last_name, first_name";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                employees.add(mapResultSetToEmployee(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding all employees: " + e.getMessage(), e);
        }

        return employees;
    }
    
    @Override
    public List<Employee> findByDepartment(String department) throws Exception {
        List<Employee> employees = new ArrayList<>();
        String sql = "SELECT * FROM employee WHERE department = ? ORDER BY last_name, first_name";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, department);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                employees.add(mapResultSetToEmployee(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding employees by department: " + e.getMessage(), e);
        }

        return employees;
    }
    
    @Override
    public List<Employee> findByPosition(String position) throws Exception {
        List<Employee> employees = new ArrayList<>();
        String sql = "SELECT * FROM employee WHERE position = ? ORDER BY last_name, first_name";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, position);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                employees.add(mapResultSetToEmployee(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding employees by position: " + e.getMessage(), e);
        }
        
        return employees;
    }
    
    @Override
    public boolean save(Employee employee) throws Exception {
        String sql = "INSERT INTO employee " +
                    "(first_name, last_name, birthday, gender, phone_number, " +
                    " hire_date, position, department, basic_salary, status) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, employee.getFirstName());
            stmt.setString(2, employee.getLastName());
            if (employee.getBirthday() != null)
                stmt.setDate(3, java.sql.Date.valueOf(employee.getBirthday()));
            else
                stmt.setNull(3, java.sql.Types.DATE);
            stmt.setString(4, employee.getGender());
            stmt.setString(5, employee.getPhoneNumber());
            stmt.setDate  (6, java.sql.Date.valueOf(employee.getHireDate()));
            stmt.setString(7, employee.getPosition());
            stmt.setString(8, employee.getDepartment());
            stmt.setDouble(9, employee.getBaseSalary());
            stmt.setString(10, employee.getStatus());

            int rowsAffected = stmt.executeUpdate();

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    employee.updateEmployeeId(String.valueOf(generatedKeys.getInt(1)));
                }
            }

            saveGovernmentIds(conn, employee);

            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error saving employee: " + e.getMessage(), e);
        }
    }
    
    @Override
    public boolean update(Employee employee) throws Exception {
        String sql = "UPDATE employee " +
                    "SET first_name = ?, last_name = ?, birthday = ?, gender = ?, phone_number = ?, " +
                    "    hire_date = ?, position = ?, department = ?, basic_salary = ?, status = ? " +
                    "WHERE emp_id = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, employee.getFirstName());
            stmt.setString(2, employee.getLastName());
            if (employee.getBirthday() != null)
                stmt.setDate(3, java.sql.Date.valueOf(employee.getBirthday()));
            else
                stmt.setNull(3, java.sql.Types.DATE);
            stmt.setString(4, employee.getGender());
            stmt.setString(5, employee.getPhoneNumber());
            stmt.setDate  (6, java.sql.Date.valueOf(employee.getHireDate()));
            stmt.setString(7, employee.getPosition());
            stmt.setString(8, employee.getDepartment());
            stmt.setDouble(9, employee.getBaseSalary());
            stmt.setString(10, employee.getStatus());
            stmt.setString(11, employee.getEmployeeId());

            int rowsAffected = stmt.executeUpdate();

            saveGovernmentIds(conn, employee);

            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error updating employee: " + e.getMessage(), e);
        }
    }
    
    @Override
    public boolean deleteById(String employeeId) throws Exception {
        String sql = "DELETE FROM employee WHERE emp_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, employeeId);
            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
            
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting employee: " + e.getMessage(), e);
        }
    }
    
    @Override
    public boolean existsById(String employeeId) throws Exception {
        String sql = "SELECT COUNT(*) FROM employee WHERE emp_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error checking employee existence: " + e.getMessage(), e);
        }
        
        return false;
    }
    
    @Override
    public int countByDepartment(String department) throws Exception {
        String sql = "SELECT COUNT(*) FROM employee WHERE department = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, department);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error counting employees by department: " + e.getMessage(), e);
        }
        
        return 0;
    }
    
    @Override
    public java.util.Map<String, Object> getProfileData(String employeeId) throws Exception {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        String query = "SELECT e.*, jp.position_name, d.department_name FROM employee e " +
                       "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                       "LEFT JOIN department d ON e.department_id = d.department_id WHERE e.emp_id = ?";
        try (Connection conn = dbConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                data.put("empId", rs.getString("emp_id"));
                data.put("employeeName", rs.getString("first_name") + " " + rs.getString("last_name"));
                data.put("employeePosition", rs.getString("position_name"));
                data.put("department", rs.getString("department_name"));
                data.put("monthlyRate", rs.getDouble("monthly_rate"));
                data.put("found", true);
            } else {
                data.put("found", false);
            }
        } catch (Exception ignored) {
            data.put("found", false);
        }
        return data;
    }

    @Override
    public boolean commitProfileUpdate(String employeeId) throws Exception {
        try (Connection conn = dbConnection.getNewConnection()) {
            conn.setAutoCommit(false);
            conn.commit();
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("Error committing employee profile update: " + e.getMessage(), e);
        }
    }

    @Override
    public List<java.util.Map<String, Object>> search(String searchTerm, String department, String position) throws Exception {
        List<java.util.Map<String, Object>> results = new ArrayList<>();

        try (Connection conn = dbConnection.getNewConnection()) {
            StringBuilder sql = new StringBuilder(
                "SELECT e.emp_id, e.first_name, e.last_name, jp.position_name, d.department_name, es.status_name " +
                "FROM employee e " +
                "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                "LEFT JOIN department d ON e.department_id = d.department_id " +
                "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                "WHERE 1=1"
            );

            List<String> params = new ArrayList<>();

            if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                sql.append(" AND (e.first_name LIKE ? OR e.last_name LIKE ? OR e.emp_id LIKE ?)");
                String searchPattern = "%" + searchTerm.trim() + "%";
                params.add(searchPattern);
                params.add(searchPattern);
                params.add(searchPattern);
            }

            if (department != null && !department.trim().isEmpty()) {
                sql.append(" AND d.department_name LIKE ?");
                params.add("%" + department.trim() + "%");
            }

            if (position != null && !position.trim().isEmpty()) {
                sql.append(" AND jp.position_name LIKE ?");
                params.add("%" + position.trim() + "%");
            }

            sql.append(" ORDER BY e.last_name, e.first_name");

            try (PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    stmt.setString(i + 1, params.get(i));
                }

                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    java.util.Map<String, Object> employee = new java.util.HashMap<>();
                    employee.put("emp_id", rs.getString("emp_id"));
                    employee.put("first_name", rs.getString("first_name"));
                    employee.put("last_name", rs.getString("last_name"));
                    employee.put("position_name", rs.getString("position_name"));
                    employee.put("department_name", rs.getString("department_name"));
                    employee.put("status_name", rs.getString("status_name"));
                    results.add(employee);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error searching employees: " + e.getMessage(), e);
        }

        return results;
    }

    @Override
    public java.util.Map<String, Object> findSupervisor(String employeeId) throws Exception {
        try (Connection conn = dbConnection.getNewConnection()) {
            String sql = "SELECT sup.emp_id, sup.first_name, sup.last_name, jp.position_name, d.department_name " +
                        "FROM employee e " +
                        "LEFT JOIN employee sup ON e.supervisor_id = sup.emp_id " +
                        "LEFT JOIN job_position jp ON sup.position_id = jp.position_id " +
                        "LEFT JOIN department d ON sup.department_id = d.department_id " +
                        "WHERE e.emp_id = ?";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, employeeId);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    java.util.Map<String, Object> supervisor = new java.util.HashMap<>();
                    supervisor.put("emp_id", rs.getString("emp_id"));
                    supervisor.put("first_name", rs.getString("first_name"));
                    supervisor.put("last_name", rs.getString("last_name"));
                    supervisor.put("position_name", rs.getString("position_name"));
                    supervisor.put("department_name", rs.getString("department_name"));
                    return supervisor;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error getting supervisor: " + e.getMessage(), e);
        }

        return null;
    }

    @Override
    public List<String> findAllDepartmentNames() throws Exception {
        List<String> departments = new ArrayList<>();

        try (Connection conn = dbConnection.getNewConnection()) {
            String sql = "SELECT department_name FROM department ORDER BY department_name";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    departments.add(rs.getString("department_name"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error getting departments: " + e.getMessage(), e);
        }

        return departments;
    }

    @Override
    public List<String> findAllPositionNames() throws Exception {
        List<String> positions = new ArrayList<>();

        try (Connection conn = dbConnection.getNewConnection()) {
            String sql = "SELECT position_name FROM job_position ORDER BY position_name";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    positions.add(rs.getString("position_name"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error getting positions: " + e.getMessage(), e);
        }

        return positions;
    }

    @Override
    public boolean updateContactInfo(String employeeId, String phone, String email) throws Exception {
        try (Connection conn = dbConnection.getNewConnection()) {
            String sql = "UPDATE employee SET phone_number = ?, email = ? WHERE emp_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, phone);
                stmt.setString(2, email);
                stmt.setString(3, employeeId);
                int rowsUpdated = stmt.executeUpdate();
                return rowsUpdated > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error updating contact info: " + e.getMessage(), e);
        }
    }

    private Employee mapResultSetToEmployee(ResultSet rs) throws SQLException {
        String employeeId  = rs.getString("emp_id");
        String firstName   = rs.getString("first_name");
        String lastName    = rs.getString("last_name");
        String position    = rs.getString("position");
        String deptStr     = rs.getString("department");
        LocalDate hireDate = rs.getDate("hire_date").toLocalDate();
        double baseSalary  = rs.getDouble("basic_salary");
        String statusStr   = rs.getString("status");

        Department dept;
        try {
            dept = Department.valueOf(
                deptStr.trim().toUpperCase().replace(" ", "_").replace("-", "_"));
        } catch (Exception e) {
            dept = Department.OPERATIONS;
        }

        RankAndFile emp =
            new RankAndFile(
                employeeId, firstName, lastName, position,
                dept, EmployeeLevel.REGULAR,
                hireDate, baseSalary
            );

        if (statusStr != null && !statusStr.trim().isEmpty()) {
            try {
                emp.updateStatus(normalizeStatus(statusStr.trim()));
            } catch (Exception ignored) { log.error("[EmployeeDAOImpl] " + ignored.getMessage()); }
        }

        try { emp.updateGender(rs.getString("gender")); }           catch (Exception ignored) { log.error("[EmployeeDAOImpl] " + ignored.getMessage()); }
        try { emp.updatePhoneNumber(rs.getString("phone_number")); } catch (Exception ignored) { log.error("[EmployeeDAOImpl] " + ignored.getMessage()); }
        try {
            java.sql.Date bd = rs.getDate("birthday");
            if (bd != null) emp.updateBirthday(bd.toLocalDate());
        } catch (Exception ignored) { log.error("[EmployeeDAOImpl] " + ignored.getMessage()); }

        loadGovernmentIds(emp);

        return emp;
    }

    private void saveGovernmentIds(Connection conn, Employee emp) {
        if (emp.getSssNumber() == null && emp.getPhilhealthNumber() == null
                && emp.getPagibigNumber() == null && emp.getTinNumber() == null) return;
        try {
            String sql = "INSERT INTO government_id (emp_id, sss_number, philhealth_number, pagibig_number, tin_number) "
                       + "VALUES (?, ?, ?, ?, ?) "
                       + "ON DUPLICATE KEY UPDATE "
                       + "  sss_number        = VALUES(sss_number), "
                       + "  philhealth_number = VALUES(philhealth_number), "
                       + "  pagibig_number    = VALUES(pagibig_number), "
                       + "  tin_number        = VALUES(tin_number)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, emp.getEmployeeId());
                ps.setString(2, emp.getSssNumber());
                ps.setString(3, emp.getPhilhealthNumber());
                ps.setString(4, emp.getPagibigNumber());
                ps.setString(5, emp.getTinNumber());
                ps.executeUpdate();
            }
        } catch (SQLException ignored) { log.error("[EmployeeDAOImpl] " + ignored.getMessage()); }
    }

    private void loadGovernmentIds(Employee emp) {
        String sql = "SELECT sss_number, philhealth_number, pagibig_number, tin_number "
                   + "FROM government_id WHERE emp_id = ?";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emp.getEmployeeId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    emp.updateSssNumber(rs.getString("sss_number"));
                    emp.updatePhilhealthNumber(rs.getString("philhealth_number"));
                    emp.updatePagibigNumber(rs.getString("pagibig_number"));
                    emp.updateTinNumber(rs.getString("tin_number"));
                }
            }
        } catch (Exception ignored) { log.error("[EmployeeDAOImpl] " + ignored.getMessage()); }
    }

    @Override
    public List<String[]> getAllForManagement() throws Exception {
        return DashboardDAO.getAllEmployeesForManagement();
    }

    @Override
    public String deleteMultiple(List<String> empIds) throws Exception {
        return DashboardDAO.deleteEmployees(empIds);
    }

    @Override
    public int saveNew(java.util.Map<String, Object> data) throws Exception {
        return DashboardDAO.saveNewEmployee(data);
    }

    @Override
    public void updateFull(String empId, java.util.Map<String, Object> data) throws Exception {
        DashboardDAO.updateEmployee(empId, data);
    }

    @Override
    public java.util.Map<String, String> getFormDetails(String empId) throws Exception {
        return DashboardDAO.getEmployeeFormDetails(empId);
    }

    @Override
    public int generateNextId() throws Exception {
        return DashboardDAO.generateNextEmployeeId();
    }

    @Override
    public List<String[]> getSupervisors() throws Exception {
        return DashboardDAO.getSupervisors();
    }

    @Override
    public List<String[]> getSupervisorsByDept(String dept) throws Exception {
        return DashboardDAO.getSupervisorsByDept(dept);
    }

    private String normalizeStatus(String raw) {
        switch (raw.toLowerCase()) {
            case "active":                return "Active";
            case "inactive":              return "Inactive";
            case "terminated":            return "Terminated";
            case "on leave": case "leave":return "On Leave";
            case "probationary": case "probation": return "Active";
            default:                      return "Active";
        }
    }

    @Override
    public java.util.Map<String, String> getFullProfileMap(String employeeId) throws Exception {
        java.util.Map<String, String> data = new java.util.HashMap<>();
        String sql = "SELECT e.emp_id, e.first_name, e.last_name, e.birthday, e.gender, e.phone_number, " +
                     "e.hire_date, e.termination_date, e.supervisor_id, e.marital_status, " +
                     "jp.position_name, d.department_name, es.status_name, " +
                     "cp.basic_salary, cp.rice_subsidy, cp.phone_allowance, cp.clothing_allowance, " +
                     "gov.sss_number, gov.philhealth_number, gov.pagibig_number, gov.tin_number, " +
                     "sup.first_name as supervisor_first_name, sup.last_name as supervisor_last_name, " +
                     "addr.street_number, addr.street_name, addr.barangay_name, addr.city, addr.province, addr.post_code " +
                     "FROM employee e " +
                     "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                     "LEFT JOIN department d ON e.department_id = d.department_id " +
                     "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                     "LEFT JOIN compensation_package cp ON e.emp_id = cp.emp_id " +
                     "LEFT JOIN government_id gov ON e.emp_id = gov.emp_id " +
                     "LEFT JOIN employee sup ON e.supervisor_id = sup.emp_id " +
                     "LEFT JOIN employee_address ea ON e.emp_id = ea.emp_id " +
                     "LEFT JOIN address addr ON ea.add_id = addr.add_id " +
                     "WHERE e.emp_id = ?";
        try (Connection conn = dbConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, employeeId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    data.put("gender", getStringOrDefault(rs, "gender", "N/A"));
                    data.put("marital_status", getStringOrDefault(rs, "marital_status", "N/A"));
                    data.put("birth_date", getStringOrDefault(rs, "birthday", "N/A"));
                    data.put("phone_number", getStringOrDefault(rs, "phone_number", "N/A"));
                    data.put("hire_date", getStringOrDefault(rs, "hire_date", "N/A"));
                    data.put("status", getStringOrDefault(rs, "status_name", "N/A"));
                    data.put("position", getStringOrDefault(rs, "position_name", "N/A"));
                    data.put("department", getStringOrDefault(rs, "department_name", "N/A"));

                    String supervisorFirst = getStringOrDefault(rs, "supervisor_first_name", "");
                    String supervisorLast = getStringOrDefault(rs, "supervisor_last_name", "");
                    data.put("supervisor", (!supervisorFirst.isEmpty() && !supervisorLast.isEmpty())
                        ? supervisorFirst + " " + supervisorLast : "N/A");

                    StringBuilder addr = new StringBuilder();
                    appendAddrPart(addr, rs.getString("street_number"), " ");
                    appendAddrPart(addr, rs.getString("street_name"), " ");
                    appendAddrPart(addr, rs.getString("barangay_name"), ", ");
                    appendAddrPart(addr, rs.getString("city"), ", ");
                    appendAddrPart(addr, rs.getString("province"), ", ");
                    appendAddrPart(addr, rs.getString("post_code"), " ");
                    data.put("address", addr.length() > 0 ? addr.toString() : "N/A");

                    data.put("tin_number", getStringOrDefault(rs, "tin_number", "N/A"));
                    data.put("sss_number", getStringOrDefault(rs, "sss_number", "N/A"));
                    data.put("philhealth_number", getStringOrDefault(rs, "philhealth_number", "N/A"));
                    data.put("pagibig_number", getStringOrDefault(rs, "pagibig_number", "N/A"));

                    // Raw decimal strings; caller formats for display
                    data.put("basic_salary", String.valueOf(getDoubleOrZero(rs, "basic_salary")));
                    data.put("rice_subsidy", String.valueOf(getDoubleOrZero(rs, "rice_subsidy")));
                    data.put("phone_allowance", String.valueOf(getDoubleOrZero(rs, "phone_allowance")));
                    data.put("clothing_allowance", String.valueOf(getDoubleOrZero(rs, "clothing_allowance")));
                }
            }
        }
        return data;
    }

    private static void appendAddrPart(StringBuilder addr, String part, String separator) {
        if (part != null && !part.trim().isEmpty()) {
            if (addr.length() > 0) addr.append(separator);
            addr.append(part.trim());
        }
    }

    private static String getStringOrDefault(ResultSet rs, String column, String defaultVal) {
        try {
            String val = rs.getString(column);
            return (val != null && !val.isEmpty()) ? val : defaultVal;
        } catch (Exception e) {
            return defaultVal;
        }
    }

    private static double getDoubleOrZero(ResultSet rs, String column) throws SQLException {
        double v = rs.getDouble(column);
        return rs.wasNull() ? 0 : v;
    }
}
