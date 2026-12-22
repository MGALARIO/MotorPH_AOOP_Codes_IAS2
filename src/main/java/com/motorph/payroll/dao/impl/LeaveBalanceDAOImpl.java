package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.LeaveBalanceDAO;
import com.motorph.payroll.database.MySQLDatabaseConnection;
import com.motorph.payroll.model.leave.LeaveBalance;
import com.motorph.payroll.model.leave.LeaveType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

public class LeaveBalanceDAOImpl implements LeaveBalanceDAO {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(LeaveBalanceDAOImpl.class);


    private final MySQLDatabaseConnection db;

    public LeaveBalanceDAOImpl(MySQLDatabaseConnection db) {
        this.db = db;
    }

    public LeaveBalanceDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public Optional<LeaveBalance> findBalance(String employeeId, LeaveType leaveType, int year) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT elb.total_allocated, elb.days_used " +
                        "FROM employee_leave_balances elb " +
                        "JOIN leave_types lt ON elb.leave_type_id = lt.leave_type_id " +
                        "WHERE elb.emp_id = ? AND lt.leave_code = ? AND elb.year_allocated = ?";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Integer.parseInt(employeeId));
                ps.setString(2, leaveType.getCode());
                ps.setInt(3, year);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        LeaveBalance balance = new LeaveBalance(employeeId, leaveType, year, rs.getDouble("total_allocated"));
                        balance.setUsedDays(rs.getDouble("days_used"));
                        return Optional.of(balance);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error getting leave balance: " + e.getMessage());
        }

        return Optional.of(new LeaveBalance(employeeId, leaveType, year, leaveType.getDefaultDays()));
    }

    @Override
    public void save(LeaveBalance balance) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "INSERT INTO employee_leave_balances " +
                        "  (emp_id, leave_type_id, total_allocated, days_used, year_allocated, " +
                        "   is_eligible, eligibility_date, created_at, updated_at) " +
                        "SELECT ?, lt.leave_type_id, ?, ?, ?, 1, CURDATE(), NOW(), NOW() " +
                        "FROM leave_types lt WHERE lt.leave_code = ? " +
                        "ON DUPLICATE KEY UPDATE " +
                        "  days_used = VALUES(days_used), updated_at = CURRENT_TIMESTAMP";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Integer.parseInt(balance.getEmployeeId()));
                ps.setDouble(2, balance.getTotalDays());
                ps.setDouble(3, balance.getUsedDays());
                ps.setInt(4, balance.getYear());
                ps.setString(5, balance.getLeaveType().getCode());

                ps.executeUpdate();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to save leave balance", e);
        }
    }
}
