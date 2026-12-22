package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.PayrollDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * MySQL implementation of {@link PayrollDAO}.
 *
 * <p>{@link #getEmployeeDataForPayroll} and {@link #getPayrollTransactions}
 * delegate unchanged to the existing {@code IDatabaseConnection} facade
 * methods. {@link #savePayrollData} is moved here verbatim from
 * {@code PayrollServiceImpl}, where it previously ran raw JDBC directly
 * against a connection obtained from {@code IDatabaseConnection}.
 */
public class PayrollDAOImpl implements PayrollDAO {

    private final IDatabaseConnection databaseConnection;

    public PayrollDAOImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public PayrollDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public List<Map<String, Object>> getEmployeeDataForPayroll(LocalDate startDate, LocalDate endDate) throws Exception {
        return databaseConnection.getEmployeeDataForPayroll(startDate, endDate);
    }

    @Override
    public List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate) throws Exception {
        return databaseConnection.getPayrollTransactions(startDate, endDate);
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
