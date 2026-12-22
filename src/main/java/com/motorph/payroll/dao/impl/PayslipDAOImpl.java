package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.PayslipDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MySQL implementation of {@link PayslipDAO}.
 *
 * <p>Owns all payslip persistence SQL directly. The bodies were moved
 * verbatim out of {@code MySQLDatabaseConnection} (which is now a pure
 * connection provider); {@link #saveDispute} was moved earlier out of
 * {@code PayslipServiceImpl}.
 */
public class PayslipDAOImpl implements PayslipDAO {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PayslipDAOImpl.class);

    private final IDatabaseConnection databaseConnection;

    public PayslipDAOImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public PayslipDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public List<Map<String, Object>> getPayslipDataForGeneration(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> data = new ArrayList<>();
        try (Connection conn = databaseConnection.getNewConnection()) {
            // First, call the GeneratePayslip stored procedure
            CallableStatement callStmt = conn.prepareCall("{call GeneratePayslip(?, ?)}");
            callStmt.setDate(1, java.sql.Date.valueOf(startDate));
            callStmt.setDate(2, java.sql.Date.valueOf(endDate));
            callStmt.execute();
            callStmt.close();

            // Then, retrieve the generated payslip data from employee_payslip table
            String query = """
                SELECT
                    p.payslip_no,
                    p.emp_id,
                    CONCAT(e.first_name,' ',e.last_name) AS employee_name,
                    COALESCE(jp.position_name,'') AS position,
                    COALESCE(d.department_name,'') AS department,
                    p.monthly_rate,
                    0 AS daily_rate,
                    p.days_worked,
                    p.overtime,
                    p.gross_income,
                    (COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS total_benefits,
                    (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS total_deductions,
                    (p.gross_income - (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS take_home_pay
                FROM employee_payslip p
                LEFT JOIN employee e ON p.emp_id=e.emp_id
                LEFT JOIN job_position jp ON e.position_id=jp.position_id
                LEFT JOIN department d ON e.department_id=d.department_id
                WHERE p.period_start_date = ? AND p.period_end_date = ?
                ORDER BY p.emp_id
                """;
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setDate(1, java.sql.Date.valueOf(startDate));
            stmt.setDate(2, java.sql.Date.valueOf(endDate));
            ResultSet rs = stmt.executeQuery();
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                data.add(row);
            }
            rs.close();
            stmt.close();
        } catch (Exception ignored) { log.error("[PayslipDAOImpl] " + ignored.getMessage()); }
        return data;
    }

    @Override
    public boolean employeeExists(String employeeId) {
        String query = "SELECT emp_id FROM employee WHERE emp_id = ?";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        } catch (Exception ignored) { log.error("[PayslipDAOImpl] " + ignored.getMessage()); }
        return false;
    }

    @Override
    public List<String> getAvailablePayslipMonths(String employeeId, int year) {
        List<String> months = new ArrayList<>();
        String query = "SELECT DISTINCT MONTH(period_start_date) as month_num, " +
                       "DATE_FORMAT(period_start_date, '%M') as month_name " +
                       "FROM employee_payslip " +
                       "WHERE emp_id = ? AND YEAR(period_start_date) = ? " +
                       "ORDER BY month_num";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            stmt.setInt(2, year);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                months.add(rs.getString("month_name"));
            }
        } catch (Exception ignored) { log.error("[PayslipDAOImpl] " + ignored.getMessage()); }
        return months;
    }

    @Override
    public boolean save(String payslipNo, String employeeId, String employeeName,
                         LocalDate periodStart, LocalDate periodEnd, String position, String department,
                         double monthlyRate, double dailyRate, int daysWorked, double overtime,
                         double grossIncome, double totalBenefits, double totalDeductions, double takeHomePay,
                         String generatedBy) {
        String query = """
            INSERT INTO employee_payslip (
                payslip_no, emp_id, period_start_date, period_end_date,
                monthly_rate, days_worked, overtime,
                gross_income, rice_subsidy, phone_allowance, clothing_allowance,
                social_security_system, philhealth, pag_ibig, withholding_tax
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                monthly_rate = VALUES(monthly_rate),
                days_worked = VALUES(days_worked),
                overtime = VALUES(overtime),
                gross_income = VALUES(gross_income),
                rice_subsidy = VALUES(rice_subsidy),
                phone_allowance = VALUES(phone_allowance),
                clothing_allowance = VALUES(clothing_allowance),
                social_security_system = VALUES(social_security_system),
                philhealth = VALUES(philhealth),
                pag_ibig = VALUES(pag_ibig),
                withholding_tax = VALUES(withholding_tax)
            """;

        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            double riceSubsidy = 1500;
            double phoneAllowance = 500;
            double clothingAllowance = 500;
            double sss = grossIncome * 0.045;
            double philhealth = grossIncome * 0.03;
            double pagibig = 100;
            double withholdingTax = grossIncome * 0.15;

            stmt.setString(1, payslipNo);
            stmt.setString(2, employeeId);
            stmt.setDate(3, java.sql.Date.valueOf(periodStart));
            stmt.setDate(4, java.sql.Date.valueOf(periodEnd));
            stmt.setDouble(5, monthlyRate);
            stmt.setInt(6, daysWorked);
            stmt.setDouble(7, overtime);
            stmt.setDouble(8, grossIncome);
            stmt.setDouble(9, riceSubsidy);
            stmt.setDouble(10, phoneAllowance);
            stmt.setDouble(11, clothingAllowance);
            stmt.setDouble(12, sss);
            stmt.setDouble(13, philhealth);
            stmt.setDouble(14, pagibig);
            stmt.setDouble(15, withholdingTax);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException ignored) {
            log.error("[PayslipDAOImpl] " + ignored.getMessage());
            return false;
        }
    }

    @Override
    public Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate) {
        try (Connection conn = databaseConnection.getNewConnection();
             CallableStatement cs = conn.prepareCall("{CALL sp_get_payslip_by_period(?, ?, ?)}")) {
            cs.setString(1, employeeId);
            cs.setDate(2, java.sql.Date.valueOf(startDate));
            cs.setDate(3, java.sql.Date.valueOf(endDate));
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                return extractPayslipFromResultSet(rs);
            }
        } catch (Exception ignored) { log.error("[PayslipDAOImpl] " + ignored.getMessage()); }
        return null;
    }

    @Override
    public List<Map<String, Object>> findByEmployeeId(String employeeId) {
        List<Map<String, Object>> payslips = new ArrayList<>();
        String query = "SELECT payslip_no, period_start_date, period_end_date FROM employee_payslip WHERE emp_id = ? ORDER BY period_start_date DESC";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> payslip = new HashMap<>();
                payslip.put("payslipNo", rs.getString("payslip_no"));
                payslip.put("periodStartDate", localDate(rs, "period_start_date"));
                payslip.put("periodEndDate", localDate(rs, "period_end_date"));
                payslips.add(payslip);
            }
        } catch (Exception ignored) { log.error("[PayslipDAOImpl] " + ignored.getMessage()); }
        return payslips;
    }

    @Override
    public Map<String, Object> findByPayslipNumber(String payslipNo, String employeeId) {
        try (Connection conn = databaseConnection.getNewConnection();
             CallableStatement cs = conn.prepareCall("{CALL sp_get_payslip_data(?, ?)}")) {
            cs.setString(1, payslipNo);
            cs.setString(2, employeeId);
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                return extractPayslipFromResultSet(rs);
            }
        } catch (Exception ignored) { log.error("[PayslipDAOImpl] " + ignored.getMessage()); }
        return null;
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


    private static LocalDate localDate(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d != null ? d.toLocalDate() : null;
    }

    private Map<String, Object> extractPayslipFromResultSet(ResultSet rs) throws SQLException {
        Map<String, Object> payslip = new HashMap<>();
        payslip.put("payslipNo", rs.getString("payslip_no"));
        payslip.put("empId", rs.getString("emp_id"));
        payslip.put("employeeName", rs.getString("employee_name"));
        payslip.put("periodStartDate", localDate(rs, "period_start_date"));
        payslip.put("periodEndDate", localDate(rs, "period_end_date"));
        payslip.put("employeePosition", rs.getString("employee_position"));
        payslip.put("department", rs.getString("department"));
        payslip.put("monthlyRate", rs.getDouble("monthly_rate"));
        payslip.put("dailyRate", rs.getDouble("daily_rate"));
        payslip.put("daysWorked", rs.getInt("days_worked"));
        payslip.put("overtime", rs.getDouble("overtime"));
        payslip.put("grossIncome", rs.getDouble("gross_income"));
        payslip.put("riceSubsidy", rs.getDouble("rice_subsidy"));
        payslip.put("phoneAllowance", rs.getDouble("phone_allowance"));
        payslip.put("clothingAllowance", rs.getDouble("clothing_allowance"));
        payslip.put("totalBenefits", rs.getDouble("total_benefits"));
        payslip.put("socialSecuritySystem", rs.getDouble("social_security_system"));
        payslip.put("philhealth", rs.getDouble("philhealth"));
        payslip.put("pagIbig", rs.getDouble("pag_ibig"));
        payslip.put("withholdingTax", rs.getDouble("withholding_tax"));
        payslip.put("totalDeductions", rs.getDouble("total_deductions"));
        payslip.put("takeHomePay", rs.getDouble("take_home_pay"));
        return payslip;
    }
}
