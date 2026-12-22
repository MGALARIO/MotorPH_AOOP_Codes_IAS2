package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.PayslipDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * MySQL implementation of {@link PayslipDAO}.
 *
 * <p>The read/write operations that {@code IDatabaseConnection} already
 * implements (and that {@code PayslipServiceImpl} previously called
 * directly) are delegated to here unchanged &mdash; this introduces the
 * DAO as the single owner of payslip persistence without rewriting
 * untested SQL behind those methods. {@link #saveDispute} is the one
 * operation that is moved here in full, since it was self-contained raw
 * JDBC code that previously lived inside {@code PayslipServiceImpl}.
 *
 * <p>Further migrating the underlying SQL out of
 * {@code MySQLDatabaseConnection} and directly into this class (so the
 * facade no longer needs payslip-specific methods at all) is a reasonable
 * follow-up, but is intentionally not done in this pass to avoid rewriting
 * working, unverified SQL without the ability to test against a live
 * database in this environment.
 */
public class PayslipDAOImpl implements PayslipDAO {

    private final IDatabaseConnection databaseConnection;

    public PayslipDAOImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public PayslipDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public List<Map<String, Object>> getPayslipDataForGeneration(LocalDate startDate, LocalDate endDate) throws Exception {
        return databaseConnection.getPayslipDataForGeneration(startDate, endDate);
    }

    @Override
    public boolean employeeExists(String employeeId) throws Exception {
        return databaseConnection.employeeExists(employeeId);
    }

    @Override
    public List<String> getAvailablePayslipMonths(String employeeId, int year) throws Exception {
        return databaseConnection.getAvailablePayslipMonths(employeeId, year);
    }

    @Override
    public boolean save(String payslipNo, String employeeId, String employeeName,
                         LocalDate periodStart, LocalDate periodEnd, String position, String department,
                         double monthlyRate, double dailyRate, int daysWorked, double overtime,
                         double grossIncome, double totalBenefits, double totalDeductions, double takeHomePay,
                         String generatedBy) throws Exception {
        return databaseConnection.savePayslipToDatabase(
            payslipNo, employeeId, employeeName, periodStart, periodEnd, position, department,
            monthlyRate, dailyRate, daysWorked, overtime, grossIncome, totalBenefits,
            totalDeductions, takeHomePay, generatedBy
        );
    }

    @Override
    public Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate) throws Exception {
        return databaseConnection.getIndividualPayslipDataAsMap(employeeId, startDate, endDate);
    }

    @Override
    public List<Map<String, Object>> findByEmployeeId(String employeeId) throws Exception {
        return databaseConnection.getEmployeePayslips(employeeId);
    }

    @Override
    public Map<String, Object> findByPayslipNumber(String payslipNo, String employeeId) throws Exception {
        return databaseConnection.getPayslipByNumber(payslipNo, employeeId);
    }

    @Override
    public boolean saveDispute(String payslipNo, String employeeId, String reason, List<String> attachments) throws Exception {
        try (java.sql.Connection conn = databaseConnection.getNewConnection()) {
            try (java.sql.Statement _st1 = conn.createStatement()) { _st1.executeUpdate(
                "CREATE TABLE IF NOT EXISTS payslip_dispute (" +
                "  dispute_id INT AUTO_INCREMENT PRIMARY KEY," +
                "  payslip_no VARCHAR(100) NOT NULL," +
                "  emp_id VARCHAR(20) NOT NULL," +
                "  reason TEXT NOT NULL," +
                "  attachments VARCHAR(1000)," +
                "  status ENUM('Pending','Under Review','Resolved','Rejected') NOT NULL DEFAULT 'Pending'," +
                "  submitted_at DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }

            String attachmentNames = attachments.isEmpty() ? null :
                String.join(", ", attachments);

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO payslip_dispute (payslip_no, emp_id, reason, attachments) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, payslipNo);
            ps.setString(2, employeeId);
            ps.setString(3, reason);
            ps.setString(4, attachmentNames);
            ps.executeUpdate();
            return true;
        }}
    }
}
