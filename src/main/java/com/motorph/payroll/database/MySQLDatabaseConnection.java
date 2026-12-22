package com.motorph.payroll.database;



import java.sql.*;

import java.time.LocalDate;

import java.time.format.DateTimeFormatter;

import java.util.*;



/**
 * MySQL implementation of IDatabaseConnection.
 * Provides a shared singleton connection as well as isolated per-operation connections.
 */

public class MySQLDatabaseConnection implements IDatabaseConnection {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MySQLDatabaseConnection.class);




    private static final String DB_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;

    static {
        java.util.Properties props = new java.util.Properties();
        try (java.io.InputStream in = MySQLDatabaseConnection.class
                .getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) props.load(in);
            else log.error("[DB] db.properties not found on classpath. Copy db.properties.example to db.properties.");
        } catch (java.io.IOException e) {
            log.error("[DB] Failed to load db.properties: " + e.getMessage());
        }
        DB_URL      = props.getProperty("db.url",      "jdbc:mysql://localhost:3306/payrollsystem_db");
        DB_USER     = props.getProperty("db.user",     "root");
        DB_PASSWORD = props.getProperty("db.password", "");
    }



    private Connection connection;

    private MySQLDatabaseConnection() {}



    // Singleton for static facade usage

    private static MySQLDatabaseConnection instance;



    public static synchronized MySQLDatabaseConnection getInstance() {

        if (instance == null) {

            instance = new MySQLDatabaseConnection();

            // Create report stored procedures on first instance creation
            instance.createReportStoredProcedures();

        }

        return instance;

    }



    // Connection Management



    @Override
    @edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
        value = "EI_EXPOSE_REP",
        justification = "Shared singleton connection is intentional; callers may close it and it is lazily reopened")
    public Connection getConnection() throws Exception {

        if (connection == null || connection.isClosed()) {

            Class.forName("com.mysql.cj.jdbc.Driver");

            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

        }

        return connection;

    }




    /**
     * Obtain a separate database connection for isolated operations.
     * 
     * This method is useful when you need to perform database operations that should not interfere with the main application connection.
     */

    public Connection getNewConnection() {

        try {

            Class.forName("com.mysql.cj.jdbc.Driver");

            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);

        } catch (ClassNotFoundException e) {
            log.error("[DB] JDBC driver not found: " + e.getMessage());
            return null;
        } catch (SQLException e) {
            log.error("[DB] Connection failed (" + e.getErrorCode() + "): " + e.getMessage());
            return null;
        }

    }



    @Override

    public void closeConnection() {

        try {

            if (connection != null) connection.close();

        } catch (SQLException ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

    }



    // Authentication



    @Override

    public Map<String, Object> authenticateUser(String username, String password) {

        Map<String, Object> data = new HashMap<>();

        data.put("found", false);

        // Authentication is handled by AuthenticationServiceImpl; this is a placeholder.

        return data;

    }



    // Employee Data



    @Override

    public Map<String, Object> getEmployeeData(String employeeId) {

        Map<String, Object> data = new HashMap<>();

        String query = "SELECT e.*, jp.position_name, d.department_name FROM employee e " +

                       "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +

                       "LEFT JOIN department d ON e.department_id = d.department_id WHERE e.emp_id = ?";

        try (Connection conn = getNewConnection();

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

    public boolean employeeExists(String employeeId) {

        String query = "SELECT emp_id FROM employee WHERE emp_id = ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);

            ResultSet rs = stmt.executeQuery();

            return rs.next();

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return false;

    }



    // Payslip Retrieval



    @Override

    public List<Map<String, Object>> getEmployeePayslips(String employeeId) {

        List<Map<String, Object>> payslips = new ArrayList<>();

        String query = "SELECT payslip_no, period_start_date, period_end_date FROM employee_payslip WHERE emp_id = ? ORDER BY period_start_date DESC";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {

                Map<String, Object> payslip = new HashMap<>();

                payslip.put("payslipNo", rs.getString("payslip_no"));

                payslip.put("periodStartDate", rs.getDate("period_start_date"));

                payslip.put("periodEndDate", rs.getDate("period_end_date"));

                payslips.add(payslip);

            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
        return payslips;
    }

    @Override
    public Map<String, Object> getPayslipByNumber(String payslipNo, String employeeId) {
        // Original inline SQL (commented out - using stored procedure instead)
        /*
        String query = "SELECT p.*, CONCAT(e.first_name,' ',e.last_name) AS employee_name, " +
                       "COALESCE(jp.position_name,'') AS employee_position, " +
                       "COALESCE(d.department_name,'') AS department, 0 AS daily_rate, " +
                       "(COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS total_benefits, " +
                       "(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS total_deductions, " +
                       "(p.gross_income-(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS take_home_pay " +
                       "FROM employee_payslip p " +
                       "LEFT JOIN employee e ON p.emp_id=e.emp_id " +
                       "LEFT JOIN job_position jp ON e.position_id=jp.position_id " +
                       "LEFT JOIN department d ON e.department_id=d.department_id " +
                       "WHERE p.payslip_no = ? AND p.emp_id = ?";
        */
        try (Connection conn = getNewConnection();
             CallableStatement cs = conn.prepareCall("{CALL sp_get_payslip_data(?, ?)}")) {
            cs.setString(1, payslipNo);
            cs.setString(2, employeeId);
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                return extractPayslipFromResultSet(rs);
            }
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
        return null;
    }

    @Override

    public Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate) {

        // Original inline SQL (commented out - using stored procedure instead)
        /*
        String query = "SELECT p.*, CONCAT(e.first_name,' ',e.last_name) AS employee_name, " +
                       "COALESCE(jp.position_name,'') AS employee_position, " +
                       "COALESCE(d.department_name,'') AS department, 0 AS daily_rate, " +
                       "(COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS total_benefits, " +
                       "(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS total_deductions, " +
                       "(p.gross_income-(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS take_home_pay " +
                       "FROM employee_payslip p " +
                       "LEFT JOIN employee e ON p.emp_id=e.emp_id " +
                       "LEFT JOIN job_position jp ON e.position_id=jp.position_id " +
                       "LEFT JOIN department d ON e.department_id=d.department_id " +
                       "WHERE p.emp_id = ? AND p.period_start_date = ? AND p.period_end_date = ?";
        */
        try (Connection conn = getNewConnection();
             CallableStatement cs = conn.prepareCall("{CALL sp_get_payslip_by_period(?, ?, ?)}")) {
            cs.setString(1, employeeId);
            cs.setDate(2, java.sql.Date.valueOf(startDate));
            cs.setDate(3, java.sql.Date.valueOf(endDate));
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                return extractPayslipFromResultSet(rs);
            }
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
        return null;
    }






    @Override

    public List<String> getAvailablePayslipMonths(String employeeId, int year) {

        List<String> months = new ArrayList<>();

        String query = "SELECT DISTINCT MONTH(period_start_date) as month_num, " +

                       "DATE_FORMAT(period_start_date, '%M') as month_name " +

                       "FROM employee_payslip " +

                       "WHERE emp_id = ? AND YEAR(period_start_date) = ? " +

                       "ORDER BY month_num";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);

            stmt.setInt(2, year);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {

                months.add(rs.getString("month_name"));

            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return months;

    }



    // Payroll Data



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

        try (Connection conn = getNewConnection();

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

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return employeeData;

    }



    @Override

    public List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate) {

        List<Map<String, Object>> transactions = new ArrayList<>();

        String query = "SELECT * FROM payroll_transaction WHERE transaction_date BETWEEN ? AND ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setDate(1, java.sql.Date.valueOf(startDate));

            stmt.setDate(2, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {

                Map<String, Object> transaction = new HashMap<>();

                transaction.put("transactionId", rs.getString("transaction_id"));

                transaction.put("empId", rs.getString("emp_id"));

                transaction.put("transactionDate", rs.getDate("transaction_date"));

                transaction.put("amount", rs.getDouble("amount"));

                transaction.put("type", rs.getString("type"));

                transactions.add(transaction);

            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return transactions;

    }



    // Payslip Generation



    @Override

    public List<Map<String, Object>> getPayslipDataForGeneration(LocalDate startDate, LocalDate endDate) {

        List<Map<String, Object>> data = new ArrayList<>();

        try (Connection conn = getNewConnection()) {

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

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return data;

    }



    @Override

    public boolean callGeneratePayslipProcedure(LocalDate startDate, LocalDate endDate) {

        String query = "CALL GeneratePayslip(?, ?)";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setDate(1, java.sql.Date.valueOf(startDate));

            stmt.setDate(2, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            return rs.next();

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return false;

    }



    @Override

    public boolean createSamplePayslipData(String employeeId) {

        String query = "INSERT INTO employee_payslip " +

                       "(payslip_no, emp_id, period_start_date, period_end_date, " +

                       "monthly_rate, days_worked, overtime, " +

                       "gross_income, rice_subsidy, phone_allowance, clothing_allowance, " +

                       "social_security_system, philhealth, pag_ibig, withholding_tax) " +

                       "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +

                       "ON DUPLICATE KEY UPDATE " +

                       "monthly_rate = VALUES(monthly_rate), " +

                       "days_worked = VALUES(days_worked), " +

                       "overtime = VALUES(overtime), gross_income = VALUES(gross_income), " +

                       "rice_subsidy = VALUES(rice_subsidy), phone_allowance = VALUES(phone_allowance), " +

                       "clothing_allowance = VALUES(clothing_allowance), " +

                       "social_security_system = VALUES(social_security_system), philhealth = VALUES(philhealth), " +

                       "pag_ibig = VALUES(pag_ibig), withholding_tax = VALUES(withholding_tax)";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            LocalDate today = LocalDate.now();

            LocalDate startDate = today.withDayOfMonth(1);

            LocalDate endDate = today.withDayOfMonth(today.lengthOfMonth());

            String payslipNo = "PSL-" + employeeId + "-" + today.format(DateTimeFormatter.ofPattern("yyyyMMdd"));



            stmt.setString(1, payslipNo);

            stmt.setString(2, employeeId);

            stmt.setDate(3, java.sql.Date.valueOf(startDate));

            stmt.setDate(4, java.sql.Date.valueOf(endDate));

            stmt.setDouble(5, 24000.0);

            stmt.setInt(6, 22);

            stmt.setDouble(7, 8.5);

            stmt.setDouble(8, 26827.27);

            stmt.setDouble(9, 1500.0);

            stmt.setDouble(10, 500.0);

            stmt.setDouble(11, 500.0);

            stmt.setDouble(12, 1600.0);

            stmt.setDouble(13, 800.0);

            stmt.setDouble(14, 100.0);

            stmt.setDouble(15, 2500.0);

            int rowsAffected = stmt.executeUpdate();

            return rowsAffected > 0;

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return false;

    }



    // Attendance



    @Override

    public int getActualDaysWorked(String employeeId, LocalDate startDate, LocalDate endDate) {

        String query = "SELECT COUNT(*) as days_worked FROM attendance_record " +

                       "WHERE emp_id = ? AND date BETWEEN ? AND ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);

            stmt.setDate(2, java.sql.Date.valueOf(startDate));

            stmt.setDate(3, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {

                return rs.getInt("days_worked");

            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return 0; // No attendance records means no days worked

    }



    @Override

    public double getActualOvertimeHours(String employeeId, LocalDate startDate, LocalDate endDate) {

        String query = "SELECT COALESCE(SUM(overtime_hours), 0) as total_overtime FROM attendance_record " +

                       "WHERE emp_id = ? AND date BETWEEN ? AND ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);

            stmt.setDate(2, java.sql.Date.valueOf(startDate));

            stmt.setDate(3, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {

                return rs.getDouble("total_overtime");

            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return 0.0;

    }



    @Override

    public int getActualLateMinutes(String employeeId, LocalDate startDate, LocalDate endDate) {

        String query = "SELECT COALESCE(SUM(late_minutes), 0) as total_late FROM attendance_record " +

                       "WHERE emp_id = ? AND date BETWEEN ? AND ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, employeeId);

            stmt.setDate(2, java.sql.Date.valueOf(startDate));

            stmt.setDate(3, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {

                return rs.getInt("total_late");

            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        return 0;

    }



    // Validation



    @Override

    public boolean hasAttendanceData(LocalDate startDate, LocalDate endDate) {

        String query = "SELECT COUNT(*) FROM attendance_record WHERE date BETWEEN ? AND ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setDate(1, java.sql.Date.valueOf(startDate));

            stmt.setDate(2, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            return rs.next() && rs.getInt(1) > 0;

        } catch (Exception ignored) {


            return false;

        }

    }



    @Override

    public boolean hasEmployeeRates() {

        String query = "SELECT COUNT(*) FROM employees WHERE daily_rate > 0";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            ResultSet rs = stmt.executeQuery();

            return rs.next() && rs.getInt(1) > 0;

        } catch (Exception ignored) {


            return false;

        }

    }



    @Override

    public boolean hasLeaveData(LocalDate startDate, LocalDate endDate) {

        String query = "SELECT COUNT(*) FROM leave_requests WHERE start_date BETWEEN ? AND ?";

        try (Connection conn = getNewConnection();

             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setDate(1, java.sql.Date.valueOf(startDate));

            stmt.setDate(2, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();

            return rs.next() && rs.getInt(1) > 0;

        } catch (Exception ignored) {


            return false;

        }

    }



    // Payslip Save



    @Override

    public boolean savePayslipToDatabase(String payslipNo, String employeeId, String employeeName,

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



        try (Connection conn = getNewConnection();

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



            return false;

        }

    }



    // Attendance Log (clock-in/out persistence)

    @Override
    public void ensureAttendanceUniqueConstraint() {
        try (Connection conn = getNewConnection();
             java.sql.Statement stmt = conn.createStatement()) {

            // 1. Make time columns nullable for partial (clock-in only) records
            String[] makeNullable = {
                "ALTER TABLE attendance_record MODIFY COLUMN break_out time NULL",
                "ALTER TABLE attendance_record MODIFY COLUMN break_in  time NULL",
                "ALTER TABLE attendance_record MODIFY COLUMN time_out  time NULL"
            };
            for (String sql : makeNullable) {
                try { stmt.execute(sql); } catch (Exception ignore) { log.error("[MySQLDatabaseConnection] " + ignore.getMessage()); }
            }

            // 2. Add computed/audit columns if absent
            String[] addCols = {
                "ALTER TABLE attendance_record ADD COLUMN overtime_hours DECIMAL(5,2) NOT NULL DEFAULT 0.00 AFTER over_break",
                "ALTER TABLE attendance_record ADD COLUMN late_minutes   INT          NOT NULL DEFAULT 0    AFTER overtime_hours",
                "ALTER TABLE attendance_record ADD COLUMN notes          TEXT         NULL                  AFTER late_minutes"
            };
            for (String sql : addCols) {
                try { stmt.execute(sql); } catch (Exception ignore) { /* column already exists */ }
            }

            // 3. Add UNIQUE (emp_id, date) if not already present
            String checkSql = "SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS " +
                              "WHERE TABLE_SCHEMA = DATABASE() " +
                              "AND TABLE_NAME = 'attendance_record' " +
                              "AND CONSTRAINT_NAME = 'uk_emp_date'";
            ResultSet rs = stmt.executeQuery(checkSql);
            if (rs.next() && rs.getInt(1) == 0) {
                stmt.execute("ALTER TABLE attendance_record " +
                             "ADD CONSTRAINT uk_emp_date UNIQUE (emp_id, date)");
            }

        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        // Seed sample attendance data for employee 10013; also removes any stray 11013 records
        seedSampleAttendanceDataFor10013();

        // Create report stored procedures
        createReportStoredProcedures();
    }

    /**
     * Seeds 10 sample attendance records for employee 10013.
     * Also deletes any records mistakenly inserted for emp_id 11013.
     *
     * Distribution (shift 08:00–17:00, 1-hour mandatory lunch):
     *   8 × Complete
     *   1 × Late     (clocked in 08:32, net = 8 h)
     *   1 × Overbreak (30-min extra lunch, net = 8 h, most recent = Complete)
     *
     * Uses INSERT IGNORE so existing rows for 10013 are never overwritten.
     */
    private void seedSampleAttendanceDataFor10013() {
        try (Connection conn = getNewConnection();
             java.sql.Statement stmt = conn.createStatement()) {

            // 1. Remove any stray records inserted for the wrong emp_id (11013)
            try {
                stmt.executeUpdate("DELETE FROM attendance_record WHERE emp_id = 11013");
            } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

            // 1b. Remove the test seed that was mistakenly placed on today's date (2026-03-11).
            //     Leaving today empty lets the user actually clock in when they open attendance.
            try {
                stmt.executeUpdate(
                    "DELETE FROM attendance_record WHERE emp_id = 10013 AND date = '2026-03-11'");
            } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

            // 2. Seed for 10013. INSERT IGNORE skips dates that already exist.
            //    Most recent entry is 2026-03-10 (yesterday) so today is always open for clock-in.
            String cols =
                "INSERT IGNORE INTO attendance_record " +
                "(emp_id, date, time_in, break_out, break_in, time_out, over_break, overtime_hours, late_minutes) VALUES ";

            String[] rows = {
                // 2026-03-10: Complete (most recent, yesterday)
                "(10013,'2026-03-10','08:00:00','12:00:00','13:00:00','17:00:00',NULL,0.00,0)",
                // 2026-03-09: Late (in=08:32, net=8 h, late=32 min)
                "(10013,'2026-03-09','08:32:00','12:00:00','13:00:00','17:32:00',NULL,0.00,32)",
                // 2026-03-07: Overbreak (lunch 12:00-13:30 = 90 min, OB=30 min)
                "(10013,'2026-03-07','08:00:00','12:00:00','13:30:00','17:30:00','00:30:00',0.00,0)",
                // 2026-03-06: Complete
                "(10013,'2026-03-06','07:58:00','12:02:00','13:02:00','17:00:00',NULL,0.00,0)",
                // 2026-03-05: Complete
                "(10013,'2026-03-05','08:00:00','12:00:00','13:00:00','17:00:00',NULL,0.00,0)",
                // 2026-03-04: Complete
                "(10013,'2026-03-04','07:55:00','12:05:00','13:05:00','17:00:00',NULL,0.00,0)",
                // 2026-03-03: Complete
                "(10013,'2026-03-03','08:00:00','12:00:00','13:00:00','17:00:00',NULL,0.00,0)",
                // 2026-02-28: Complete
                "(10013,'2026-02-28','07:59:00','12:00:00','13:00:00','17:01:00',NULL,0.00,0)",
                // 2026-02-27: Complete
                "(10013,'2026-02-27','08:00:00','12:00:00','13:00:00','17:00:00',NULL,0.00,0)",
                // 2026-02-26: Complete
                "(10013,'2026-02-26','07:57:00','12:00:00','13:00:00','17:03:00',NULL,0.00,0)"
            };

            for (String row : rows) {
                try {
                    stmt.executeUpdate(cols + row);
                } catch (Exception ignore) { /* duplicate date, skip */ }
            }
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
    }

    /**
     * Creates or replaces stored procedures for report queries.
     * Safe to call on every app launch; uses DROP IF EXISTS.
     */
    private void createReportStoredProcedures() {
        try (Connection conn = getNewConnection();
             java.sql.Statement stmt = conn.createStatement()) {

            // 1. sp_get_attendance_records - aggregate attendance report
            String spAttendance = "DROP PROCEDURE IF EXISTS sp_get_attendance_records";
            try { stmt.execute(spAttendance); } catch (Exception ignore) { log.error("[MySQLDatabaseConnection] " + ignore.getMessage()); }
            spAttendance =
                "CREATE PROCEDURE sp_get_attendance_records()\n" +
                "BEGIN\n" +
                "  SELECT a.emp_id, CONCAT(e.first_name,' ',e.last_name) AS emp_name,\n" +
                "         COALESCE(d.department_name,'Unassigned') AS department,\n" +
                "         a.date AS attendance_date, a.time_in, a.time_out,\n" +
                "         IFNULL(ROUND(TIME_TO_SEC(TIMEDIFF(a.time_out,a.time_in))/3600 - 1, 2), 0) AS net_hrs,\n" +
                "         COALESCE(CONCAT(sup.first_name,' ',sup.last_name),'N/A') AS supervisor_name,\n" +
                "         CASE WHEN a.time_in IS NULL THEN 'Absent'\n" +
                "              WHEN a.time_in <= '08:10:00' THEN 'Present' ELSE 'Late' END AS status\n" +
                "  FROM attendance_record a\n" +
                "  JOIN employee e ON a.emp_id = e.emp_id\n" +
                "  LEFT JOIN department d ON e.department_id = d.department_id\n" +
                "  LEFT JOIN employee sup ON e.supervisor_id = sup.emp_id\n" +
                "  ORDER BY a.date DESC, e.last_name;\n" +
                "END";
            stmt.execute(spAttendance);

            // 2. sp_get_employee_timecard - individual employee timecard
            String spTimecard = "DROP PROCEDURE IF EXISTS sp_get_employee_timecard";
            try { stmt.execute(spTimecard); } catch (Exception ignore) { log.error("[MySQLDatabaseConnection] " + ignore.getMessage()); }
            spTimecard =
                "CREATE PROCEDURE sp_get_employee_timecard(IN p_emp_id VARCHAR(20), IN p_start DATE, IN p_end DATE)\n" +
                "BEGIN\n" +
                "  SELECT e.emp_id, CONCAT(e.last_name,', ',e.first_name) employee_name,\n" +
                "         COALESCE(jp.position_name,'N/A') position,\n" +
                "         COALESCE(d.department_name,'N/A') department,\n" +
                "         a.date, a.time_in, a.break_out, a.break_in, a.time_out, a.late_minutes\n" +
                "  FROM employee e\n" +
                "  LEFT JOIN job_position jp ON e.position_id=jp.position_id\n" +
                "  LEFT JOIN department d ON e.department_id=d.department_id\n" +
                "  LEFT JOIN attendance_record a ON e.emp_id=a.emp_id AND a.date>=p_start AND a.date<=p_end\n" +
                "  WHERE e.emp_id=p_emp_id\n" +
                "  ORDER BY a.date;\n" +
                "END";
            stmt.execute(spTimecard);

            // 3. sp_get_payroll_summary_report - payroll summary with optional filters
            String spPayroll = "DROP PROCEDURE IF EXISTS sp_get_payroll_summary_report";
            try { stmt.execute(spPayroll); } catch (Exception ignore) { log.error("[MySQLDatabaseConnection] " + ignore.getMessage()); }
            spPayroll =
                "CREATE PROCEDURE sp_get_payroll_summary_report(\n" +
                "  IN p_start DATE, IN p_end DATE, IN p_dept_filter VARCHAR(100), IN p_emp_filter VARCHAR(20)\n" +
                ")\n" +
                "BEGIN\n" +
                "  SELECT pt.emp_id, CONCAT(e.last_name,', ',e.first_name) employee_name,\n" +
                "         COALESCE(jp.position_name,'-') position_name,\n" +
                "         COALESCE(d.department_name,'-') department_name,\n" +
                "         pt.gross_income, pt.basic_pay,\n" +
                "         COALESCE(gov.sss_number,'-') sss_no,\n" +
                "         COALESCE(gov.philhealth_number,'-') ph_no,\n" +
                "         COALESCE(gov.pagibig_number,'-') pi_no,\n" +
                "         COALESCE(gov.tin_number,'-') tin_no\n" +
                "  FROM payroll_transaction pt\n" +
                "  LEFT JOIN employee e ON pt.emp_id=e.emp_id\n" +
                "  LEFT JOIN job_position jp ON e.position_id=jp.position_id\n" +
                "  LEFT JOIN department d ON e.department_id=d.department_id\n" +
                "  LEFT JOIN government_id gov ON pt.emp_id=gov.emp_id\n" +
                "  WHERE pt.pay_period_start>=p_start AND pt.pay_period_end<=p_end\n" +
                "    AND (p_dept_filter IS NULL OR p_dept_filter='' OR p_dept_filter='All Departments' OR d.department_name=p_dept_filter)\n" +
                "    AND (p_emp_filter IS NULL OR p_emp_filter='' OR pt.emp_id=p_emp_filter)\n" +
                "  ORDER BY d.department_name, e.last_name;\n" +
                "END";
            stmt.execute(spPayroll);

            // 4. sp_get_payslip_data - individual payslip by number and employee
            String spPayslip = "DROP PROCEDURE IF EXISTS sp_get_payslip_data";
            try { stmt.execute(spPayslip); } catch (Exception ignore) { log.error("[MySQLDatabaseConnection] " + ignore.getMessage()); }
            spPayslip =
                "CREATE PROCEDURE sp_get_payslip_data(IN p_payslip_no VARCHAR(100), IN p_emp_id VARCHAR(20))\n" +
                "BEGIN\n" +
                "  SELECT p.*, CONCAT(e.first_name,' ',e.last_name) AS employee_name,\n" +
                "         COALESCE(jp.position_name,'') AS employee_position,\n" +
                "         COALESCE(d.department_name,'') AS department,\n" +
                "         (COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS total_benefits,\n" +
                "         (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS total_deductions,\n" +
                "         (p.gross_income-(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS take_home_pay\n" +
                "  FROM employee_payslip p\n" +
                "  LEFT JOIN employee e ON p.emp_id=e.emp_id\n" +
                "  LEFT JOIN job_position jp ON e.position_id=jp.position_id\n" +
                "  LEFT JOIN department d ON e.department_id=d.department_id\n" +
                "  WHERE p.payslip_no=p_payslip_no AND p.emp_id=p_emp_id;\n" +
                "END";
            stmt.execute(spPayslip);

            // 5. sp_get_payslip_by_period - individual payslip by employee and date range
            String spPayslipPeriod = "DROP PROCEDURE IF EXISTS sp_get_payslip_by_period";
            try { stmt.execute(spPayslipPeriod); } catch (Exception ignore) { log.error("[MySQLDatabaseConnection] " + ignore.getMessage()); }
            spPayslipPeriod =
                "CREATE PROCEDURE sp_get_payslip_by_period(IN p_emp_id VARCHAR(20), IN p_start DATE, IN p_end DATE)\n" +
                "BEGIN\n" +
                "  SELECT p.*, CONCAT(e.first_name,' ',e.last_name) AS employee_name,\n" +
                "         COALESCE(jp.position_name,'') AS employee_position,\n" +
                "         COALESCE(d.department_name,'') AS department,\n" +
                "         (COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS total_benefits,\n" +
                "         (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS total_deductions,\n" +
                "         (p.gross_income-(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS take_home_pay\n" +
                "  FROM employee_payslip p\n" +
                "  LEFT JOIN employee e ON p.emp_id=e.emp_id\n" +
                "  LEFT JOIN job_position jp ON e.position_id=jp.position_id\n" +
                "  LEFT JOIN department d ON e.department_id=d.department_id\n" +
                "  WHERE p.emp_id=p_emp_id AND p.period_start_date=p_start AND p.period_end_date=p_end;\n" +
                "END";
            stmt.execute(spPayslipPeriod);

        } catch (Exception ex) {
            log.error("[DB] Error creating report stored procedures: " + ex.getMessage());
        }
    }

    /** Standard shift start time, used for late-minute calculation. */
    private static final java.time.LocalTime STANDARD_START = java.time.LocalTime.of(8, 0, 0);
    /** Mandatory minimum lunch deduction in minutes. */
    private static final long STANDARD_LUNCH_MINUTES = 60L;

    @Override
    public boolean saveAttendanceRecord(String empId, LocalDate date,
                                        java.time.LocalTime clockIn,
                                        java.time.LocalTime clockOut,
                                        java.time.LocalTime lunchStart,
                                        java.time.LocalTime lunchEnd,
                                        java.time.LocalTime overbreak) {
        // Compute derived fields
        int lateMinutes = 0;
        if (clockIn != null && clockIn.isAfter(STANDARD_START)) {
            lateMinutes = (int) java.time.Duration.between(STANDARD_START, clockIn).toMinutes();
        }

        double overtimeHours = 0.0;
        if (clockIn != null && clockOut != null) {
            java.time.Duration total = java.time.Duration.between(clockIn, clockOut);
            // Effective lunch: always deduct at least the mandatory 60 minutes
            long actualLunch = (lunchStart != null && lunchEnd != null)
                ? java.time.Duration.between(lunchStart, lunchEnd).toMinutes()
                : 0L;
            long effectiveLunch = Math.max(actualLunch, STANDARD_LUNCH_MINUTES);
            java.time.Duration net = total.minusMinutes(effectiveLunch);
            double netHours = net.toHours() + net.toMinutesPart() / 60.0 + net.toSecondsPart() / 3600.0;
            if (netHours > 8.0) {
                overtimeHours = Math.round((netHours - 8.0) * 1000.0) / 1000.0;
            }
        }

        // Persist
        String sql =
            "INSERT INTO attendance_record " +
            "  (emp_id, date, time_in, time_out, break_out, break_in, over_break, overtime_hours, late_minutes) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
            "ON DUPLICATE KEY UPDATE " +
            "  time_in        = COALESCE(VALUES(time_in),    time_in), " +
            "  time_out       = COALESCE(VALUES(time_out),   time_out), " +
            "  break_out      = COALESCE(VALUES(break_out),  break_out), " +
            "  break_in       = COALESCE(VALUES(break_in),   break_in), " +
            "  over_break     = COALESCE(VALUES(over_break), over_break), " +
            "  overtime_hours = VALUES(overtime_hours), " +
            "  late_minutes   = VALUES(late_minutes)";

        try (Connection conn = getNewConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1,    Integer.parseInt(empId));
            stmt.setDate(2,   java.sql.Date.valueOf(date));
            stmt.setObject(3, clockIn    != null ? java.sql.Time.valueOf(clockIn)    : null);
            stmt.setObject(4, clockOut   != null ? java.sql.Time.valueOf(clockOut)   : null);
            stmt.setObject(5, lunchStart != null ? java.sql.Time.valueOf(lunchStart) : null);
            stmt.setObject(6, lunchEnd   != null ? java.sql.Time.valueOf(lunchEnd)   : null);
            stmt.setObject(7, overbreak  != null ? java.sql.Time.valueOf(overbreak)  : null);
            stmt.setDouble(8, overtimeHours);
            stmt.setInt(9,    lateMinutes);
            return stmt.executeUpdate() > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override
    public boolean saveAttendanceNote(String empId, LocalDate date, String notes) {
        String sql = "UPDATE attendance_record SET notes = ? " +
                     "WHERE emp_id = ? AND date = ?";
        try (Connection conn = getNewConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, notes);
            stmt.setInt(2,    Integer.parseInt(empId));
            stmt.setDate(3,   java.sql.Date.valueOf(date));
            return stmt.executeUpdate() > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override
    public List<Map<String, Object>> getAttendanceHistory(String empId, int limit) {
        List<Map<String, Object>> records = new ArrayList<>();
        int parsedId;
        if (empId == null || empId.trim().isEmpty()) {
            return records;
        }
        try {
            parsedId = Integer.parseInt(empId.trim());
        } catch (NumberFormatException e) {
            return records;
        }

        // Stage 1: try the full query (includes columns added by ensureAttendanceUniqueConstraint)
        String fullSql =
            "SELECT date, time_in, break_out, break_in, time_out, over_break, " +
            "       overtime_hours, late_minutes, notes " +
            "FROM attendance_record " +
            "WHERE emp_id = ? " +
            "ORDER BY date DESC " +
            "LIMIT ?";

        try (Connection conn = getNewConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(fullSql)) {
            stmt.setInt(1, parsedId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("date",           rs.getDate("date"));
                    row.put("time_in",        rs.getTime("time_in"));
                    row.put("break_out",      rs.getTime("break_out"));
                    row.put("break_in",       rs.getTime("break_in"));
                    row.put("time_out",       rs.getTime("time_out"));
                    row.put("over_break",     rs.getTime("over_break"));
                    row.put("overtime_hours", rs.getDouble("overtime_hours"));
                    row.put("late_minutes",   rs.getInt("late_minutes"));
                    row.put("notes",          rs.getString("notes"));
                    records.add(row);
                }
            }
            return records; // success: return full results
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }

        // Stage 2 fallback: basic query without the newly added columns
        // (columns may not exist yet if ensureAttendanceUniqueConstraint hasn't run successfully)
        String basicSql =
            "SELECT date, time_in, break_out, break_in, time_out, over_break " +
            "FROM attendance_record " +
            "WHERE emp_id = ? " +
            "ORDER BY date DESC " +
            "LIMIT ?";

        try (Connection conn = getNewConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(basicSql)) {
            stmt.setInt(1, parsedId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("date",           rs.getDate("date"));
                    row.put("time_in",        rs.getTime("time_in"));
                    row.put("break_out",      rs.getTime("break_out"));
                    row.put("break_in",       rs.getTime("break_in"));
                    row.put("time_out",       rs.getTime("time_out"));
                    row.put("over_break",     rs.getTime("over_break"));
                    // New columns absent; supply safe defaults so display still works
                    row.put("overtime_hours", 0.0);
                    row.put("late_minutes",   0);
                    row.put("notes",          null);
                    records.add(row);
                }
            }
        } catch (Exception basicEx) { log.error("[MySQLDatabaseConnection] " + basicEx.getMessage()); }
        return records;
    }

    // Private Helper



    private Map<String, Object> extractPayslipFromResultSet(ResultSet rs) throws SQLException {

        Map<String, Object> payslip = new HashMap<>();

        payslip.put("payslipNo", rs.getString("payslip_no"));

        payslip.put("empId", rs.getString("emp_id"));

        payslip.put("employeeName", rs.getString("employee_name"));

        payslip.put("periodStartDate", rs.getDate("period_start_date"));

        payslip.put("periodEndDate", rs.getDate("period_end_date"));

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

    
    // Holiday Management
    
    @Override
    public List<Map<String, Object>> getHolidaysInPeriod(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> holidays = new ArrayList<>();
        String query = "SELECT h.holiday_id, h.holiday_name, h.holiday_date, h.holiday_type, h.is_active " +
                      "FROM holidays h WHERE h.holiday_date BETWEEN ? AND ? AND h.is_active = TRUE " +
                      "UNION " +
                      "SELECT h.holiday_id, h.holiday_name, gh.holiday_date, h.holiday_type, h.is_active " +
                      "FROM generated_holidays gh JOIN holidays h ON gh.holiday_id = h.holiday_id " +
                      "WHERE gh.holiday_date BETWEEN ? AND ? AND h.is_active = TRUE " +
                      "ORDER BY holiday_date";
        
        try (Connection conn = getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDate(1, java.sql.Date.valueOf(startDate));
            stmt.setDate(2, java.sql.Date.valueOf(endDate));
            stmt.setDate(3, java.sql.Date.valueOf(startDate));
            stmt.setDate(4, java.sql.Date.valueOf(endDate));
            
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> holiday = new HashMap<>();
                holiday.put("holidayId", rs.getInt("holiday_id"));
                holiday.put("holidayName", rs.getString("holiday_name"));
                holiday.put("holidayDate", rs.getDate("holiday_date"));
                holiday.put("holidayType", rs.getString("holiday_type"));
                holiday.put("isActive", rs.getBoolean("is_active"));
                holidays.add(holiday);
            }
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
        
        return holidays;
    }
    
    @Override
    public boolean isHoliday(LocalDate date) {
        String query = "SELECT COUNT(*) FROM holidays WHERE holiday_date = ? AND is_active = TRUE";
        
        try (Connection conn = getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDate(1, java.sql.Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }
    
    @Override
    public Map<String, Object> getHolidayDetails(LocalDate date) {
        String query = "SELECT * FROM holidays WHERE holiday_date = ? AND is_active = TRUE";
        
        try (Connection conn = getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDate(1, java.sql.Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                Map<String, Object> holiday = new HashMap<>();
                holiday.put("holidayId", rs.getInt("holiday_id"));
                holiday.put("holidayName", rs.getString("holiday_name"));
                holiday.put("holidayDate", rs.getDate("holiday_date"));
                holiday.put("holidayType", rs.getString("holiday_type"));
                holiday.put("isActive", rs.getBoolean("is_active"));
                return holiday;
            }
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
        
        return null;
    }
    
    @Override
    public boolean recordHolidayWork(String empId, LocalDate holidayDate, double hoursWorked, double overtimeHours) {
        String query = "INSERT INTO holiday_work_attendance (emp_id, holiday_date, hours_worked, overtime_hours, is_worked) " +
                      "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE hours_worked = ?, overtime_hours = ?, is_worked = ?";
        
        try (Connection conn = getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            boolean isWorked = hoursWorked > 0;
            
            stmt.setInt(1, Integer.parseInt(empId));
            stmt.setDate(2, java.sql.Date.valueOf(holidayDate));
            stmt.setDouble(3, hoursWorked);
            stmt.setDouble(4, overtimeHours);
            stmt.setBoolean(5, isWorked);
            stmt.setDouble(6, hoursWorked);
            stmt.setDouble(7, overtimeHours);
            stmt.setBoolean(8, isWorked);
            
            return stmt.executeUpdate() > 0;
        } catch (Exception ignored) {
            return false;
        }
    }
    
    @Override
    public List<Map<String, Object>> getHolidayWorkAttendance(String empId, LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> attendance = new ArrayList<>();
        String query = "SELECT hwa.*, h.holiday_name, h.holiday_type " +
                      "FROM holiday_work_attendance hwa " +
                      "LEFT JOIN generated_holidays gh ON hwa.holiday_date = gh.holiday_date " +
                      "JOIN holidays h ON h.holiday_id = gh.holiday_id OR hwa.holiday_date = h.holiday_date " +
                      "WHERE hwa.emp_id = ? AND hwa.holiday_date BETWEEN ? AND ? " +
                      "ORDER BY hwa.holiday_date";
        
        try (Connection conn = getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setInt(1, Integer.parseInt(empId));
            stmt.setDate(2, java.sql.Date.valueOf(startDate));
            stmt.setDate(3, java.sql.Date.valueOf(endDate));
            
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> record = new HashMap<>();
                record.put("attendanceId", rs.getInt("attendance_id"));
                record.put("empId", rs.getInt("emp_id"));
                record.put("holidayDate", rs.getDate("holiday_date"));
                record.put("hoursWorked", rs.getDouble("hours_worked"));
                record.put("isWorked", rs.getBoolean("is_worked"));
                record.put("overtimeHours", rs.getDouble("overtime_hours"));
                record.put("holidayName", rs.getString("holiday_name"));
                record.put("holidayType", rs.getString("holiday_type"));
                attendance.add(record);
            }
        } catch (Exception ignored) { log.error("[MySQLDatabaseConnection] " + ignored.getMessage()); }
        
        return attendance;
    }



}
