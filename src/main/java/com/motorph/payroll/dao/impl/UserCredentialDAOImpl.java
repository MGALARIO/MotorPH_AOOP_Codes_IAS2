package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.UserCredentialDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

/**
 * MySQL implementation of {@link UserCredentialDAO}.
 *
 * <p>The three queries here are moved verbatim from
 * {@code AuthenticationServiceImpl}'s private helper methods
 * ({@code getStoredCredentials}, {@code upgradePasswordHash}, and
 * {@code getEmployeeDataFromDatabase}), with the role/supervisor mapping
 * that previously lived inside {@code getEmployeeDataFromDatabase} left in
 * the service layer, since deciding a user's role from their position
 * title is business logic, not persistence.
 */
public class UserCredentialDAOImpl implements UserCredentialDAO {

    private final IDatabaseConnection databaseConnection;

    public UserCredentialDAOImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public UserCredentialDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public Map<String, String> findCredentials(String employeeId) throws Exception {
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT password, account_status FROM user_credentials WHERE emp_id=?")) {
            ps.setString(1, employeeId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, String> result = new HashMap<>();
                result.put("password", rs.getString("password"));
                result.put("status",   rs.getString("account_status"));
                return result;
            }
        }
        return null;
    }

    @Override
    public boolean updatePassword(String employeeId, String hashedPassword) throws Exception {
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE user_credentials SET password=? WHERE emp_id=?")) {
            ps.setString(1, hashedPassword);
            ps.setString(2, employeeId);
            ps.executeUpdate();
            return true;
        }
    }

    @Override
    public Map<String, Object> findEmployeeLoginData(String employeeId) throws Exception {
        String query = "SELECT e.emp_id, e.first_name, e.last_name, jp.position_name, d.department_name " +
                       "FROM employee e " +
                       "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                       "LEFT JOIN department d ON e.department_id = d.department_id " +
                       "WHERE e.emp_id = ?";

        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Map<String, Object> employeeData = new HashMap<>();
                employeeData.put("found", true);
                employeeData.put("employeeName", rs.getString("first_name") + " " + rs.getString("last_name"));
                employeeData.put("employeePosition", rs.getString("position_name"));
                employeeData.put("department", rs.getString("department_name"));
                return employeeData;
            }
        }

        Map<String, Object> notFound = new HashMap<>();
        notFound.put("found", false);
        return notFound;
    }
}
