package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.PayrollDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MySQL implementation of {@link PayrollDAO}.
 *
 * <p>Owns all payroll persistence SQL directly. The query bodies were
 * moved verbatim out of {@code MySQLDatabaseConnection} (which is now a
 * pure connection provider); {@link #savePayrollData} was moved earlier
 * out of {@code PayrollServiceImpl}.
 */
public class PayrollDAOImpl implements PayrollDAO {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PayrollDAOImpl.class);

    private final IDatabaseConnection databaseConnection;

    public PayrollDAOImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public PayrollDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public List<Map<String, Object>> getEmployeeDataForPayroll(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> employeeData = new ArrayList<>();
        String query = """
            SELECT
                e.emp_id,
                CONCAT(e.first_name, ' ', e.last_name) as employee_name,
                jp.position_name as position,
                d.department_name as department,
                cp.basic_salary,
                (cp.rice_subsidy + cp.phone_allowance + cp.clothing_allowance) as total_allowances,
                cp.rice_subsidy,
                cp.phone_allowance,
                cp.clothing_allowance
            FROM employee e
            JOIN compensation_package cp ON e.emp_id = cp.emp_id
            JOIN job_position jp ON e.position_id = jp.position_id
            JOIN department d ON e.department_id = d.department_id
            JOIN employment_status es ON e.status_id = es.status_id
            WHERE es.status_id = 1
            ORDER BY e.emp_id
            """;
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> emp = new HashMap<>();
                emp.put("emp_id", rs.getString("emp_id"));
                emp.put("employee_name", rs.getString("employee_name"));
                emp.put("department", rs.getString("department"));
                emp.put("position", rs.getString("position"));
                emp.put("basic_salary", rs.getDouble("basic_salary"));
                emp.put("total_allowances", rs.getDouble("total_allowances"));
                emp.put("rice_subsidy", rs.getDouble("rice_subsidy"));
                emp.put("phone_allowance", rs.getDouble("phone_allowance"));
                emp.put("clothing_allowance", rs.getDouble("clothing_allowance"));
                employeeData.add(emp);
            }
        } catch (Exception ignored) { log.error("[PayrollDAOImpl] " + ignored.getMessage()); }
        return employeeData;
    }

    @Override
    public List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> transactions = new ArrayList<>();
        String query = "SELECT * FROM payroll_transaction WHERE transaction_date BETWEEN ? AND ?";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDate(1, java.sql.Date.valueOf(startDate));
            stmt.setDate(2, java.sql.Date.valueOf(endDate));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> transaction = new HashMap<>();
                transaction.put("transactionId", rs.getString("transaction_id"));
                transaction.put("empId", rs.getString("emp_id"));
                java.sql.Date _td = rs.getDate("transaction_date");
                transaction.put("transactionDate", _td != null ? _td.toLocalDate() : null);
                transaction.put("amount", rs.getDouble("amount"));
                transaction.put("type", rs.getString("type"));
                transactions.add(transaction);
            }
        } catch (Exception ignored) { log.error("[PayrollDAOImpl] " + ignored.getMessage()); }
        return transactions;
    }

    @Override
    public boolean savePayrollData(List<Map<String, Object>> payrollData, LocalDate startDate, LocalDate endDate) throws Exception {
        try (Connection conn = databaseConnection.getNewConnection()) {
            conn.setAutoCommit(false);
            try {
                String deleteQuery = "DELETE FROM payroll_transaction WHERE pay_period_start = ? AND pay_period_end = ?";
                try (PreparedStatement stmt = conn.prepareStatement(deleteQuery)) {
                    stmt.setDate(1, java.sql.Date.valueOf(startDate));
                    stmt.setDate(2, java.sql.Date.valueOf(endDate));
                    stmt.executeUpdate();
                }

                String insertQuery = "INSERT INTO payroll_transaction " +
                    "(payslip_no, emp_id, pay_period_start, pay_period_end, cut_off_date, pay_date, " +
                    "basic_pay, days_worked, overtime_hours, gross_income) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

                try (PreparedStatement stmt = conn.prepareStatement(insertQuery)) {
                    for (Map<String, Object> data : payrollData) {
                        stmt.setString(1, data.get("payslipNo").toString());
                        stmt.setInt(2, Integer.parseInt(data.get("employeeId").toString()));
                        stmt.setDate(3, java.sql.Date.valueOf(startDate));
                        stmt.setDate(4, java.sql.Date.valueOf(endDate));
                        stmt.setDate(5, java.sql.Date.valueOf(endDate));
                        stmt.setDate(6, java.sql.Date.valueOf(endDate));
                        stmt.setDouble(7, ((Number) data.get("basicPay")).doubleValue());
                        stmt.setInt(8, ((Number) data.get("daysWorked")).intValue());
                        stmt.setDouble(9, ((Number) data.get("overtimeHours")).doubleValue());
                        stmt.setDouble(10, ((Number) data.get("grossIncome")).doubleValue());
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }
}
