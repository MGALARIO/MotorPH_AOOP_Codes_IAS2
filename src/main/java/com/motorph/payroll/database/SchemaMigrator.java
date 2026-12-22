package com.motorph.payroll.database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Owns schema-evolution DDL that was previously embedded in
 * {@code MySQLDatabaseConnection}: attendance table constraints/columns,
 * demo seed data, and report stored procedures.
 *
 * <p>Keeping DDL here lets {@code MySQLDatabaseConnection} be a pure
 * connection provider. All statements are idempotent (IF NOT EXISTS /
 * constraint-presence checks / INSERT IGNORE) so they are safe to run on
 * every startup.
 */
public class SchemaMigrator {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SchemaMigrator.class);

    private final IDatabaseConnection databaseConnection;

    public SchemaMigrator(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public SchemaMigrator() {
        this(MySQLDatabaseConnection.getInstance());
    }

    /**
     * Ensures attendance_record has the nullable time columns, computed
     * columns, and the (emp_id, date) unique constraint the app relies on.
     * Also seeds demo attendance rows and installs report stored procedures.
     */
    public void ensureAttendanceUniqueConstraint() {
        try (Connection conn = databaseConnection.getNewConnection();
             Statement stmt = conn.createStatement()) {

            // 1. Make time columns nullable for partial (clock-in only) records
            String[] makeNullable = {
                "ALTER TABLE attendance_record MODIFY COLUMN break_out time NULL",
                "ALTER TABLE attendance_record MODIFY COLUMN break_in  time NULL",
                "ALTER TABLE attendance_record MODIFY COLUMN time_out  time NULL"
            };
            for (String sql : makeNullable) {
                try { stmt.execute(sql); } catch (Exception ignore) { log.error("[SchemaMigrator] " + ignore.getMessage()); }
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

        } catch (Exception ignored) { log.error("[SchemaMigrator] " + ignored.getMessage()); }

        // Seed sample attendance data for employee 10013; also removes any stray 11013 records
        seedSampleAttendanceDataFor10013();

        // Create report stored procedures
        createReportStoredProcedures();
    }

    /**
     * Seeds demo attendance rows for employee 10013 so the attendance view
     * has data on first run. Idempotent (INSERT IGNORE).
     */
    private void seedSampleAttendanceDataFor10013() {
        try (Connection conn = databaseConnection.getNewConnection();
             Statement stmt = conn.createStatement()) {

            // 1. Remove any stray records inserted for the wrong emp_id (11013)
            try {
                stmt.executeUpdate("DELETE FROM attendance_record WHERE emp_id = 11013");
            } catch (Exception ignored) { log.error("[SchemaMigrator] " + ignored.getMessage()); }

            // 1b. Remove the test seed that was mistakenly placed on today's date (2026-03-11).
            //     Leaving today empty lets the user actually clock in when they open attendance.
            try {
                stmt.executeUpdate(
                    "DELETE FROM attendance_record WHERE emp_id = 10013 AND date = '2026-03-11'");
            } catch (Exception ignored) { log.error("[SchemaMigrator] " + ignored.getMessage()); }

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
        } catch (Exception ignored) { log.error("[SchemaMigrator] " + ignored.getMessage()); }
    }

    /**
     * Installs the report stored procedures used by the reporting views.
     * Idempotent: each procedure is dropped and recreated.
     */
    public void createReportStoredProcedures() {
        try (Connection conn = databaseConnection.getNewConnection();
             Statement stmt = conn.createStatement()) {

            // 1. sp_get_attendance_records - aggregate attendance report
            String spAttendance = "DROP PROCEDURE IF EXISTS sp_get_attendance_records";
            try { stmt.execute(spAttendance); } catch (Exception ignore) { log.error("[SchemaMigrator] " + ignore.getMessage()); }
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
            try { stmt.execute(spTimecard); } catch (Exception ignore) { log.error("[SchemaMigrator] " + ignore.getMessage()); }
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
            try { stmt.execute(spPayroll); } catch (Exception ignore) { log.error("[SchemaMigrator] " + ignore.getMessage()); }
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
            try { stmt.execute(spPayslip); } catch (Exception ignore) { log.error("[SchemaMigrator] " + ignore.getMessage()); }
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
            try { stmt.execute(spPayslipPeriod); } catch (Exception ignore) { log.error("[SchemaMigrator] " + ignore.getMessage()); }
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
}
