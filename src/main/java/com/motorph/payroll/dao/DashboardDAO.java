package com.motorph.payroll.dao;

import com.motorph.payroll.database.MySQLDatabaseConnection;
import com.motorph.payroll.util.DeductionCalculator;
import com.motorph.payroll.service.LeaveManagementService;
import com.motorph.payroll.service.impl.PhilippineDeductionCalculator;

/**
 * Data access class responsible for all dashboard-related database queries.
 * Moved here verbatim from {@code DashboardDataService} (which is now a thin
 * delegating facade preserving its original public static API) so that the
 * "Service"-named class no longer contains any direct SQL — persistence
 * for dashboard statistics, employee management tables, leave requests,
 * payroll summaries, IT tickets, audit logs, and account management now
 * lives in this explicitly DAO-named class instead.
 */
public final class DashboardDAO {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DashboardDAO.class);

    private DashboardDAO() {}

    private static final DeductionCalculator DEDUCTION_CALC = new PhilippineDeductionCalculator();

    /**
     * Returns the count of active employees (excluding terminated/resigned/separated).
     */
    public static int getActualEmployeeCount() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return 0;
            try (java.sql.Statement _st1 = conn.createStatement();
             java.sql.ResultSet rs = _st1.executeQuery(
                "SELECT COUNT(*) FROM employee e " +
                "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                "WHERE LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%terminat%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%resign%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%separat%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%retire%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%dismiss%'")) {
            if (rs.next()) return rs.getInt(1);
        }} catch (Exception ex) {
            log.error("Error getting employee count: " + ex.getMessage());
        }
        return 0;
    }

    /**
     * Returns the count of employees on approved leave today.
     */
    public static int getEmployeesOnLeaveToday() {
        try {
            return (int) LeaveManagementService.getInstance().getEmployeesOnLeaveToday();
        } catch (Exception ex) {
            log.error("Error getting leave count: " + ex.getMessage());
            return 0;
        }
    }

    /**
     * Returns [gross, totalDeductions, net] payroll totals for the current calendar month.
     */
    public static double[] getMonthlyPayrollStats() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return new double[]{0, 0, 0};
            try (java.sql.Statement _st2 = conn.createStatement();
             java.sql.ResultSet rs = _st2.executeQuery(
                "SELECT COALESCE(SUM(p.gross_income),0) AS gross, " +
                "COALESCE(SUM(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)),0) AS deductions, " +
                "COALESCE(SUM(p.gross_income - (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))),0) AS net " +
                "FROM employee_payslip p " +
                "WHERE MONTH(p.period_start_date)=MONTH(CURDATE()) AND YEAR(p.period_start_date)=YEAR(CURDATE())")) {
            if (rs.next()) return new double[]{ rs.getDouble(1), rs.getDouble(2), rs.getDouble(3) };
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return new double[]{0, 0, 0};
    }

    /**
     * Returns [open, inProgress, resolvedToday] IT ticket counts from the database.
     */
    public static int[] getItTicketCounts() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return new int[]{0, 0, 0};
            ensureItTicketTable(conn);
            try (java.sql.Statement _st3 = conn.createStatement();
             java.sql.ResultSet rs = _st3.executeQuery(
                "SELECT SUM(status='Open') AS open_c, SUM(status='In Progress') AS inprog_c," +
                " SUM((status='Resolved' OR status='Closed') AND DATE(COALESCE(resolved_at,updated_at))=CURDATE()) AS today_c" +
                " FROM it_ticket")) {
            if (rs.next()) return new int[]{ rs.getInt(1), rs.getInt(2), rs.getInt(3) };
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return new int[]{0, 0, 0};
    }

    /**
     * Ensures the it_ticket table and required columns exist.
     */
    public static void ensureItTicketTable(java.sql.Connection conn) throws Exception {
        try (java.sql.Statement _st26 = conn.createStatement()) { _st26.executeUpdate(
            "CREATE TABLE IF NOT EXISTS it_ticket (" +
            "  ticket_id    INT AUTO_INCREMENT PRIMARY KEY," +
            "  ticket_no    VARCHAR(30)  NOT NULL UNIQUE," +
            "  emp_id       VARCHAR(20)  NOT NULL," +
            "  category     VARCHAR(60)  NOT NULL DEFAULT 'Other'," +
            "  priority     VARCHAR(20)  NOT NULL DEFAULT 'Medium'," +
            "  subject      VARCHAR(200) NOT NULL," +
            "  description  TEXT," +
            "  status       VARCHAR(20)  NOT NULL DEFAULT 'Open'," +
            "  assigned_to  VARCHAR(100)," +
            "  resolution   TEXT," +
            "  created_at   DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "  updated_at   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
            "  resolved_at  DATETIME" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }
        try { try (java.sql.Statement _st27 = conn.createStatement()) { _st27.executeUpdate(
            "ALTER TABLE it_ticket ADD COLUMN ticket_scope VARCHAR(20) NOT NULL DEFAULT 'Individual'"); }
        } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
    }

    /**
     * Returns the total number of departments from the department table.
     */
    public static int getDepartmentCount() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return 0;
            try (java.sql.Statement _st4 = conn.createStatement();
             java.sql.ResultSet rs = _st4.executeQuery("SELECT COUNT(*) FROM department")) {
            if (rs.next()) return rs.getInt(1);
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return 0;
    }

    /**
     * Returns list of department names from the department table.
     */
    public static java.util.List<String> getDepartmentNames() {
        java.util.List<String> depts = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return depts;
            try (java.sql.Statement _st5 = conn.createStatement();
             java.sql.ResultSet rs = _st5.executeQuery("SELECT department_name FROM department ORDER BY department_name")) {
            while (rs.next()) {
                depts.add(rs.getString("department_name"));
            }
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return depts;
    }

    /**
     * Returns attendance timecard data for a specific employee within a date range.
     * Each row: [empId, employeeName, position, department, periodEndDate, date, day, timeIn, breakOut, breakIn, timeOut, totalHours, remarks]
     */
    public static java.util.List<String[]> getEmployeeTimecard(String empId, java.time.LocalDate start, java.time.LocalDate end) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return rows;

            // Original inline SQL (commented out - using stored procedure instead)
            /*
            // Get employee info
            java.sql.PreparedStatement empPs = conn.prepareStatement(
                "SELECT e.emp_id, CONCAT(e.last_name,', ',e.first_name) employee_name, " +
                "COALESCE(jp.position_name,'N/A') position, COALESCE(d.department_name,'N/A') department " +
                "FROM employee e " +
                "LEFT JOIN job_position jp ON e.position_id=jp.position_id " +
                "LEFT JOIN department d ON e.department_id=d.department_id " +
                "WHERE e.emp_id=?");
            empPs.setString(1, empId);
            java.sql.ResultSet empRs = empPs.executeQuery();
            if (!empRs.next()) return rows;

            String employeeName = empRs.getString("employee_name");
            String position     = empRs.getString("position");
            String department   = empRs.getString("department");

            // Load attendance records into a map keyed by date (columns exist in schema)
            java.sql.PreparedStatement attPs = conn.prepareStatement(
                "SELECT date, time_in, break_out, break_in, time_out, late_minutes " +
                "FROM attendance_record " +
                "WHERE emp_id=? AND date>=? AND date<=? " +
                "ORDER BY date");
            attPs.setString(1, empId);
            attPs.setDate(2, java.sql.Date.valueOf(start));
            attPs.setDate(3, java.sql.Date.valueOf(end));
            java.sql.ResultSet attRs = attPs.executeQuery();
            */

            // Call stored procedure - returns employee info + attendance records
            try (java.sql.CallableStatement cs = conn.prepareCall("{CALL sp_get_employee_timecard(?, ?, ?)}")) {
            cs.setString(1, empId);
            cs.setDate(2, java.sql.Date.valueOf(start));
            cs.setDate(3, java.sql.Date.valueOf(end));
            try (java.sql.ResultSet rs = cs.executeQuery()) {

            // Extract employee info from first row
            String employeeName = null;
            String position     = null;
            String department   = null;
            java.util.Map<java.time.LocalDate, Object[]> attMap = new java.util.LinkedHashMap<>();

            while (rs.next()) {
                if (employeeName == null) {
                    employeeName = rs.getString("employee_name");
                    position     = rs.getString("position");
                    department   = rs.getString("department");
                }
                java.sql.Date dateVal = rs.getDate("date");
                if (dateVal != null) {
                    java.time.LocalDate d = dateVal.toLocalDate();
                    attMap.put(d, new Object[]{
                        rs.getTime("time_in"),
                        rs.getTime("break_out"),
                        rs.getTime("break_in"),
                        rs.getTime("time_out"),
                        rs.getInt("late_minutes")
                    });
                }
            }

            if (employeeName == null) return rows;

            java.time.format.DateTimeFormatter dayFmt  = java.time.format.DateTimeFormatter.ofPattern("EEE");
            java.time.format.DateTimeFormatter dateFmt = java.time.format.DateTimeFormatter.ofPattern("MMM dd");
            java.time.format.DateTimeFormatter timeFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm a");
            String periodEndStr = end.format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy"));

            // Iterate every day in range (include weekends/absent days)
            java.time.LocalDate current = start;
            while (!current.isAfter(end)) {
                java.time.DayOfWeek dow = current.getDayOfWeek();
                boolean isWeekend = (dow == java.time.DayOfWeek.SATURDAY || dow == java.time.DayOfWeek.SUNDAY);
                String dayStr  = current.format(dayFmt);
                String dateStr = current.format(dateFmt);

                if (isWeekend) {
                    rows.add(new String[]{
                        empId, employeeName, position, department, periodEndStr,
                        dateStr, dayStr, "-", "-", "-", "-", "0 hrs", "Weekend"
                    });
                } else {
                    Object[] rec = attMap.get(current);
                    if (rec == null) {
                        rows.add(new String[]{
                            empId, employeeName, position, department, periodEndStr,
                            dateStr, dayStr, "-", "-", "-", "-", "0 hrs", "Absent"
                        });
                    } else {
                        java.sql.Time sqlIn  = (java.sql.Time) rec[0];
                        java.sql.Time sqlBOut = (java.sql.Time) rec[1];
                        java.sql.Time sqlBIn  = (java.sql.Time) rec[2];
                        java.sql.Time sqlOut  = (java.sql.Time) rec[3];
                        int lateMin = (int) rec[4];

                        String tIn   = sqlIn   != null ? sqlIn.toLocalTime().format(timeFmt)   : "-";
                        String bOut  = sqlBOut  != null ? sqlBOut.toLocalTime().format(timeFmt)  : "-";
                        String bIn   = sqlBIn   != null ? sqlBIn.toLocalTime().format(timeFmt)   : "-";
                        String tOut  = sqlOut   != null ? sqlOut.toLocalTime().format(timeFmt)   : "-";

                        // Compute net hours: total - lunch (min 60 min deducted)
                        double netHrs = 0;
                        if (sqlIn != null && sqlOut != null) {
                            long totalMin = java.time.Duration.between(
                                sqlIn.toLocalTime(), sqlOut.toLocalTime()).toMinutes();
                            long lunchMin = 60;
                            if (sqlBOut != null && sqlBIn != null) {
                                lunchMin = java.time.Duration.between(
                                    sqlBOut.toLocalTime(), sqlBIn.toLocalTime()).toMinutes();
                                lunchMin = Math.max(lunchMin, 60);
                            }
                            netHrs = Math.max(0.0, (totalMin - lunchMin) / 60.0);
                        }
                        String totalHours = sqlIn != null ? String.format("%.1f hrs", netHrs) : "0 hrs";
                        String remarks    = lateMin > 0 ? "Late (" + lateMin + " min)" : "Present";

                        rows.add(new String[]{
                            empId, employeeName, position, department, periodEndStr,
                            dateStr, dayStr, tIn, bOut, bIn, tOut, totalHours, remarks
                        });
                    }
                }
                current = current.plusDays(1);
            }
        }}} catch (Exception ex) {
            log.error("Error loading employee timecard: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns count of employees who have clocked in today.
     */
    public static int getEmployeesPresentToday() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return 0;
            try (java.sql.Statement _st6 = conn.createStatement();
             java.sql.ResultSet rs = _st6.executeQuery(
                "SELECT COUNT(DISTINCT emp_id) FROM attendance_record WHERE date = CURDATE()")) {
            if (rs.next()) return rs.getInt(1);
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return 0;
    }

    /**
     * Returns count of employees who clocked in late today (late_minutes > 0).
     */
    public static int getEmployeesLateToday() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return 0;
            try (java.sql.Statement _st7 = conn.createStatement();
             java.sql.ResultSet rs = _st7.executeQuery(
                "SELECT COUNT(DISTINCT emp_id) FROM attendance_record WHERE date = CURDATE() AND late_minutes > 0")) {
            if (rs.next()) return rs.getInt(1);
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return 0;
    }

    /**
     * Returns count of leave requests with status = 'Pending'.
     */
    public static int getPendingLeaveCount() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return 0;
            try (java.sql.Statement _st8 = conn.createStatement();
             java.sql.ResultSet rs = _st8.executeQuery(
                "SELECT COUNT(*) FROM leave_request WHERE status = 'Pending'")) {
            if (rs.next()) return rs.getInt(1);
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
        return 0;
    }

    /**
     * Returns HR/Management stat card values in a single database connection.
     * Returns int[]{totalEmployees, onLeaveToday, presentToday, lateToday, pendingLeave}.
     */
    public static int[] getBatchedHRStats() {
        int[] result = new int[5];
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return result;
            try (java.sql.Statement _st9 = conn.createStatement();
             java.sql.ResultSet r1 = _st9.executeQuery(
                "SELECT COUNT(*) FROM employee e " +
                "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                "WHERE LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%terminat%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%resign%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%separat%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%retire%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%dismiss%'")) {
            if (r1.next()) result[0] = r1.getInt(1);

            try (java.sql.Statement _st10 = conn.createStatement();
             java.sql.ResultSet r2 = _st10.executeQuery(
                "SELECT COUNT(*) FROM leave_request " +
                "WHERE status='Approved' AND start_date<=CURDATE() AND end_date>=CURDATE()")) {
            if (r2.next()) result[1] = r2.getInt(1);

            try (java.sql.Statement _st11 = conn.createStatement();
             java.sql.ResultSet r3 = _st11.executeQuery(
                "SELECT COUNT(DISTINCT emp_id) FROM attendance_record WHERE date=CURDATE()")) {
            if (r3.next()) result[2] = r3.getInt(1);

            try (java.sql.Statement _st12 = conn.createStatement();
             java.sql.ResultSet r4 = _st12.executeQuery(
                "SELECT COUNT(DISTINCT emp_id) FROM attendance_record WHERE date=CURDATE() AND late_minutes>0")) {
            if (r4.next()) result[3] = r4.getInt(1);

            try (java.sql.Statement _st13 = conn.createStatement();
             java.sql.ResultSet r5 = _st13.executeQuery(
                "SELECT COUNT(*) FROM leave_request WHERE status='Pending'")) {
            if (r5.next()) result[4] = r5.getInt(1);
        }}}}}} catch (Exception e) {
            log.error("[DashboardDataService] getBatchedHRStats: " + e.getMessage());
        }
        return result;
    }

    /**
     * Returns all four admin stat card values in a single database connection.
     * Avoids opening 4 separate connections on every 30-second refresh.
     * Returns int[]{totalEmployees, onLeaveToday, openTickets, deptCount}.
     */
    public static int[] getBatchedAdminStats() {
        int[] result = new int[4];
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return result;
            try (java.sql.Statement _st14 = conn.createStatement();
             java.sql.ResultSet r1 = _st14.executeQuery(
                "SELECT COUNT(*) FROM employee e " +
                "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                "WHERE LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%terminat%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%resign%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%separat%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%retire%' " +
                "  AND LOWER(COALESCE(es.status_name,'active')) NOT LIKE '%dismiss%'")) {
            if (r1.next()) result[0] = r1.getInt(1);

            try (java.sql.Statement _st15 = conn.createStatement();
             java.sql.ResultSet r2 = _st15.executeQuery(
                "SELECT COUNT(*) FROM leave_request " +
                "WHERE status='Approved' AND start_date<=CURDATE() AND end_date>=CURDATE()")) {
            if (r2.next()) result[1] = r2.getInt(1);

            try {
                ensureItTicketTable(conn);
                try (java.sql.Statement _st16 = conn.createStatement();
             java.sql.ResultSet r3 = _st16.executeQuery(
                    "SELECT COALESCE(SUM(status='Open'),0) FROM it_ticket")) {
                if (r3.next()) result[2] = r3.getInt(1);
            }} catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }

            try (java.sql.Statement _st17 = conn.createStatement();
             java.sql.ResultSet r4 = _st17.executeQuery(
                "SELECT COUNT(*) FROM department")) {
            if (r4.next()) result[3] = r4.getInt(1);
        }}}} catch (Exception e) {
            log.error("[DashboardDataService] getBatchedAdminStats: " + e.getMessage());
        }
        return result;
    }

    /**
     * Ensures the leave_request table exists with all required columns.
     */
    public static void ensureLeaveRequestSchema(java.sql.Connection conn) throws Exception {
        try (java.sql.Statement _st28 = conn.createStatement()) { _st28.executeUpdate(
            "CREATE TABLE IF NOT EXISTS leave_request (" +
            "  request_id INT AUTO_INCREMENT PRIMARY KEY, emp_id INT NOT NULL," +
            "  leave_type_id INT NOT NULL," +
            "  start_date DATE NOT NULL, end_date DATE NOT NULL," +
            "  days_requested INT NOT NULL, reason TEXT, attachment VARCHAR(500)," +
            "  status ENUM('Sent','Received','Approved','Rejected','Cancelled') NOT NULL DEFAULT 'Sent'," +
            "  submitted_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "  reviewed_at DATETIME, reviewed_by VARCHAR(100)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }
    }
    

    /**
     * Inserts one row into system_audit_log (non-blocking; caller should run in a background thread).
     */
    public static void logAuditEntry(java.sql.Connection conn, String empId, String empName, String action) throws Exception {
        ensureSystemAuditLogTable(conn);
        try (java.sql.PreparedStatement ps = conn.prepareStatement(
            "INSERT INTO system_audit_log (emp_id, action) VALUES (?, ?)")) {
        ps.setString(1, empId);
        ps.setString(2, action);
        ps.executeUpdate();
    }}

    /**
     * Inserts one row into leave_audit_log after a status change (best-effort).
     */
    public static void logLeaveAuditEntry(int requestId, String performedBy, String oldStatus, String newStatus) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO leave_audit_log (request_id, action, performed_by, old_status, new_status, notes) " +
                "VALUES (?, ?, ?, ?, ?, 'Employee cancelled leave request')")) {
            ps.setInt(1, requestId);
            ps.setString(2, newStatus.toUpperCase());
            ps.setString(3, performedBy);
            ps.setString(4, oldStatus);
            ps.setString(5, newStatus);
            ps.executeUpdate();
        }} catch (Exception ignored) {
            log.error("Ignored exception: " + ignored.getMessage());
        }
    }

    /**
     * Returns the employee's leave history as raw rows for table display.
     * Each row: [request_id, leave_type, start_date, end_date, days_requested, reason, attachment, status, submitted_at]
     */
    public static java.util.List<String[]> getEmployeeLeaveHistory(String empId) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureLeaveRequestSchema(conn);
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT request_id,leave_type,start_date,end_date,days_requested,reason," +
                "IFNULL(attachment,'\u2014') AS attachment,status,submitted_at " +
                "FROM leave_request WHERE emp_id=? ORDER BY submitted_at DESC")) {
            ps.setInt(1, Integer.parseInt(empId));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                    String.valueOf(rs.getInt("request_id")),
                    rs.getString("leave_type"),
                    String.valueOf(rs.getDate("start_date")),
                    String.valueOf(rs.getDate("end_date")),
                    String.valueOf(rs.getInt("days_requested")),
                    rs.getString("reason") != null ? rs.getString("reason") : "",
                    rs.getString("attachment") != null ? rs.getString("attachment") : "\u2014",
                    rs.getString("status"),
                    String.valueOf(rs.getTimestamp("submitted_at"))
                });
            }
        }}} catch (Exception ex) {
            log.error("Error loading leave history: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns [statusText, colorHex] for the employee's most recent leave request.
     */
    public static String[] getLatestLeaveStatus(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT status FROM leave_request WHERE emp_id=? ORDER BY submitted_at DESC LIMIT 1")) {
            ps.setInt(1, Integer.parseInt(empId));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                switch (rs.getString("status")) {
                    case "Sent":      return new String[]{"Sent",      "#64748b"};
                    case "Received":  return new String[]{"Received",  "#3b82f6"};
                    case "Approved":  return new String[]{"Approved",  "#16a34a"};
                    case "Rejected":  return new String[]{"Rejected",  "#dc2626"};
                    case "Cancelled": return new String[]{"Cancelled", "#6b7280"};
                    default: break;
                }
            }
        }}} catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
        return new String[]{"No Request", "#94a3b8"};
    }

    /**
     * Returns sorted department names from the department table.
     */
    public static java.util.List<String> getDepartmentList() {
        java.util.List<String> depts = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st18 = conn.createStatement();
             java.sql.ResultSet rs = _st18.executeQuery(
                "SELECT DISTINCT department_name FROM department ORDER BY department_name")) {
            while (rs.next()) depts.add(rs.getString("department_name"));
        }} catch (Exception ex) {
            log.error("Error loading departments: " + ex.getMessage());
        }
        return depts;
    }

    /**
     * Returns all attendance records joined with employee/department info for the HR attendance view.
     * Each row: [emp_id, emp_name, department, date, time_in, time_out, net_hrs, supervisor, status]
     */
    public static java.util.List<String[]> getAttendanceRecords() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            // Original inline SQL (commented out - using stored procedure instead)
            /*
            java.sql.ResultSet rs = conn.createStatement().executeQuery(
                "SELECT a.emp_id, CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                "COALESCE(d.department_name,'Unassigned') AS department, " +
                "a.date AS attendance_date, a.time_in, a.time_out, " +
                "IFNULL(ROUND(TIME_TO_SEC(TIMEDIFF(a.time_out,a.time_in))/3600 - 1, 2), 0) AS net_hrs, " +
                "COALESCE(CONCAT(sup.first_name,' ',sup.last_name),'N/A') AS supervisor_name, " +
                "CASE WHEN a.time_in IS NULL THEN 'Absent' " +
                "     WHEN a.time_in <= '08:10:00' THEN 'Present' ELSE 'Late' END AS status " +
                "FROM attendance_record a " +
                "JOIN employee e ON a.emp_id = e.emp_id " +
                "LEFT JOIN department d ON e.department_id = d.department_id " +
                "LEFT JOIN employee sup ON e.supervisor_id = sup.emp_id " +
                "ORDER BY a.date DESC, e.last_name");
            */
            // Call stored procedure
            try (java.sql.CallableStatement cs = conn.prepareCall("{CALL sp_get_attendance_records()}");
             java.sql.ResultSet rs = cs.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                    String.valueOf(rs.getInt("emp_id")),
                    rs.getString("emp_name"),
                    rs.getString("department"),
                    String.valueOf(rs.getDate("attendance_date")),
                    rs.getString("time_in")  != null ? rs.getString("time_in").substring(0, 5)  : "\u2014",
                    rs.getString("time_out") != null ? rs.getString("time_out").substring(0, 5) : "\u2014",
                    String.valueOf(rs.getDouble("net_hrs")),
                    rs.getString("supervisor_name"),
                    rs.getString("status")
                });
            }
        }} catch (Exception ex) {
            log.error("Error loading attendance: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns all leave requests, optionally filtered by status ("All" returns everything).
     * Each row: [emp_id, emp_name, leave_type, start_date, end_date, days_requested, reason,
     *            status, sub_date, sub_time, attachment, request_id]  (13 columns, index 0-12)
     * request_id is repeated at index 13 for legacy callers.
     */
    public static java.util.List<String[]> getAllLeaveRequests(String filter) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try { try (java.sql.Statement _st29 = conn.createStatement()) { _st29.executeUpdate(
                "ALTER TABLE leave_request MODIFY COLUMN status " +
                "ENUM('Sent','Received','Approved','Rejected','Cancelled') NOT NULL DEFAULT 'Sent'"); }
            } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
            String base =
                "SELECT lr.emp_id, CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                "lt.leave_name AS leave_type, lr.start_date, lr.end_date, " +
                "lr.days_requested, lr.reason, lr.status, " +
                "DATE_FORMAT(lr.submitted_at,'%Y-%m-%d') AS sub_date, " +
                "DATE_FORMAT(lr.submitted_at,'%H:%i:%S') AS sub_time, " +
                "lr.attachment, lr.request_id " +
                "FROM leave_request lr " +
                "LEFT JOIN leave_types lt ON lr.leave_type_id = lt.leave_type_id " +
                "LEFT JOIN employee e ON lr.emp_id = e.emp_id";
            String sql = "All".equals(filter)
                ? base + " ORDER BY lr.submitted_at DESC"
                : base + " WHERE lr.status=? ORDER BY lr.submitted_at DESC";
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!"All".equals(filter)) ps.setString(1, filter);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String reqId = String.valueOf(rs.getInt("request_id"));
                String empName = rs.getString("emp_name") != null ? rs.getString("emp_name") : "Unknown";
                rows.add(new String[]{
                    String.valueOf(rs.getInt("emp_id")),
                    empName,
                    rs.getString("leave_type") != null ? rs.getString("leave_type") : "Unknown",
                    String.valueOf(rs.getDate("start_date")),
                    String.valueOf(rs.getDate("end_date")),
                    String.valueOf(rs.getInt("days_requested")),
                    rs.getString("reason") != null ? rs.getString("reason") : "",
                    rs.getString("status"),
                    rs.getString("sub_date"),
                    rs.getString("sub_time"),
                    rs.getString("attachment") != null ? rs.getString("attachment") : "",
                    reqId,
                    empName,
                    reqId
                });
            }
        }}} catch (Exception ex) {
            log.error("Error loading leave requests: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Batch-updates leave request statuses and adjusts employee_leave_balances when approving.
     * Returns true if the update succeeded.
     *
     * @param actionable list of leave-request rows (index 0=emp_id, 5=days_requested, 2=leave_type, 13=request_id)
     * @param newStatus  target status string (e.g. "Approved", "Rejected", "Received")
     * @param reviewedBy name of the reviewing user
     */
    public static boolean updateLeaveStatuses(java.util.List<String[]> actionable, String newStatus, String reviewedBy) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE leave_request SET status=?, reviewed_at=NOW(), reviewed_by=? WHERE request_id=? AND status != 'Cancelled'")) {
            for (String[] row : actionable) {
                ps.setString(1, newStatus);
                ps.setString(2, reviewedBy);
                ps.setInt(3, Integer.parseInt(row[13]));
                ps.addBatch();
            }
            ps.executeBatch();
            if ("Approved".equals(newStatus)) {
                try (java.sql.PreparedStatement deductPs = conn.prepareStatement(
                    "UPDATE employee_leave_balances elb " +
                    "JOIN leave_types lt ON elb.leave_type_id = lt.leave_type_id " +
                    "SET elb.days_used = elb.days_used + ?, elb.updated_at = NOW() " +
                    "WHERE elb.emp_id = ? AND lt.leave_code = ? AND elb.year_allocated = YEAR(CURDATE())")) {
                for (String[] row : actionable) {
                    String leaveType = row[2];
                    String leaveCode = null;
                    if (leaveType.equals("Sick Leave")      || leaveType.equals("SL")) leaveCode = "SL";
                    else if (leaveType.equals("Vacation Leave") || leaveType.equals("VL")) leaveCode = "VL";
                    else if (leaveType.equals("Emergency Leave")|| leaveType.equals("EL")) leaveCode = "EL";
                    if (leaveCode != null) {
                        deductPs.setDouble(1, Double.parseDouble(row[5]));
                        deductPs.setInt(2, Integer.parseInt(row[0]));
                        deductPs.setString(3, leaveCode);
                        deductPs.addBatch();
                    }
                }
                deductPs.executeBatch();
            }}
            // If rejecting a previously-Approved leave, restore the deducted days back to the balance
            if ("Rejected".equals(newStatus)) {
                try (java.sql.PreparedStatement restorePs = conn.prepareStatement(
                    "UPDATE employee_leave_balances elb " +
                    "JOIN leave_types lt ON elb.leave_type_id = lt.leave_type_id " +
                    "SET elb.days_used = GREATEST(0, elb.days_used - ?), elb.updated_at = NOW() " +
                    "WHERE elb.emp_id = ? AND lt.leave_code = ? AND elb.year_allocated = YEAR(CURDATE())")) {
                for (String[] row : actionable) {
                    if (!"Approved".equals(row[12])) continue; // only refund if it was previously Approved
                    String leaveType = row[2];
                    String leaveCode = null;
                    if (leaveType.equals("Sick Leave")      || leaveType.equals("SL")) leaveCode = "SL";
                    else if (leaveType.equals("Vacation Leave") || leaveType.equals("VL")) leaveCode = "VL";
                    else if (leaveType.equals("Emergency Leave")|| leaveType.equals("EL")) leaveCode = "EL";
                    if (leaveCode != null) {
                        restorePs.setDouble(1, Double.parseDouble(row[5]));
                        restorePs.setInt(2, Integer.parseInt(row[0]));
                        restorePs.setString(3, leaveCode);
                        restorePs.addBatch();
                    }
                }
                restorePs.executeBatch();
            }}
            return true;
        }} catch (Exception ex) {
            log.error("Error updating leave statuses: " + ex.getMessage());
            return false;
        }
    }

    // Employee management data methods

    /**
     * Returns all employees for the HR management table.
     * Each row: [empId, fullName, position, department, status, supervisor, hireDate, maritalStatus].
     */
    public static java.util.List<String[]> getAllEmployeesForManagement() {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT e.emp_id, e.first_name, e.last_name, " +
                "jp.position_name, d.department_name, es.status_name, " +
                "CONCAT(sup.first_name,' ',sup.last_name) AS supervisor_name, " +
                "e.hire_date, e.marital_status " +
                "FROM employee e " +
                "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                "LEFT JOIN department d ON e.department_id = d.department_id " +
                "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                "LEFT JOIN employee sup ON e.supervisor_id = sup.emp_id " +
                "ORDER BY e.last_name");
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String fullName = rs.getString("first_name") + " " + rs.getString("last_name");
                String hireDate = rs.getDate("hire_date") != null
                    ? rs.getDate("hire_date").toLocalDate()
                        .format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")) : "";
                list.add(new String[]{
                    String.valueOf(rs.getInt("emp_id")), fullName,
                    rs.getString("position_name")   != null ? rs.getString("position_name")   : "",
                    rs.getString("department_name") != null ? rs.getString("department_name") : "",
                    rs.getString("status_name")     != null ? rs.getString("status_name")     : "",
                    rs.getString("supervisor_name") != null ? rs.getString("supervisor_name") : "",
                    hireDate,
                    rs.getString("marital_status")  != null ? rs.getString("marital_status")  : ""
                });
            }
        }} catch (Exception ex) {
            log.error("Error loading employees: " + ex.getMessage());
        }
        return list;
    }

    /**
     * Deletes a batch of employees by emp_id (cascading child tables).
     * Returns null on full success, or an error-detail string on partial/full failure.
     */
    public static String deleteEmployees(java.util.List<String> empIds) {
        int deleted = 0, failed = 0;
        StringBuilder errors = new StringBuilder();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            conn.setAutoCommit(false);
            for (String empId : empIds) {
                try {
                    for (String fkSql : new String[]{
                        "UPDATE employee SET supervisor_id = NULL WHERE supervisor_id = ?",
                        "UPDATE leave_request SET reviewed_by = NULL WHERE reviewed_by = ?"}) {
                        try {
                            try (java.sql.PreparedStatement ps = conn.prepareStatement(fkSql)) {
                            ps.setString(1, empId); ps.executeUpdate(); ps.close();
                        }} catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
                    }
                    for (String delSql : new String[]{
                        "DELETE FROM attendance WHERE emp_id = ?",
                        "DELETE FROM attendance_record WHERE emp_id = ?",
                        "DELETE FROM government_id WHERE emp_id = ?",
                        "DELETE FROM compensation_package WHERE emp_id = ?",
                        "DELETE FROM employee_address WHERE emp_id = ?",
                        "DELETE FROM employee WHERE emp_id = ?"}) {
                        try (java.sql.PreparedStatement ps = conn.prepareStatement(delSql)) {
                        ps.setString(1, empId); ps.executeUpdate(); ps.close();
                    }}
                    deleted++;
                } catch (Exception ex) {
                    failed++;
                    errors.append("Failed emp ").append(empId).append(": ").append(ex.getMessage()).append("\n");
                }
            }
            if (failed == 0) { conn.commit(); return null; }
            else { conn.rollback(); return "Failed " + failed + " employee(s):\n" + errors; }
        } catch (Exception ex) {
            return "Database error: " + ex.getMessage();
        }
    }

    /**
     * Returns all supervisor-eligible employees grouped info.
     * Each row: [empId, fullName, departmentName].
     */
    public static java.util.List<String[]> getSupervisors() {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT DISTINCT s.emp_id, s.first_name, s.last_name, d.department_name " +
                "FROM employee e " +
                "JOIN employee s ON e.supervisor_id = s.emp_id " +
                "LEFT JOIN department d ON s.department_id = d.department_id " +
                "ORDER BY d.department_name, s.last_name");
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new String[]{
                    String.valueOf(rs.getInt("emp_id")),
                    rs.getString("first_name") + " " + rs.getString("last_name"),
                    rs.getString("department_name") != null ? rs.getString("department_name") : ""
                });
            }
        }} catch (Exception ex) {
            log.error("Error loading supervisors: " + ex.getMessage());
        }
        return list;
    }

    /**
     * Returns supervisor-eligible employees for a specific department.
     * Each row: [empId, fullName].
     */
    public static java.util.List<String[]> getSupervisorsByDept(String dept) {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT DISTINCT s.emp_id, s.first_name, s.last_name " +
                "FROM employee s " +
                "LEFT JOIN job_position jp ON s.position_id = jp.position_id " +
                "LEFT JOIN department d ON s.department_id = d.department_id " +
                "WHERE (d.department_name = ? AND jp.position_name NOT LIKE '%Rank and File%') " +
                "   OR s.emp_id IN (" +
                "       SELECT DISTINCT e2.supervisor_id FROM employee e2 " +
                "       LEFT JOIN department d2 ON e2.department_id = d2.department_id " +
                "       WHERE d2.department_name = ? AND e2.supervisor_id IS NOT NULL" +
                "   ) " +
                "ORDER BY s.last_name")) {
            ps.setString(1, dept);
            ps.setString(2, dept);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new String[]{
                    String.valueOf(rs.getInt("emp_id")),
                    rs.getString("first_name") + " " + rs.getString("last_name")
                });
            }
        }}} catch (Exception ex) {
            log.error("Error loading supervisors for dept: " + ex.getMessage());
        }
        return list;
    }

    /** Fixes legacy "Rank File" position name to "Rank and File" if present. */
    public static void fixPositionNameRankFile() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st30 = conn.createStatement()) { _st30.executeUpdate(
                "UPDATE job_position SET position_name='Rank and File' WHERE position_name='Rank File'"); }
        } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
    }

    /** Returns the next available employee ID (max existing + 1). */
    public static int generateNextEmployeeId() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st901 = conn.createStatement();
             java.sql.ResultSet rs = _st901.executeQuery("SELECT COALESCE(MAX(emp_id),10000)+1 AS next_id FROM employee")) {
            if (rs.next()) return rs.getInt("next_id");
        }} catch (Exception ex) {
            log.error("Error generating employee ID: " + ex.getMessage());
        }
        return 10001;
    }

    /**
     * Saves the profile changes (phone + address street) for the given employee.
     */
    public static boolean saveProfileChanges(String empId, String phone, String streetName) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            conn.setAutoCommit(false);
            if (phone != null) {
                try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "UPDATE employee SET phone_number=? WHERE emp_id=?")) {
                ps.setString(1, phone); ps.setString(2, empId); ps.executeUpdate(); ps.close();
            }}
            if (streetName != null) {
                try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "UPDATE employee_address ea JOIN address a ON ea.add_id=a.add_id " +
                    "SET a.street_name=? WHERE ea.emp_id=?")) {
                ps.setString(1, streetName); ps.setString(2, empId); ps.executeUpdate(); ps.close();
            }}
            conn.commit();
            return true;
        } catch (Exception ex) {
            log.error("Error saving profile: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Inserts a new employee with all related records (address, compensation, govt IDs).
     * Returns the new emp_id, or -1 on failure.
     */
    public static int saveNewEmployee(java.util.Map<String, Object> d) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            // Fix legacy "Rank File" position name mismatch
            try { try (java.sql.Statement _st31 = conn.createStatement()) { _st31.executeUpdate(
                "UPDATE job_position SET position_name='Rank and File' WHERE position_name='Rank File'"); }
            } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }

            int empId = (int) d.get("empId");
            int deptId     = lookupId(conn, "SELECT department_id FROM department WHERE department_name=?",   (String) d.get("department"));
            int positionId = lookupPositionId(conn, (String) d.get("position"));
            int statusId   = lookupId(conn, "SELECT status_id FROM employment_status WHERE status_name=?",    (String) d.get("status"));

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO employee (emp_id,first_name,last_name,birthday,phone_number,email," +
                "hire_date,position_id,department_id,status_id,gender,marital_status,supervisor_id) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            ps.setInt(1, empId);
            ps.setString(2, (String) d.get("firstName")); ps.setString(3, (String) d.get("lastName"));
            setNullableString(ps, 4, (String) d.get("birthday"));
            ps.setString(5, (String) d.get("phone")); ps.setString(6, (String) d.get("email"));
            ps.setString(7, d.get("hireDate") != null ? (String) d.get("hireDate") : java.time.LocalDate.now().toString());
            ps.setInt(8, positionId); ps.setInt(9, deptId); ps.setInt(10, statusId);
            setNullableString(ps, 11, (String) d.get("gender"));
            setNullableString(ps, 12, (String) d.get("maritalStatus"));
            Integer supId = (Integer) d.get("supervisorId");
            if (supId != null) ps.setInt(13, supId); else ps.setNull(13, java.sql.Types.INTEGER);
            ps.executeUpdate(); ps.close();

            try (java.sql.PreparedStatement addrPs = conn.prepareStatement(
                "INSERT INTO address (room_number,floor_number,building_name,street_number,street_name," +
                "barangay_name,city,province,post_code) VALUES (?,?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            addrPs.setString(1, strOr(d,"roomNumber")); addrPs.setString(2, strOr(d,"floorNumber"));
            addrPs.setString(3, strOr(d,"buildingName")); addrPs.setString(4, strOr(d,"streetNum"));
            addrPs.setString(5, strOr(d,"streetName"));  addrPs.setString(6, strOr(d,"barangay"));
            addrPs.setString(7, strOr(d,"city")); addrPs.setString(8, strOr(d,"province"));
            addrPs.setString(9, strOr(d,"postalCode")); addrPs.executeUpdate();
            java.sql.ResultSet keys = addrPs.getGeneratedKeys();
            if (keys.next()) {
                int addrId = keys.getInt(1);
                try (java.sql.PreparedStatement linkPs = conn.prepareStatement(
                    "INSERT INTO employee_address (emp_id,add_id) VALUES (?,?)")) {
                linkPs.setInt(1, empId); linkPs.setInt(2, addrId); linkPs.executeUpdate(); linkPs.close();
            }}
            addrPs.close();

            try (java.sql.PreparedStatement compPs = conn.prepareStatement(
                "INSERT INTO compensation_package (emp_id,basic_salary,rice_subsidy,phone_allowance,clothing_allowance) VALUES (?,?,?,?,?)")) {
            compPs.setInt(1, empId); compPs.setDouble(2, dblOr(d,"basicSalary"));
            compPs.setDouble(3, dblOr(d,"riceSubsidy")); compPs.setDouble(4, dblOr(d,"phoneAllowance"));
            compPs.setDouble(5, dblOr(d,"clothingAllowance")); compPs.executeUpdate(); compPs.close();

            try (java.sql.PreparedStatement govPs = conn.prepareStatement(
                "INSERT INTO government_id (emp_id,sss_number,philhealth_number,pagibig_number,tin_number) VALUES (?,?,?,?,?)")) {
            govPs.setInt(1, empId);
            setNullableString(govPs, 2, (String) d.get("sss"));
            setNullableString(govPs, 3, (String) d.get("philhealth"));
            setNullableString(govPs, 4, (String) d.get("pagibig"));
            setNullableString(govPs, 5, (String) d.get("tin"));
            govPs.executeUpdate(); govPs.close();
            return empId;
        }}}}} catch (Exception ex) {
            log.error("Error saving new employee: " + ex.getMessage());
            return -1;
        }
    }

    /**
     * Updates an existing employee and all related records.
     * Throws RuntimeException on failure so the caller can show the error.
     */
    public static void updateEmployee(String employeeId, java.util.Map<String, Object> d) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            conn.setAutoCommit(false);
            int empIdInt   = Integer.parseInt(employeeId);
            int deptId     = lookupId(conn, "SELECT department_id FROM department WHERE department_name=?",   (String) d.get("department"));
            int positionId = lookupPositionId(conn, (String) d.get("position"));
            int statusId   = lookupId(conn, "SELECT status_id FROM employment_status WHERE status_name=?",    (String) d.get("status"));
            Integer supId  = (Integer) d.get("supervisorId");

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE employee SET first_name=?,last_name=?,birthday=?,phone_number=?,email=?," +
                "gender=?,position_id=?,department_id=?,status_id=?,supervisor_id=? WHERE emp_id=?")) {
            ps.setString(1, (String) d.get("firstName")); ps.setString(2, (String) d.get("lastName"));
            setNullableString(ps, 3, (String) d.get("birthday"));
            ps.setString(4, (String) d.get("phone")); ps.setString(5, (String) d.get("email"));
            setNullableString(ps, 6, (String) d.get("gender"));
            ps.setInt(7, positionId); ps.setInt(8, deptId); ps.setInt(9, statusId);
            if (supId != null) ps.setInt(10, supId); else ps.setNull(10, java.sql.Types.INTEGER);
            ps.setInt(11, empIdInt); ps.executeUpdate(); ps.close();

            try (java.sql.PreparedStatement compPs = conn.prepareStatement(
                "INSERT INTO compensation_package (emp_id,basic_salary,rice_subsidy,phone_allowance,clothing_allowance) " +
                "VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE basic_salary=VALUES(basic_salary)," +
                "rice_subsidy=VALUES(rice_subsidy),phone_allowance=VALUES(phone_allowance),clothing_allowance=VALUES(clothing_allowance)")) {
            compPs.setInt(1, empIdInt); compPs.setDouble(2, dblOr(d,"basicSalary"));
            compPs.setDouble(3, dblOr(d,"riceSubsidy")); compPs.setDouble(4, dblOr(d,"phoneAllowance"));
            compPs.setDouble(5, dblOr(d,"clothingAllowance")); compPs.executeUpdate(); compPs.close();

            try (java.sql.PreparedStatement addrPs = conn.prepareStatement(
                "SELECT add_id FROM employee_address WHERE emp_id=?")) {
            addrPs.setInt(1, empIdInt);
            try (java.sql.ResultSet addrRs = addrPs.executeQuery()) {
            if (addrRs.next()) {
                int addrId = addrRs.getInt(1); addrRs.close();
                try (java.sql.PreparedStatement updAddr = conn.prepareStatement(
                    "UPDATE address SET street_number=?,street_name=?,room_number=?,floor_number=?," +
                    "building_name=?,barangay_name=?,city=?,province=?,post_code=? WHERE add_id=?")) {
                updAddr.setString(1, strOr(d,"streetNum")); updAddr.setString(2, strOr(d,"streetName"));
                updAddr.setString(3, strOr(d,"roomNumber")); updAddr.setString(4, strOr(d,"floorNumber"));
                updAddr.setString(5, strOr(d,"buildingName")); updAddr.setString(6, strOr(d,"barangay"));
                updAddr.setString(7, strOr(d,"city")); updAddr.setString(8, strOr(d,"province"));
                updAddr.setString(9, strOr(d,"postalCode")); updAddr.setInt(10, addrId);
                updAddr.executeUpdate(); updAddr.close();
            }} else {
                addrRs.close();
                try (java.sql.PreparedStatement insAddr = conn.prepareStatement(
                    "INSERT INTO address (room_number,floor_number,building_name,street_number,street_name," +
                    "barangay_name,city,province,post_code) VALUES (?,?,?,?,?,?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                insAddr.setString(1,strOr(d,"roomNumber")); insAddr.setString(2,strOr(d,"floorNumber"));
                insAddr.setString(3,strOr(d,"buildingName")); insAddr.setString(4,strOr(d,"streetNum"));
                insAddr.setString(5,strOr(d,"streetName")); insAddr.setString(6,strOr(d,"barangay"));
                insAddr.setString(7,strOr(d,"city")); insAddr.setString(8,strOr(d,"province"));
                insAddr.setString(9,strOr(d,"postalCode")); insAddr.executeUpdate();
                java.sql.ResultSet nk = insAddr.getGeneratedKeys();
                if (nk.next()) {
                    try (java.sql.PreparedStatement lk = conn.prepareStatement(
                        "INSERT INTO employee_address (emp_id,add_id) VALUES (?,?)")) {
                    lk.setInt(1,empIdInt); lk.setInt(2,nk.getInt(1)); lk.executeUpdate(); lk.close();
                }}
                insAddr.close();
            }}

            try (java.sql.PreparedStatement govPs = conn.prepareStatement(
                "SELECT emp_id FROM government_id WHERE emp_id=?")) {
            govPs.setInt(1, empIdInt);
            try (java.sql.ResultSet govRs = govPs.executeQuery()) {
            if (govRs.next()) {
                govRs.close();
                try (java.sql.PreparedStatement gPs = conn.prepareStatement(
                    "UPDATE government_id SET sss_number=?,philhealth_number=?,pagibig_number=?,tin_number=? WHERE emp_id=?")) {
                setNullableString(gPs,1,(String)d.get("sss")); setNullableString(gPs,2,(String)d.get("philhealth"));
                setNullableString(gPs,3,(String)d.get("pagibig")); setNullableString(gPs,4,(String)d.get("tin"));
                gPs.setInt(5,empIdInt); gPs.executeUpdate(); gPs.close();
            }} else {
                govRs.close();
                try (java.sql.PreparedStatement gPs = conn.prepareStatement(
                    "INSERT INTO government_id (emp_id,sss_number,philhealth_number,pagibig_number,tin_number) VALUES (?,?,?,?,?)")) {
                gPs.setInt(1,empIdInt);
                setNullableString(gPs,2,(String)d.get("sss")); setNullableString(gPs,3,(String)d.get("philhealth"));
                setNullableString(gPs,4,(String)d.get("pagibig")); setNullableString(gPs,5,(String)d.get("tin"));
                gPs.executeUpdate(); gPs.close();
            }}
            conn.commit();
        }}}}}}} catch (Exception ex) {
            throw new RuntimeException("Could not save employee: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns all available data for an employee (for populating the update dialog).
     * Keys match field names used by openUpdateEmployeeDialog.
     */
    public static java.util.Map<String, String> getEmployeeFormDetails(String empId) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT e.*,jp.position_name,d.department_name,es.status_name," +
                "cp.basic_salary,cp.rice_subsidy,cp.phone_allowance,cp.clothing_allowance," +
                "gov.sss_number,gov.philhealth_number,gov.pagibig_number,gov.tin_number," +
                "sup.first_name sup_first,sup.last_name sup_last,e.supervisor_id," +
                "addr.street_number,addr.street_name,addr.room_number,addr.floor_number," +
                "addr.building_name,addr.barangay_name,addr.city,addr.province,addr.post_code " +
                "FROM employee e " +
                "LEFT JOIN job_position jp ON e.position_id=jp.position_id " +
                "LEFT JOIN department d ON e.department_id=d.department_id " +
                "LEFT JOIN employment_status es ON e.status_id=es.status_id " +
                "LEFT JOIN compensation_package cp ON e.emp_id=cp.emp_id " +
                "LEFT JOIN government_id gov ON e.emp_id=gov.emp_id " +
                "LEFT JOIN employee sup ON e.supervisor_id=sup.emp_id " +
                "LEFT JOIN employee_address ea ON e.emp_id=ea.emp_id " +
                "LEFT JOIN address addr ON ea.add_id=addr.add_id " +
                "WHERE e.emp_id=?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                m.put("firstName",    s(rs,"first_name"));   m.put("lastName",    s(rs,"last_name"));
                m.put("phone",        s(rs,"phone_number")); m.put("email",       s(rs,"email"));
                m.put("birthday",     s(rs,"birthday"));     m.put("gender",      s(rs,"gender"));
                m.put("position",     s(rs,"position_name"));m.put("department",  s(rs,"department_name"));
                m.put("status",       s(rs,"status_name"));
                m.put("supervisorId", rs.getString("supervisor_id"));
                m.put("supervisorName", rs.getString("sup_first") != null
                    ? rs.getString("sup_first") + " " + rs.getString("sup_last") : null);
                m.put("basicSalary",       s(rs,"basic_salary"));
                m.put("riceSubsidy",       s(rs,"rice_subsidy"));
                m.put("phoneAllowance",    s(rs,"phone_allowance"));
                m.put("clothingAllowance", s(rs,"clothing_allowance"));
                m.put("streetNum",    s(rs,"street_number")); m.put("streetName",  s(rs,"street_name"));
                m.put("roomNumber",   s(rs,"room_number"));   m.put("floorNumber", s(rs,"floor_number"));
                m.put("buildingName", s(rs,"building_name")); m.put("barangay",    s(rs,"barangay_name"));
                m.put("city",         s(rs,"city"));          m.put("province",    s(rs,"province"));
                m.put("postalCode",   s(rs,"post_code"));
                m.put("sss",          s(rs,"sss_number"));    m.put("philhealth",  s(rs,"philhealth_number"));
                m.put("pagibig",      s(rs,"pagibig_number")); m.put("tin",        s(rs,"tin_number"));
                m.put("hireDate",     s(rs,"hire_date"));
                m.put("maritalStatus",s(rs,"marital_status"));
            }
        }}} catch (Exception ex) {
            log.error("Error fetching employee details: " + ex.getMessage());
        }
        return m;
    }

    /**
     * Returns leave credit summary for an employee as [totalStr, slStr, vlStr].
     * Values are like "15 days" or "Not assigned".
     */
    public static String[] getEmployeeLeaveCredits(String empId) {
        String[] result = {"Not assigned", "Not assigned", "Not assigned"};
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT lt.leave_code, elb.total_allocated " +
                "FROM employee_leave_balances elb " +
                "JOIN leave_types lt ON elb.leave_type_id = lt.leave_type_id " +
                "WHERE elb.emp_id=? AND elb.year_allocated=YEAR(CURDATE()) AND elb.is_eligible=TRUE " +
                "AND lt.leave_code IN ('SL','VL','EL')")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            int total = 0; boolean found = false;
            while (rs.next()) {
                found = true;
                int days = rs.getInt("total_allocated");
                String leaveCode = rs.getString("leave_code");
                if ("SL".equals(leaveCode)) result[1] = days + " days";
                else if ("VL".equals(leaveCode)) result[2] = days + " days";
                // Emergency Leave (EL) is not shown in UI, so we don't store it in result array
            }
            if (found) {
                // Calculate total properly - only Sick + Vacation (UI doesn't show Emergency separately)
                int sickDays = 0, vacDays = 0;
                try {
                    if (result[1].contains("days")) sickDays = Integer.parseInt(result[1].replace(" days", ""));
                    if (result[2].contains("days")) vacDays = Integer.parseInt(result[2].replace(" days", ""));
                } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
                result[0] = (sickDays + vacDays) + " days"; // Total = Sick + Vacation only
            }
        }}} catch (Exception ex) {
            log.error("Error loading leave credits: " + ex.getMessage());
        }
        return result;
    }

    /** Seeds leave balances for all employees in the database */
    public static void seedAllEmployeeLeaveBalances() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            
            // First, clear existing leave balances for current year to avoid duplicates
            String clearSql = "DELETE FROM employee_leave_balances WHERE year_allocated = YEAR(CURDATE())";
            try (java.sql.Statement clearStmt = conn.createStatement()) {
                int cleared = clearStmt.executeUpdate(clearSql);
                log.info("Cleared " + cleared + " existing leave balance records for " + java.time.Year.now().getValue());
            }
            
            // Get all employees
            String getEmployeesSql = "SELECT emp_id, hire_date FROM employee ORDER BY emp_id";
            try (java.sql.PreparedStatement empStmt = conn.prepareStatement(getEmployeesSql)) {
                try (java.sql.ResultSet empRs = empStmt.executeQuery()) {
                
                int seededCount = 0;
                while (empRs.next()) {
                    int empId = empRs.getInt("emp_id");
                    java.sql.Date hireDate = empRs.getDate("hire_date");
                    
                    // Insert leave balances for this employee
                    seedEmployeeLeaveBalances(conn, empId, hireDate);
                    seededCount++;
                }
                
                log.info("Successfully seeded leave balances for " + seededCount + " employees");
            }}
            
        } catch (Exception e) {
            log.error("Error seeding leave balances: " + e.getMessage());
            log.error("Unhandled exception", e);
        }
    }
    
    /** Seeds leave balances for a specific employee */
    private static void seedEmployeeLeaveBalances(java.sql.Connection conn, int empId, java.sql.Date hireDate) throws Exception {
        String insertSql = "INSERT INTO employee_leave_balances " +
            "(emp_id, leave_type_id, total_allocated, days_used, year_allocated, is_eligible, eligibility_date, created_at, updated_at) " +
            "VALUES (?, ?, ?, ?, YEAR(CURDATE()), 1, ?, NOW(), NOW())";
        
        try (java.sql.PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
            
            // Sick Leave (leave_type_id = 1, 5 days)
            pstmt.setInt(1, empId);
            pstmt.setInt(2, 1); // Sick Leave
            pstmt.setDouble(3, 5.00);
            pstmt.setDouble(4, 0.00);
            pstmt.setDate(5, hireDate);
            pstmt.addBatch();
            
            // Emergency Leave (leave_type_id = 2, 3 days)
            pstmt.setInt(1, empId);
            pstmt.setInt(2, 2); // Emergency Leave
            pstmt.setDouble(3, 3.00);
            pstmt.setDouble(4, 0.00);
            pstmt.setDate(5, hireDate);
            pstmt.addBatch();
            
            // Vacation Leave (leave_type_id = 3, 15 days)
            pstmt.setInt(1, empId);
            pstmt.setInt(2, 3); // Vacation Leave
            pstmt.setDouble(3, 15.00);
            pstmt.setDouble(4, 0.00);
            pstmt.setDate(5, hireDate);
            pstmt.addBatch();
            
            pstmt.executeBatch();
        }
    }

    /**
     * Seeds leave balances for a single regular employee if they have no records for the current year.
     * Called when a new employee is added as Regular, or when an employee is updated to Regular status.
     */
    public static void seedLeaveBalancesForEmployee(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            String sql =
                "INSERT INTO employee_leave_balances " +
                "  (emp_id, leave_type_id, total_allocated, days_used, year_allocated, is_eligible, eligibility_date, created_at, updated_at) " +
                "SELECT e.emp_id, lt.leave_type_id, " +
                "  CASE lt.leave_code " +
                "    WHEN 'SL'  THEN 5.00 " +
                "    WHEN 'EL'  THEN 3.00 " +
                "    WHEN 'VL'  THEN 15.00 " +
                "    WHEN 'PL'  THEN 5.00 " +
                "    WHEN 'ML'  THEN 105.00 " +
                "    WHEN 'PTL' THEN 7.00 " +
                "    ELSE 0.00 END, " +
                "  0.00, YEAR(CURDATE()), 1, e.hire_date, NOW(), NOW() " +
                "FROM employee e CROSS JOIN leave_types lt " +
                "WHERE e.emp_id = ? " +
                "AND e.emp_id NOT IN (" +
                "  SELECT DISTINCT emp_id FROM employee_leave_balances WHERE year_allocated = YEAR(CURDATE())" +
                ")";
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, empId);
            int inserted = ps.executeUpdate();
            if (inserted > 0)
                log.info("[LeaveBalance] Seeded " + inserted + " leave balance records for employee " + empId);
        }} catch (Exception ex) {
            log.error("[LeaveBalance] Warning: could not seed leave balances for employee " + empId + ": " + ex.getMessage());
        }
    }

    /**
     * Seeds leave balances only for employees who have no records for the current year.
     * Safe to call on every startup: it never touches existing rows.
     */
    public static void seedMissingEmployeeLeaveBalances() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            String sql =
                "INSERT INTO employee_leave_balances " +
                "  (emp_id, leave_type_id, total_allocated, days_used, year_allocated, is_eligible, eligibility_date, created_at, updated_at) " +
                "SELECT e.emp_id, lt.leave_type_id, " +
                "  CASE lt.leave_code " +
                "    WHEN 'SL'  THEN 5.00 " +
                "    WHEN 'EL'  THEN 3.00 " +
                "    WHEN 'VL'  THEN 15.00 " +
                "    WHEN 'PL'  THEN 5.00 " +
                "    WHEN 'ML'  THEN 105.00 " +
                "    WHEN 'PTL' THEN 7.00 " +
                "    ELSE 0.00 END, " +
                "  0.00, YEAR(CURDATE()), 1, e.hire_date, NOW(), NOW() " +
                "FROM employee e CROSS JOIN leave_types lt " +
                "WHERE e.emp_id NOT IN (" +
                "  SELECT DISTINCT emp_id FROM employee_leave_balances WHERE year_allocated = YEAR(CURDATE())" +
                ")";
            try (java.sql.Statement st = conn.createStatement()) {
                int inserted = st.executeUpdate(sql);
                if (inserted > 0)
                    log.info("[LeaveBalance] Seeded " + inserted + " missing leave balance records.");
            }
        } catch (Exception ex) {
            log.error("[LeaveBalance] Warning: could not seed missing leave balances: " + ex.getMessage());
        }
    }

    /** Ensures the payslip table has a generated_by column. */
    public static void ensurePayslipGeneratedByColumn() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try { try (java.sql.Statement _st32 = conn.createStatement()) { _st32.executeUpdate(
                "ALTER TABLE employee_payslip ADD COLUMN generated_by VARCHAR(100)"); }
            } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); } // column already present
        } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
    }

    /**
     * Returns distinct department names from the department table.
     */
    public static java.util.List<String> getDepartmentsFromDepartmentTable() {
        java.util.List<String> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st19 = conn.createStatement();
             java.sql.ResultSet rs = _st19.executeQuery(
                "SELECT DISTINCT department_name FROM department ORDER BY department_name")) {
            while (rs.next()) list.add(rs.getString(1));
        }} catch (Exception ex) {
            log.error("Error loading departments: " + ex.getMessage());
        }
        return list;
    }

    /**
     * Returns payroll summary report rows for the given period.
     * Each row: [empId, name, position, dept, grossFormatted, sssNo, sssAmt, phNo, phAmt, piNo, piAmt, tin, taxAmt, netAmt].
     */
    public static java.util.List<String[]> getPayrollSummaryReport(
            java.time.LocalDate start, java.time.LocalDate end) {
        return getPayrollSummaryReport(start, end, null, null);
    }

    public static java.util.List<String[]> getPayrollSummaryReport(
            java.time.LocalDate start, java.time.LocalDate end, String departmentFilter) {
        return getPayrollSummaryReport(start, end, departmentFilter, null);
    }

    public static java.util.List<String[]> getPayrollSummaryReport(
            java.time.LocalDate start, java.time.LocalDate end, String departmentFilter, String employeeIdFilter) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            // Original inline SQL (commented out - using stored procedure instead)
            /*
            StringBuilder sql = new StringBuilder(
                "SELECT pt.emp_id,CONCAT(e.last_name,', ',e.first_name) employee_name," +
                "COALESCE(jp.position_name,'\u2014') position_name," +
                "COALESCE(d.department_name,'\u2014') department_name," +
                "pt.gross_income,pt.basic_pay," +
                "COALESCE(gov.sss_number,'\u2014') sss_no," +
                "COALESCE(gov.philhealth_number,'\u2014') ph_no," +
                "COALESCE(gov.pagibig_number,'\u2014') pi_no," +
                "COALESCE(gov.tin_number,'\u2014') tin_no " +
                "FROM payroll_transaction pt " +
                "LEFT JOIN employee e ON pt.emp_id=e.emp_id " +
                "LEFT JOIN job_position jp ON e.position_id=jp.position_id " +
                "LEFT JOIN department d ON e.department_id=d.department_id " +
                "LEFT JOIN government_id gov ON pt.emp_id=gov.emp_id " +
                "WHERE pt.pay_period_start>=? AND pt.pay_period_end<=?");
            if (departmentFilter != null && !departmentFilter.isEmpty() && !departmentFilter.equals("All Departments")) {
                sql.append(" AND d.department_name=?");
            }
            if (employeeIdFilter != null && !employeeIdFilter.isEmpty()) {
                sql.append(" AND pt.emp_id=?");
            }
            sql.append(" ORDER BY department_name,employee_name");
            java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString());
            ps.setDate(1, java.sql.Date.valueOf(start));
            ps.setDate(2, java.sql.Date.valueOf(end));
            int paramIndex = 3;
            if (departmentFilter != null && !departmentFilter.isEmpty() && !departmentFilter.equals("All Departments")) {
                ps.setString(paramIndex++, departmentFilter);
            }
            if (employeeIdFilter != null && !employeeIdFilter.isEmpty()) {
                ps.setString(paramIndex, employeeIdFilter);
            }
            java.sql.ResultSet rs = ps.executeQuery();
            */
            // Call stored procedure with filter parameters
            try (java.sql.CallableStatement cs = conn.prepareCall("{CALL sp_get_payroll_summary_report(?, ?, ?, ?)}")) {
            cs.setDate(1, java.sql.Date.valueOf(start));
            cs.setDate(2, java.sql.Date.valueOf(end));
            cs.setString(3, (departmentFilter != null && !departmentFilter.isEmpty() && !departmentFilter.equals("All Departments")) ? departmentFilter : null);
            cs.setString(4, (employeeIdFilter != null && !employeeIdFilter.isEmpty()) ? employeeIdFilter : null);
            try (java.sql.ResultSet rs = cs.executeQuery()) {
            while (rs.next()) {
                double basicPay = rs.getDouble("basic_pay");
                double gross    = rs.getDouble("gross_income");
                double sss = 0, ph = 0, pi = 0, tax = 0, net = 0;
                if (gross > 0) {
                    double basis = basicPay > 0 ? basicPay : gross;
                    sss = DEDUCTION_CALC.calculateSSS(basis);
                    ph  = DEDUCTION_CALC.calculatePhilHealth(basis);
                    pi  = DEDUCTION_CALC.calculatePagIbig(basis);
                    double taxable = gross - sss - ph - pi;
                    tax = taxable > 0 ? DEDUCTION_CALC.calculateTax(taxable) : 0;
                    net = Math.max(0, gross - sss - ph - pi - tax);
                }
                rows.add(new String[]{
                    rs.getString("emp_id"), rs.getString("employee_name"),
                    rs.getString("position_name"), rs.getString("department_name"),
                    String.format("\u20b1%,.2f", gross), rs.getString("sss_no"),
                    String.format("\u20b1%,.2f", sss),  rs.getString("ph_no"),
                    String.format("\u20b1%,.2f", ph),   rs.getString("pi_no"),
                    String.format("\u20b1%,.2f", pi),   rs.getString("tin_no"),
                    String.format("\u20b1%,.2f", tax),  String.format("\u20b1%,.2f", net)
                });
            }
        }}} catch (Exception ex) {
            log.error("Error loading payroll summary: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Searches payslip records. Each row: [payslipNo, empId, name, dept, periodStart, periodEnd, gross, net, generatedBy].
     */
    public static java.util.List<String[]> searchPayslips(
            String scope, String dept, String empId,
            java.time.LocalDate start, java.time.LocalDate end) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            StringBuilder sql = new StringBuilder(
                "SELECT p.payslip_no, p.emp_id, " +
                "CONCAT(e.first_name,' ',e.last_name) AS employee_name, " +
                "COALESCE(d.department_name,'N/A') AS department, " +
                "p.period_start_date, p.period_end_date, p.gross_income, " +
                "(p.gross_income - COALESCE(p.social_security_system,0) - COALESCE(p.philhealth,0) - COALESCE(p.pag_ibig,0) - COALESCE(p.withholding_tax,0)) AS take_home_pay, " +
                "COALESCE(p.generated_by,'\u2014') AS generated_by " +
                "FROM employee_payslip p " +
                "LEFT JOIN employee e ON p.emp_id=e.emp_id " +
                "LEFT JOIN department d ON e.department_id=d.department_id " +
                "WHERE 1=1");
            java.util.List<Object> params = new java.util.ArrayList<>();
            if (start != null) { sql.append(" AND p.period_start_date>=?"); params.add(java.sql.Date.valueOf(start)); }
            if (end   != null) { sql.append(" AND p.period_end_date<=?");   params.add(java.sql.Date.valueOf(end)); }
            if ("By Department".equals(scope) && dept != null) {
                sql.append(" AND d.department_name=?"); params.add(dept);
            }
            if ("By Employee".equals(scope) && empId != null && !empId.isEmpty()) {
                sql.append(" AND p.emp_id=?"); params.add(empId);
            }
            sql.append(" ORDER BY p.period_start_date DESC, employee_name");
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                    rs.getString("payslip_no"), rs.getString("emp_id"),
                    rs.getString("employee_name"), rs.getString("department"),
                    rs.getString("period_start_date"), rs.getString("period_end_date"),
                    rs.getString("gross_income"), rs.getString("take_home_pay"),
                    rs.getString("generated_by")
                });
            }
        }}} catch (Exception ex) {
            log.error("Error searching payslips: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Deletes a single payslip record by payslip number.
     * Returns true if a row was deleted.
     */
    public static boolean deletePayslip(String payslipNo) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM employee_payslip WHERE payslip_no = ?")) {
            ps.setString(1, payslipNo);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            log.error("Error deleting payslip: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Batch-deletes payslip records by their payslip numbers.
     * Returns the count of rows deleted.
     */
    public static int batchDeletePayslips(java.util.List<String> payslipNos) {
        int count = 0;
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement("DELETE FROM employee_payslip WHERE payslip_no = ?")) {
            for (String no : payslipNos) {
                ps.setString(1, no);
                count += ps.executeUpdate();
            }
        } catch (Exception ex) {
            log.error("Error batch-deleting payslips: " + ex.getMessage());
        }
        return count;
    }

    // Private helpers

    private static int lookupId(java.sql.Connection conn, String sql, String value) {
        if (value == null) return 0;
        try {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }}} catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
        return 0;
    }

    /**
     * Looks up position_id using three strategies: exact, case-insensitive, then LIKE partial match.
     * Falls back to inserting a new position row if none matches, to satisfy the FK constraint.
     */
    private static int lookupPositionId(java.sql.Connection conn, String positionName) {
        if (positionName == null) return 0;
        String[] queries = {
            "SELECT position_id FROM job_position WHERE position_name=?",
            "SELECT position_id FROM job_position WHERE LOWER(position_name)=LOWER(?)",
            "SELECT position_id FROM job_position WHERE position_name LIKE ?"
        };
        String[] params = {positionName, positionName, "%" + positionName + "%"};
        try {
            // 1-3. Exact, case-insensitive, then partial match
            for (int i = 0; i < queries.length; i++) {
                try (java.sql.PreparedStatement ps = conn.prepareStatement(queries[i])) {
                    ps.setString(1, params[i]);
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) return rs.getInt(1);
                    }
                }
            }

            // 4. Not found: insert the position so the FK constraint is satisfied
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO job_position (position_name) VALUES (?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, positionName);
                ps.executeUpdate();
                try (java.sql.ResultSet gk = ps.getGeneratedKeys()) {
                    if (gk.next()) return gk.getInt(1);
                }
            }
        } catch (Exception ex) {
            log.error("Error looking up position '" + positionName + "': " + ex.getMessage());
        }
        return 0;
    }

    private static void setNullableString(java.sql.PreparedStatement ps, int idx, String val)
            throws java.sql.SQLException {
        if (val != null && !val.isEmpty()) ps.setString(idx, val);
        else ps.setNull(idx, java.sql.Types.VARCHAR);
    }

    private static String strOr(java.util.Map<String, Object> d, String key) {
        Object v = d.get(key);
        return v != null ? v.toString() : "";
    }

    private static double dblOr(java.util.Map<String, Object> d, String key) {
        Object v = d.get(key);
        if (v == null) return 0.0;
        if (v instanceof Double) return (Double) v;
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return 0.0; }
    }

    private static String s(java.sql.ResultSet rs, String col) {
        try { String v = rs.getString(col); return v != null ? v : ""; }
        catch (Exception e) { return ""; }
    }

    /**
     * Returns [sickBalance, vacationBalance, emergencyBalance] for the given employee
     * from the authoritative employee_leave_balances table for the current year.
     */
    public static double[] getEmployeeLeaveBalance(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return new double[]{0, 0, 0};
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT lt.leave_code, GREATEST(0.0, (elb.total_allocated - elb.days_used)) AS available_days " +
                "FROM employee_leave_balances elb " +
                "JOIN leave_types lt ON elb.leave_type_id = lt.leave_type_id " +
                "WHERE elb.emp_id = ? AND elb.year_allocated = YEAR(CURDATE()) " +
                "AND lt.leave_code IN ('SL', 'VL', 'EL')")) {
            ps.setInt(1, Integer.parseInt(empId));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            double sl = 0, vl = 0, el = 0;
            while (rs.next()) {
                String code = rs.getString("leave_code");
                double days = rs.getDouble("available_days");
                if ("SL".equals(code)) sl = days;
                else if ("VL".equals(code)) vl = days;
                else if ("EL".equals(code)) el = days;
            }
            return new double[]{sl, vl, el};
        }}} catch (Exception ex) {
            log.error("Error fetching leave balance: " + ex.getMessage());
        }
        return new double[]{0, 0, 0};
    }

    /**
     * Ensures the leave_request schema is up to date (standalone, no connection parameter).
     */
    public static void ensureLeaveRequestSchema() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureLeaveRequestSchema(conn);
        } catch (Exception e) {
            log.error("Warning: could not ensure leave_request schema: " + e.getMessage());
        }
    }

    /**
     * Standalone audit log writer (opens its own connection).
     * Presentation layer calls this; no Connection parameter needed.
     */
    public static void logAuditEntry(String empId, String empName, String description) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            logAuditEntry(conn, empId, empName, description);
        } catch (Exception ignored) {
            log.error("Audit log write failed: " + ignored.getMessage());
        }
    }

    /** Ensures the system_audit_log table exists with all required columns. */
    private static void ensureSystemAuditLogTable(java.sql.Connection conn) {
        try {
            try (java.sql.Statement _st33 = conn.createStatement()) { _st33.executeUpdate(
                "CREATE TABLE IF NOT EXISTS system_audit_log (" +
                "  log_id       INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id       VARCHAR(20)," +
                "  action       TEXT," +
                "  performed_at DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }
        } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
    }

    /**
     * Returns the most recent audit log entries for the Admin activity feed.
     * Each row: [emp_id, emp_name, action, performed_at].
     */
    public static java.util.List<String[]> getAuditLog(int limit) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureSystemAuditLogTable(conn);
            try (java.sql.Statement _st20 = conn.createStatement();
             java.sql.ResultSet rs = _st20.executeQuery(
                "SELECT sal.emp_id, CONCAT(e.first_name,' ',e.last_name) AS emp_name, sal.action, sal.performed_at " +
                "FROM system_audit_log sal " +
                "LEFT JOIN employee e ON sal.emp_id=e.emp_id " +
                "ORDER BY sal.performed_at DESC LIMIT " + limit)) {
            while (rs.next()) {
                rows.add(new String[]{
                    rs.getString("emp_id"),
                    rs.getString("emp_name"),
                    rs.getString("action"),
                    rs.getString("performed_at")
                });
            }
        }} catch (Exception ex) {
            log.error("Error loading audit log: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns today's audit log entries for a specific employee.
     * Each row: [emp_id, emp_name, action, performed_at].
     */
    public static java.util.List<String[]> getAuditLogForEmployee(String empId, int limit) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureSystemAuditLogTable(conn);
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT sal.emp_id, CONCAT(e.first_name,' ',e.last_name) AS emp_name, sal.action, sal.performed_at " +
                "FROM system_audit_log sal " +
                "LEFT JOIN employee e ON sal.emp_id=e.emp_id " +
                "WHERE sal.emp_id=? AND DATE(sal.performed_at)=CURDATE() " +
                "ORDER BY sal.performed_at DESC LIMIT ?")) {
            ps.setString(1, empId);
            ps.setInt(2, limit);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                    rs.getString("emp_id"),
                    rs.getString("emp_name"),
                    rs.getString("action"),
                    rs.getString("performed_at")
                });
            }
        }}} catch (Exception ex) {
            log.error("Error loading employee audit log: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns IT ticket summary stats for one employee.
     * Returns int[4]: [open, inProgress, resolved/closed, teamOpen].
     */
    public static int[] getItTicketStats(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureItTicketTable(conn);
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT SUM(status='Open'), SUM(status='In Progress')," +
                " SUM(status='Resolved' OR status='Closed')," +
                " SUM(ticket_scope='Team' AND status='Open')" +
                " FROM it_ticket WHERE emp_id=?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4)};
        }}} catch (Exception ex) {
            log.error("Error loading IT ticket stats: " + ex.getMessage());
        }
        return new int[]{0, 0, 0, 0};
    }

    /**
     * Returns IT ticket history rows for one employee, with optional status/scope filters.
     * Each row: [ticket_no, scope, dept, category, priority, subject, status, created_at, resolution].
     */
    public static java.util.List<String[]> getItTicketHistory(
            String empId, String statusFilter, String scopeFilter) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureItTicketTable(conn);
            StringBuilder sql = new StringBuilder(
                "SELECT ticket_no, COALESCE(ticket_scope,'Individual'), COALESCE(department,'\u2014')," +
                " category, priority, subject, status," +
                " DATE_FORMAT(created_at,'%b %d %Y %H:%i')," +
                " COALESCE(resolution,'\u2014')" +
                " FROM it_ticket WHERE emp_id=?");
            if (!"All".equals(statusFilter)) sql.append(" AND status=?");
            if (!"All".equals(scopeFilter))  sql.append(" AND ticket_scope=?");
            sql.append(" ORDER BY created_at DESC");
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int pi = 1;
            ps.setString(pi++, empId);
            if (!"All".equals(statusFilter)) ps.setString(pi++, statusFilter);
            if (!"All".equals(scopeFilter))  ps.setString(pi, scopeFilter.replace(" / Group", ""));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rows.add(new String[]{
                rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5), rs.getString(6),
                rs.getString(7), rs.getString(8), rs.getString(9)
            });
        }}} catch (Exception ex) {
            log.error("Error loading IT ticket history: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Inserts a new IT support ticket. Returns the generated ticket number, or null on failure.
     */
    public static String submitItTicket(String empId, String empName, String scope,
                                        String dept, String category, String priority,
                                        String subject, String description) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureItTicketTable(conn);
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO it_ticket (ticket_no,emp_id,category,priority,subject," +
                " description,status,ticket_scope,department)" +
                " VALUES (?,?,?,?,?,?,'Open',?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "TKT-TEMP-" + System.currentTimeMillis());
            ps.setString(2, empId);
            ps.setString(3, category); ps.setString(4, priority);
            ps.setString(5, subject);
            ps.setString(6, description == null || description.isEmpty() ? null : description);
            ps.setString(7, scope);    ps.setString(8, dept);
            ps.executeUpdate();
            java.sql.ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                int id = keys.getInt(1);
                String prefix = "Team".equals(scope) ? "GRP" : "TKT";
                String ticketNo = String.format("%s-%s%04d", prefix,
                    java.time.LocalDate.now().toString().replace("-", ""), id);
                try (java.sql.PreparedStatement upd = conn.prepareStatement(
                    "UPDATE it_ticket SET ticket_no=? WHERE ticket_id=?")) {
                upd.setString(1, ticketNo); upd.setInt(2, id); upd.executeUpdate();
                return ticketNo;
            }}
        }} catch (Exception ex) {
            log.error("Error submitting IT ticket: " + ex.getMessage());
        }
        return null;
    }

    /**
     * Returns distinct department names from the employee table.
     * Used by IT ticket submission form for team/group scope.
     */
    public static java.util.List<String> getDepartmentsFromEmployeeTable() {
        java.util.List<String> depts = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st21 = conn.createStatement();
             java.sql.ResultSet rs = _st21.executeQuery(
                "SELECT DISTINCT d.department_name FROM employee e " +
                "JOIN department d ON e.department_id=d.department_id " +
                "ORDER BY d.department_name")) {
            while (rs.next()) depts.add(rs.getString(1));
        }} catch (Exception ex) {
            log.error("Error loading departments from employee: " + ex.getMessage());
        }
        return depts;
    }

    // Infrastructure

    /** Returns true if a live database connection can be obtained. */
    public static boolean testDbConnection() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            return c != null && !c.isClosed();
        } catch (Exception e) { return false; }
    }

    // IT Security: user credentials

    /** Creates user_credentials table if it does not yet exist and seeds default credentials. */
    public static void ensureUserCredentialsTable() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st34 = conn.createStatement()) { _st34.executeUpdate(
                "CREATE TABLE IF NOT EXISTS user_credentials (" +
                "  emp_id         VARCHAR(20)  PRIMARY KEY," +
                "  password       VARCHAR(200) NOT NULL DEFAULT 'password123'," +
                "  account_status VARCHAR(20)  NOT NULL DEFAULT 'Active'," +
                "  created_by     VARCHAR(100)," +
                "  created_at     DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "  last_reset     DATETIME," +
                "  reset_by       VARCHAR(100)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }
            // Seed default credentials for all employees who don't have an entry
            seedDefaultCredentials(conn);
        } catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
    }
    
    /** Seeds default credentials (password123) for all employees without a user_credentials entry. */
    private static void seedDefaultCredentials(java.sql.Connection conn) {
        try {
            // Get all employees without credentials
            try (java.sql.Statement _st22 = conn.createStatement();
             java.sql.ResultSet rs = _st22.executeQuery(
                "SELECT e.emp_id, CONCAT(e.first_name,' ',e.last_name) AS full_name " +
                "FROM employee e LEFT JOIN user_credentials uc ON e.emp_id=uc.emp_id " +
                "WHERE uc.emp_id IS NULL")) {
            
            String defaultPassword = org.mindrot.jbcrypt.BCrypt.hashpw("password123", org.mindrot.jbcrypt.BCrypt.gensalt(12));
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO user_credentials (emp_id, password, account_status, created_by) " +
                "VALUES (?, ?, 'Active', 'System')")) {
            
            int count = 0;
            while (rs.next()) {
                ps.setString(1, rs.getString("emp_id"));
                ps.setString(2, defaultPassword);
                ps.addBatch();
                count++;
            }
            
            if (count > 0) {
                ps.executeBatch();
                log.info("[DB] Seeded default credentials for " + count + " employees (password: password123)");
            }
            rs.close();
            ps.close();
        }}} catch (Exception e) {
            log.error("Error seeding default credentials: " + e.getMessage());
        }
    }

    /**
     * Returns employees who do not yet have custom system credentials.
     * Each row: [emp_id, full_name, department, position].
     */
    public static java.util.List<String[]> getEmployeesWithoutCredentials() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st23 = conn.createStatement();
             java.sql.ResultSet rs = _st23.executeQuery(
                "SELECT e.emp_id, CONCAT(e.first_name,' ',e.last_name)," +
                " COALESCE(d.department_name,'\u2014'), COALESCE(jp.position_name,'\u2014')" +
                " FROM employee e" +
                " LEFT JOIN department d ON e.department_id=d.department_id" +
                " LEFT JOIN job_position jp ON e.position_id=jp.position_id" +
                " LEFT JOIN user_credentials uc ON e.emp_id=uc.emp_id" +
                " WHERE uc.emp_id IS NULL ORDER BY d.department_name, e.last_name")) {
            while (rs.next())
                rows.add(new String[]{ rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4) });
        }} catch (Exception ex) {
            log.error("Error loading employees without credentials: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns all employee account management rows, with optional status/search filters.
     * Each row: [emp_id, full_name, department, position, accountType, accountStatus, createdDate].
     */
    public static java.util.List<String[]> getAccountManagementData(String statusFilter, String search) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            StringBuilder sql = new StringBuilder(
                "SELECT e.emp_id, CONCAT(e.first_name,' ',e.last_name)," +
                " COALESCE(d.department_name,'\u2014'), COALESCE(jp.position_name,'\u2014')," +
                " CASE WHEN uc.emp_id IS NOT NULL THEN 'Custom' ELSE 'Default' END," +
                " COALESCE(uc.account_status,'Active')," +
                " COALESCE(DATE_FORMAT(uc.created_at,'%b %d %Y'),'\u2014')" +
                " FROM employee e" +
                " LEFT JOIN department d ON e.department_id=d.department_id" +
                " LEFT JOIN job_position jp ON e.position_id=jp.position_id" +
                " LEFT JOIN user_credentials uc ON e.emp_id=uc.emp_id WHERE 1=1");
            java.util.List<Object> params = new java.util.ArrayList<>();
            if ("Custom Account".equals(statusFilter))        sql.append(" AND uc.emp_id IS NOT NULL");
            else if ("Default Password".equals(statusFilter)) sql.append(" AND uc.emp_id IS NULL");
            if (search != null && !search.isEmpty()) {
                sql.append(" AND (e.first_name LIKE ? OR e.last_name LIKE ?)");
                params.add("%" + search + "%"); params.add("%" + search + "%");
            }
            sql.append(" ORDER BY d.department_name, e.last_name");
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rows.add(new String[]{
                rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getString(6), rs.getString(7)
            });
        }}} catch (Exception ex) {
            log.error("Error loading account management data: " + ex.getMessage());
        }
        return rows;
    }

    /** Creates a custom system account for an employee. Returns true on success. */
    public static boolean createUserAccount(String empId, String empName, String password, String createdBy) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "INSERT INTO user_credentials (emp_id,password,account_status,created_by) VALUES (?,?,'Active',?)")) {
            ps.setString(1, empId);
            ps.setString(2, org.mindrot.jbcrypt.BCrypt.hashpw(password, org.mindrot.jbcrypt.BCrypt.gensalt(12)));
            ps.setString(3, createdBy);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            log.error("Error creating user account: " + ex.getMessage());
            return false;
        }
    }

    /** Enables or disables an existing custom system account. Returns true on success. */
    public static boolean toggleAccountStatus(String empId, String newStatus) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "UPDATE user_credentials SET account_status=? WHERE emp_id=?")) {
            ps.setString(1, newStatus); ps.setString(2, empId);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            log.error("Error toggling account status: " + ex.getMessage());
            return false;
        }
    }

    /** Resets a user's password. Returns true if a credential row was updated. */
    public static boolean resetUserPassword(String empId, String newPassword, String resetBy) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "UPDATE user_credentials SET password=?,last_reset=NOW(),reset_by=? WHERE emp_id=?")) {
            ps.setString(1, org.mindrot.jbcrypt.BCrypt.hashpw(newPassword, org.mindrot.jbcrypt.BCrypt.gensalt(12)));
            ps.setString(2, resetBy); ps.setString(3, empId);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            log.error("Error resetting password: " + ex.getMessage());
            return false;
        }
    }

    // IT Help Desk

    /**
     * Returns IT tickets for the admin help-desk view with optional filters.
     * Each row: [ticket_id, ticket_no, emp_id, emp_name, category, priority, subject,
     *            status, created_at, description, assigned_to, resolution].
     */
    public static java.util.List<String[]> getItTickets(
            String statusFilter, String priorityFilter, String categoryFilter, String search) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureItTicketTable(conn);
            StringBuilder sql = new StringBuilder(
                "SELECT t.ticket_id,t.ticket_no,t.emp_id," +
                "CONCAT(e.first_name,' ',e.last_name) AS emp_name," +
                "t.category,t.priority,t.subject,t.status," +
                "DATE_FORMAT(t.created_at,'%b %d %Y %H:%i'),t.description,t.assigned_to,t.resolution" +
                " FROM it_ticket t" +
                " LEFT JOIN employee e ON t.emp_id=e.emp_id" +
                " WHERE 1=1");
            java.util.List<Object> params = new java.util.ArrayList<>();
            if (!"All".equals(statusFilter))   { sql.append(" AND t.status=?");   params.add(statusFilter); }
            if (!"All".equals(priorityFilter)) { sql.append(" AND t.priority=?"); params.add(priorityFilter); }
            if (!"All".equals(categoryFilter)) { sql.append(" AND t.category=?"); params.add(categoryFilter); }
            if (search != null && !search.isEmpty()) {
                sql.append(" AND (CONCAT(e.first_name,' ',e.last_name) LIKE ? OR t.subject LIKE ?)");
                params.add("%" + search + "%"); params.add("%" + search + "%");
            }
            sql.append(" ORDER BY FIELD(t.priority,'Critical','High','Medium','Low'), t.created_at DESC");
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rows.add(new String[]{
                rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8),
                rs.getString(9), rs.getString(10), rs.getString(11), rs.getString(12)
            });
        }}} catch (Exception ex) {
            log.error("Error loading IT tickets: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Updates the status, assignee, and resolution of an IT ticket.
     * Returns true if a row was updated.
     */
    public static boolean updateItTicket(int ticketId, String status, String assignedTo, String resolution) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            boolean isClosing = "Resolved".equals(status) || "Closed".equals(status);
            String sql = isClosing
                ? "UPDATE it_ticket SET status=?,assigned_to=?,resolution=?,resolved_at=NOW(),updated_at=NOW() WHERE ticket_id=?"
                : "UPDATE it_ticket SET status=?,assigned_to=?,resolution=?,updated_at=NOW() WHERE ticket_id=?";
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, assignedTo == null || assignedTo.isEmpty() ? null : assignedTo);
            ps.setString(3, resolution == null || resolution.isEmpty() ? null : resolution);
            ps.setInt(4, ticketId);
            return ps.executeUpdate() > 0;
        }} catch (Exception ex) {
            log.error("Error updating IT ticket: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Returns an employee's ticket history in the 8-column format used by the employee self-service view.
     * Each row: [ticket_no, category, priority, subject, status, created_at, updated_at, resolution].
     */
    public static java.util.List<String[]> getEmployeeItTicketHistory(String empId, String statusFilter) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            ensureItTicketTable(conn);
            StringBuilder sql = new StringBuilder(
                "SELECT ticket_no, category, priority, subject, status," +
                " DATE_FORMAT(created_at,'%b %d %Y %H:%i')," +
                " DATE_FORMAT(updated_at,'%b %d %Y %H:%i')," +
                " COALESCE(resolution,'\u2014')" +
                " FROM it_ticket WHERE emp_id=?");
            if (!"All".equals(statusFilter)) sql.append(" AND status=?");
            sql.append(" ORDER BY created_at DESC");
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, empId);
            if (!"All".equals(statusFilter)) ps.setString(2, statusFilter);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rows.add(new String[]{
                rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8)
            });
        }}} catch (Exception ex) {
            log.error("Error loading employee ticket history: " + ex.getMessage());
        }
        return rows;
    }

    // Employee Directory

    /**
     * Returns the full employee directory for admin users (includes salary).
     * Each row: [emp_id, full_name, position, department, status, hire_date, phone, salary].
     */
    public static java.util.List<String[]> getEmployeeDirectoryAdmin() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st24 = conn.createStatement();
             java.sql.ResultSet rs = _st24.executeQuery(
                "SELECT e.emp_id, e.first_name, e.last_name," +
                " jp.position_name, d.department_name, es.status_name," +
                " DATE_FORMAT(e.hire_date,'%b %d %Y')," +
                " COALESCE(e.phone_number,'\u2014')," +
                " COALESCE(cp.basic_salary,0)" +
                " FROM employee e" +
                " LEFT JOIN job_position jp ON e.position_id=jp.position_id" +
                " LEFT JOIN department d ON e.department_id=d.department_id" +
                " LEFT JOIN employment_status es ON e.status_id=es.status_id" +
                " LEFT JOIN compensation_package cp ON e.emp_id=cp.emp_id" +
                " ORDER BY e.last_name, e.first_name")) {
            while (rs.next()) rows.add(new String[]{
                String.valueOf(rs.getInt(1)), rs.getString(2) + " " + rs.getString(3),
                rs.getString(4) != null ? rs.getString(4) : "\u2014",
                rs.getString(5) != null ? rs.getString(5) : "\u2014",
                rs.getString(6) != null ? rs.getString(6) : "\u2014",
                rs.getString(7) != null ? rs.getString(7) : "\u2014",
                rs.getString(8),
                "\u20b1" + String.format("%,.2f", rs.getDouble(9))
            });
        }} catch (Exception ex) {
            log.error("Error loading admin employee directory: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Returns a read-only employee directory (no salary) for management/HR view-only access.
     * Each row: [emp_id, full_name, position, department, status, hire_date, phone].
     */
    public static java.util.List<String[]> getEmployeeDirectoryReadOnly() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.Statement _st25 = conn.createStatement();
             java.sql.ResultSet rs = _st25.executeQuery(
                "SELECT e.emp_id, e.first_name, e.last_name," +
                " jp.position_name, d.department_name, es.status_name," +
                " DATE_FORMAT(e.hire_date,'%b %d %Y')," +
                " COALESCE(e.phone_number,'\u2014')" +
                " FROM employee e" +
                " LEFT JOIN job_position jp ON e.position_id=jp.position_id" +
                " LEFT JOIN department d ON e.department_id=d.department_id" +
                " LEFT JOIN employment_status es ON e.status_id=es.status_id" +
                " ORDER BY e.last_name, e.first_name")) {
            while (rs.next()) rows.add(new String[]{
                String.valueOf(rs.getInt(1)), rs.getString(2) + " " + rs.getString(3),
                rs.getString(4) != null ? rs.getString(4) : "\u2014",
                rs.getString(5) != null ? rs.getString(5) : "\u2014",
                rs.getString(6) != null ? rs.getString(6) : "\u2014",
                rs.getString(7) != null ? rs.getString(7) : "\u2014",
                rs.getString(8)
            });
        }} catch (Exception ex) {
            log.error("Error loading read-only employee directory: " + ex.getMessage());
        }
        return rows;
    }

    // Department Reports

    private static String periodWhereClause(String periodType, String col, java.time.LocalDate customStart, java.time.LocalDate customEnd) {
        if ("Custom Range".equals(periodType) && customStart != null && customEnd != null) {
            return " " + col + " BETWEEN '" + customStart + "' AND '" + customEnd + "'";
        }
        switch (periodType) {
            case "This Month":   return " MONTH("+col+")=MONTH(CURDATE()) AND YEAR("+col+")=YEAR(CURDATE())";
            case "Last Month":   return " MONTH("+col+")=MONTH(DATE_SUB(CURDATE(),INTERVAL 1 MONTH)) AND YEAR("+col+")=YEAR(DATE_SUB(CURDATE(),INTERVAL 1 MONTH))";
            case "This Quarter": return " QUARTER("+col+")=QUARTER(CURDATE()) AND YEAR("+col+")=YEAR(CURDATE())";
            case "Last Quarter": return " QUARTER("+col+")=QUARTER(DATE_SUB(CURDATE(),INTERVAL 3 MONTH)) AND YEAR("+col+")=YEAR(DATE_SUB(CURDATE(),INTERVAL 3 MONTH))";
            case "This Year":    return " YEAR("+col+")=YEAR(CURDATE())";
            default:             return " 1=1";
        }
    }

    /**
     * Generates a department report. Returns Object[]{String[] headers, List&lt;String[]&gt; data}.
     * @param reportType One of: "Headcount Report", "Attendance Summary", "Leave Summary", "Productivity Overview"
     * @param periodType One of: "This Month", "Last Month", "This Quarter", "Last Quarter", "This Year", "All Time", "Custom Range"
     * @param customStart Start date for custom range (null if not custom range)
     * @param customEnd End date for custom range (null if not custom range)
     */
    @SuppressWarnings("unchecked")
    public static Object[] generateDepartmentReport(String reportType, String periodType, java.time.LocalDate customStart, java.time.LocalDate customEnd) {
        String[] headers = new String[0];
        java.util.List<String[]> data = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            String query;
            switch (reportType) {
                case "Headcount Report":
                    headers = new String[]{"Department","Total","Regular","Probationary","Avg Salary (\u20b1)","Earliest Hire"};
                    query = 
                        "SELECT d.department_name, COUNT(*) total," +
                        " SUM(es.status_name='regular') regular_count, SUM(es.status_name='probationary') probationary_count," +
                        " ROUND(AVG(cp.basic_salary),2) avg_sal, MIN(e.hire_date) earliest" +
                        " FROM employee e" +
                        " JOIN department d ON e.department_id=d.department_id" +
                        " JOIN employment_status es ON e.status_id=es.status_id" +
                        " LEFT JOIN compensation_package cp ON e.emp_id=cp.emp_id" +
                        " GROUP BY d.department_name ORDER BY d.department_name";
                    break;
                case "Attendance Summary":
                    headers = new String[]{"Department","Employees","Records","Total Overtime (hrs)","Avg Late Minutes"};
                    query = 
                        "SELECT d.department_name, COUNT(DISTINCT a.emp_id), COUNT(*)," +
                        " ROUND(SUM(a.overtime_hours),1), ROUND(AVG(a.late_minutes),1)" +
                        " FROM attendance_record a JOIN employee e ON a.emp_id=e.emp_id" +
                        " JOIN department d ON e.department_id=d.department_id" +
                        " WHERE" + periodWhereClause(periodType, "a.date", customStart, customEnd) +
                        " GROUP BY d.department_name ORDER BY d.department_name";
                    break;
                case "Leave Summary":
                    headers = new String[]{"Department","Total Requests","Approved","Pending","Rejected","Total Days"};
                    query = 
                        "SELECT d.department_name, COUNT(*)," +
                        " SUM(CASE WHEN lr.status='Approved' THEN 1 ELSE 0 END)," +
                        " SUM(CASE WHEN lr.status IN ('Sent','Received') THEN 1 ELSE 0 END)," +
                        " SUM(CASE WHEN lr.status='Rejected' THEN 1 ELSE 0 END)," +
                        " ROUND(SUM(lr.days_requested),1)" +
                        " FROM leave_request lr JOIN employee e ON lr.emp_id=e.emp_id" +
                        " JOIN department d ON e.department_id=d.department_id" +
                        " WHERE" + periodWhereClause(periodType, "lr.start_date", customStart, customEnd) +
                        " GROUP BY d.department_name ORDER BY d.department_name";
                    break;
                default: { // Productivity Overview
                    headers = new String[]{"Department","Active Employees","Attendance Records","Avg Overtime (hrs)","Approved Leaves","Leave Days"};
                    String ap = periodWhereClause(periodType, "a.date", customStart, customEnd);
                    String lp = periodWhereClause(periodType, "lr.start_date", customStart, customEnd);
                    query = 
                        "SELECT d.department_name, COUNT(DISTINCT e.emp_id)," +
                        " SUM(COALESCE(a_agg.records,0)), ROUND(AVG(COALESCE(a_agg.avg_ot,0)),1)," +
                        " SUM(COALESCE(l_agg.total_leaves,0)), ROUND(SUM(COALESCE(l_agg.leave_days,0)),1)" +
                        " FROM employee e" +
                        " JOIN department d ON e.department_id=d.department_id" +
                        " JOIN employment_status es ON e.status_id=es.status_id" +
                        " LEFT JOIN (" +
                        "   SELECT a.emp_id, COUNT(*) records," +
                        "   ROUND(AVG(a.overtime_hours),1) avg_ot" +
                        "   FROM attendance_record a WHERE" + ap + " GROUP BY a.emp_id" +
                        " ) a_agg ON e.emp_id=a_agg.emp_id" +
                        " LEFT JOIN (" +
                        "   SELECT lr.emp_id, COUNT(*) total_leaves, ROUND(SUM(lr.days_requested),1) leave_days" +
                        "   FROM leave_request lr WHERE lr.status='Approved' AND" + lp + " GROUP BY lr.emp_id" +
                        " ) l_agg ON e.emp_id=l_agg.emp_id" +
                        " WHERE es.status_name IN ('regular','probationary')" +
                        " GROUP BY d.department_name ORDER BY d.department_name";
                    break;
                }
            }
            int colCount = headers.length;
            try (java.sql.Statement st = conn.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                String[] row = new String[colCount];
                for (int i = 0; i < colCount; i++)
                    row[i] = rs.getString(i + 1) != null ? rs.getString(i + 1) : "\u2014";
                data.add(row);
            }
            }
        } catch (Exception ex) {
            log.error("Error generating department report: " + ex.getMessage());
        }
        return new Object[]{headers, data};
    }

    /**
     * Backward-compatible method for calls without custom date range.
     */
    public static Object[] generateDepartmentReport(String reportType, String periodType) {
        return generateDepartmentReport(reportType, periodType, null, null);
    }

    // Payroll Transaction Save

    /**
     * Saves payroll results to payroll_transaction and employee_payslip tables in a single transaction.
     * Each record map must contain: employeeId, employeeName, payslipNo, basicPay, dailyRate,
     * daysWorked, overtimeHours, grossIncome, riceSubsidy, phoneAllowance, clothingAllowance,
     * totalBenefits, sssDeduction, philhealthDeduction, pagibigDeduction, taxDeduction,
     * totalDeductions, netIncome.
     * Returns true on full success, false on any error.
     */
    public static boolean savePayrollTransactions(
            java.time.LocalDate startDate, java.time.LocalDate endDate,
            java.util.List<java.util.Map<String, Object>> records) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            conn.setAutoCommit(false);

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM payroll_transaction WHERE pay_period_start=? AND pay_period_end=?")) {
                ps.setDate(1, java.sql.Date.valueOf(startDate));
                ps.setDate(2, java.sql.Date.valueOf(endDate));
                ps.executeUpdate();
            }

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO payroll_transaction " +
                    "(payslip_no,emp_id,pay_period_start,pay_period_end,cut_off_date,pay_date," +
                    "basic_pay,days_worked,overtime_hours,gross_income) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,?)")) {
                for (java.util.Map<String, Object> r : records) {
                    String pno = String.format("%d-%s", endDate.getDayOfMonth(), startDate);
                    ps.setString(1, pno);
                    ps.setInt(2,    Integer.parseInt((String) r.get("employeeId")));
                    ps.setDate(3,   java.sql.Date.valueOf(startDate));
                    ps.setDate(4,   java.sql.Date.valueOf(endDate));
                    ps.setDate(5,   java.sql.Date.valueOf(endDate));   // cut_off_date
                    ps.setDate(6,   java.sql.Date.valueOf(endDate));   // pay_date
                    ps.setDouble(7, toDouble(r.get("basicPay")));
                    ps.setInt(8,    toInt(r.get("daysWorked")));
                    ps.setDouble(9, toDouble(r.get("overtimeHours")));
                    ps.setDouble(10, toDouble(r.get("grossIncome")));
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM employee_payslip WHERE period_start_date=? AND period_end_date=?")) {
                ps.setDate(1, java.sql.Date.valueOf(startDate));
                ps.setDate(2, java.sql.Date.valueOf(endDate));
                ps.executeUpdate();
            }

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO employee_payslip " +
                    "(payslip_no,emp_id,period_start_date,period_end_date," +
                    "monthly_rate,days_worked,overtime,gross_income," +
                    "rice_subsidy,phone_allowance,clothing_allowance," +
                    "social_security_system,philhealth,pag_ibig,withholding_tax,generated_by) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                for (java.util.Map<String, Object> r : records) {
                    ps.setString(1, (String) r.get("payslipNo"));
                    ps.setInt(2,    Integer.parseInt((String) r.get("employeeId")));
                    ps.setDate(3,   java.sql.Date.valueOf(startDate));
                    ps.setDate(4,   java.sql.Date.valueOf(endDate));
                    ps.setDouble(5,  toDouble(r.get("basicPay")));
                    ps.setInt(6,     toInt(r.get("daysWorked")));
                    ps.setDouble(7,  toDouble(r.get("overtimeHours")));
                    ps.setDouble(8,  toDouble(r.get("grossIncome")));
                    ps.setDouble(9,  toDouble(r.get("riceSubsidy")));
                    ps.setDouble(10, toDouble(r.get("phoneAllowance")));
                    ps.setDouble(11, toDouble(r.get("clothingAllowance")));
                    ps.setDouble(12, toDouble(r.get("sssDeduction")));
                    ps.setDouble(13, toDouble(r.get("philhealthDeduction")));
                    ps.setDouble(14, toDouble(r.get("pagibigDeduction")));
                    ps.setDouble(15, toDouble(r.get("taxDeduction")));
                    ps.setString(16, r.get("generatedBy") != null ? r.get("generatedBy").toString() : null);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            conn.commit();
            return true;
        } catch (Exception ex) {
            log.error("Error saving payroll transactions: " + ex.getMessage());
            return false;
        }
    }

    private static double toDouble(Object v) {
        if (v instanceof Double) return (Double) v;
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v == null) return 0.0;
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return 0.0; }
    }

    private static int toInt(Object v) {
        if (v instanceof Integer) return (Integer) v;
        if (v instanceof Number) return ((Number) v).intValue();
        if (v == null) return 0;
        try { return Integer.parseInt(v.toString()); } catch (Exception e) { return 0; }
    }

    /**
     * Returns count of employees on leave today (Approved or Sent leave covering today).
     */
    public static int getLeaveCountToday() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM leave_request WHERE start_date <= ? AND end_date >= ? AND status IN ('Approved','Sent')")) {
            java.sql.Date today = java.sql.Date.valueOf(java.time.LocalDate.now());
            ps.setDate(1, today);
            ps.setDate(2, today);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }}} catch (Exception ignored) { log.error("[DashboardDAO] " + ignored.getMessage()); }
        return 0;
    }

    // ── Login Lockout (DB-persisted) ──────────────────────────────────────────

    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static final int LOCKOUT_MINUTES     = 30;

    private static void ensureLoginAttemptsTable() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return;
            try (java.sql.Statement st = conn.createStatement()) {
                st.execute(
                    "CREATE TABLE IF NOT EXISTS login_attempts (" +
                    "  emp_id       VARCHAR(20) PRIMARY KEY," +
                    "  failed_count INT NOT NULL DEFAULT 0," +
                    "  locked_until DATETIME NULL" +
                    ")");
                // Schema migration: if the table already existed with a different column
                // name (e.g. employee_id), the SELECT will throw and we DROP + recreate.
                try {
                    st.execute("SELECT emp_id FROM login_attempts LIMIT 1");
                } catch (Exception schemaEx) {
                    st.execute("DROP TABLE IF EXISTS login_attempts");
                    st.execute(
                        "CREATE TABLE login_attempts (" +
                        "  emp_id       VARCHAR(20) PRIMARY KEY," +
                        "  failed_count INT NOT NULL DEFAULT 0," +
                        "  locked_until DATETIME NULL" +
                        ")");
                }
            }
        } catch (Exception ex) {
            log.error("Warning: could not ensure login_attempts table: " + ex.getMessage());
        }
    }

    /** Returns true if the account is currently locked out (locked_until > NOW()). */
    public static boolean isLockedOut(String empId) {
        ensureLoginAttemptsTable();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT 1 FROM login_attempts WHERE emp_id=? AND locked_until > NOW()")) {
            ps.setString(1, empId);
            return ps.executeQuery().next();
        } catch (Exception ex) { return false; }
    }

    /** Returns formatted unlock time string, e.g. "03:45 PM". */
    public static String getLockoutExpiry(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT DATE_FORMAT(locked_until,'%h:%i %p') FROM login_attempts WHERE emp_id=?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getString(1);
        }} catch (Exception ex) { /* ignore */ }
        return "";
    }

    /** Returns the current failed attempt count for an employee. */
    public static int getFailedAttemptCount(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "SELECT failed_count FROM login_attempts WHERE emp_id=?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }} catch (Exception ex) { /* ignore */ }
        return 0;
    }

    /** Records a failed login attempt; locks the account for LOCKOUT_MINUTES if MAX_FAILED_ATTEMPTS reached. */
    public static void recordFailedAttempt(String empId) {
        ensureLoginAttemptsTable();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "INSERT INTO login_attempts (emp_id, failed_count) VALUES (?, 1)" +
                 " ON DUPLICATE KEY UPDATE" +
                 "  failed_count = failed_count + 1," +
                 "  locked_until = CASE WHEN failed_count >= ? " +
                 "    THEN DATE_ADD(NOW(), INTERVAL ? MINUTE) ELSE locked_until END")) {
            ps.setString(1, empId);
            ps.setInt(2, MAX_FAILED_ATTEMPTS);
            ps.setInt(3, LOCKOUT_MINUTES);
            ps.executeUpdate();
        } catch (Exception ex) {
            log.error("Warning: could not record failed attempt: " + ex.getMessage());
        }
    }

    /** Resets failed attempt counter and clears any lockout on successful login. */
    public static void resetFailedAttempts(String empId) {
        ensureLoginAttemptsTable();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                 "INSERT INTO login_attempts (emp_id, failed_count, locked_until) VALUES (?, 0, NULL)" +
                 " ON DUPLICATE KEY UPDATE failed_count=0, locked_until=NULL")) {
            ps.setString(1, empId);
            ps.executeUpdate();
        } catch (Exception ex) {
            log.error("Warning: could not reset failed attempts: " + ex.getMessage());
        }
    }

    // ======================================================================
    // Methods migrated out of BaseDashboard (javafx layer) so that the UI
    // layer no longer contains direct JDBC code.
    // ======================================================================

    /** Runs ANALYZE TABLE on a single whitelisted table name. */
    public static boolean analyzeTable(String tableName) {
        if (tableName == null || !tableName.matches("[a-zA-Z_][a-zA-Z0-9_]*")) return false;
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return false;
            try (java.sql.Statement st = c.createStatement()) {
                st.execute("ANALYZE TABLE `" + tableName + "`");
            }
            return true;
        } catch (Exception ex) {
            log.error("Analyze error on " + tableName + ": " + ex.getMessage());
            return false;
        }
    }

    /**
     * Returns raw stats per table: {tableName, engine, rowCount, sizeBytes}.
     * Formatting is left to the caller.
     */
    public static java.util.List<String[]> getDbTableStats() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return rows;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "SELECT TABLE_NAME, ENGINE, " +
                "COALESCE(TABLE_ROWS,0) AS tbl_rows, " +
                "COALESCE(DATA_LENGTH+INDEX_LENGTH,0) AS tbl_size " +
                "FROM INFORMATION_SCHEMA.TABLES " +
                "WHERE TABLE_SCHEMA = DATABASE() " +
                "ORDER BY TABLE_NAME");
                 java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                        rs.getString("TABLE_NAME"),
                        rs.getString("ENGINE") != null ? rs.getString("ENGINE") : "\u2014",
                        String.valueOf(rs.getLong("tbl_rows")),
                        String.valueOf(rs.getLong("tbl_size"))
                    });
                }
            }
        } catch (Exception ex) {
            log.error("DB Admin loader error: " + ex.getMessage());
        }
        return rows;
    }

    /**
     * Runs ANALYZE/OPTIMIZE/CHECK/REPAIR on a whitelisted table identifier.
     * Returns the MySQL Msg_text or an error string.
     */
    public static String runDbTableOp(String op, String tableName) {
        boolean validOp = "ANALYZE".equals(op) || "OPTIMIZE".equals(op) ||
                          "CHECK".equals(op) || "REPAIR".equals(op);
        boolean validTable = tableName != null &&
                             tableName.matches("[a-zA-Z_][a-zA-Z0-9_]*");
        if (!validOp || !validTable) return "Invalid operation or table name";
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return "No connection";
            try (java.sql.Statement st = c.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(op + " TABLE `" + tableName + "`")) {
                if (rs.next()) {
                    String msg = rs.getString("Msg_text");
                    if (msg != null) return msg;
                }
            }
        } catch (Exception ex) {
            return "Error: " + ex.getMessage();
        }
        return "OK";
    }

    /** Deletes audit log entries older than 90 days. Returns rows deleted. */
    public static int purgeOldAuditLogs() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return 0;
            try (java.sql.Statement st = c.createStatement()) {
                return st.executeUpdate(
                    "DELETE FROM system_audit_log " +
                    "WHERE performed_at < DATE_SUB(NOW(), INTERVAL 90 DAY)");
            }
        } catch (Exception ex) {
            log.error("Audit purge error: " + ex.getMessage());
            return 0;
        }
    }

    /** Total row count of system_audit_log (0 on error). */
    public static int getAuditLogCount() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return 0;
            try (java.sql.Statement st = c.createStatement();
                 java.sql.ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM system_audit_log")) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception ex) {
            log.error("Audit count error: " + ex.getMessage());
        }
        return 0;
    }

    // ======================================================================
    // Employee Relations
    // ======================================================================

    public static void ensureEmployeeRelationsTable() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            try (java.sql.Statement st = c.createStatement()) { st.execute(
                "CREATE TABLE IF NOT EXISTS employee_relations (" +
                "  er_id          INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id         VARCHAR(20) NOT NULL," +
                "  er_type        VARCHAR(30) NOT NULL," +
                "  subject        VARCHAR(255) NOT NULL," +
                "  severity       VARCHAR(20)," +
                "  status         VARCHAR(20) DEFAULT 'Open'," +
                "  description    TEXT," +
                "  action_taken   TEXT," +
                "  logged_by      VARCHAR(20)," +
                "  logged_date    DATE DEFAULT (CURDATE())," +
                "  resolution_date DATE," +
                "  updated_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ")"); }
        } catch (Exception ex) {
            log.error("ensureEmployeeRelationsTable error: " + ex.getMessage());
        }
    }

    /**
     * Combined rows for the ER case table: employee_relations rows plus
     * payslip_dispute rows tagged "PD-<id>" and er_type "Pay Dispute".
     * Each row: {id, empName, type, subject, severity, status, date, description, actionOrAttachments, empId}
     */
    public static java.util.List<String[]> getEmployeeRelationsRows() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return rows;
            try (java.sql.Statement st1 = c.createStatement();
                 java.sql.ResultSet rs = st1.executeQuery(
                    "SELECT er.er_id, " +
                    "CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                    "er.er_type, er.subject, " +
                    "COALESCE(er.severity,'\u2014') AS severity, " +
                    "er.status, " +
                    "DATE_FORMAT(er.logged_date,'%Y-%m-%d') AS logged_date, " +
                    "er.description, er.action_taken, er.emp_id " +
                    "FROM employee_relations er " +
                    "JOIN employee e ON er.emp_id = e.emp_id " +
                    "ORDER BY er.logged_date DESC, er.er_id DESC")) {
                while (rs.next()) rows.add(new String[]{
                    String.valueOf(rs.getInt("er_id")),
                    rs.getString("emp_name"),
                    rs.getString("er_type"),
                    rs.getString("subject"),
                    rs.getString("severity"),
                    rs.getString("status"),
                    rs.getString("logged_date"),
                    rs.getString("description"),
                    rs.getString("action_taken"),
                    rs.getString("emp_id")
                });
            }
            try (java.sql.Statement st2 = c.createStatement();
                 java.sql.ResultSet rs2 = st2.executeQuery(
                    "SELECT pd.dispute_id, " +
                    "CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                    "pd.payslip_no, pd.reason, pd.status, " +
                    "DATE_FORMAT(pd.submitted_at,'%Y-%m-%d') AS submitted_at, " +
                    "pd.attachments, pd.emp_id " +
                    "FROM payslip_dispute pd " +
                    "JOIN employee e ON pd.emp_id = e.emp_id " +
                    "ORDER BY pd.submitted_at DESC, pd.dispute_id DESC")) {
                while (rs2.next()) rows.add(new String[]{
                    "PD-" + rs2.getInt("dispute_id"),
                    rs2.getString("emp_name"),
                    "Pay Dispute",
                    "Payslip: " + rs2.getString("payslip_no"),
                    "\u2014",
                    rs2.getString("status"),
                    rs2.getString("submitted_at"),
                    rs2.getString("reason"),
                    rs2.getString("attachments"),
                    rs2.getString("emp_id")
                });
            }
        } catch (Exception ex) {
            log.error("ER load error: " + ex.getMessage());
        }
        return rows;
    }

    public static void insertERCase(String empId, String type, String subject, String severity,
                                    String status, String description, String actionTaken,
                                    String loggedBy) {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "INSERT INTO employee_relations " +
                "(emp_id, er_type, subject, severity, status, description, " +
                "action_taken, logged_by, logged_date) " +
                "VALUES (?,?,?,?,?,?,?,?,CURDATE())")) {
            ps.setString(1, empId);   ps.setString(2, type);
            ps.setString(3, subject); ps.setString(4, "\u2014".equals(severity) ? null : severity);
            ps.setString(5, status);  ps.setString(6, description == null || description.isEmpty() ? null : description);
            ps.setString(7, actionTaken == null || actionTaken.isEmpty() ? null : actionTaken);
            ps.setString(8, loggedBy);
            ps.executeUpdate();
        }} catch (Exception ex) {
            log.error("ER save error: " + ex.getMessage());
        }
    }

    public static void updateERCase(String erId, String type, String subject, String severity,
                                    String status, String description, String actionTaken) {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "UPDATE employee_relations SET er_type=?, subject=?, " +
                "severity=?, status=?, description=?, action_taken=?, " +
                "resolution_date=CASE WHEN ? IN ('Resolved','Closed') " +
                "  THEN CURDATE() ELSE resolution_date END " +
                "WHERE er_id=?")) {
            ps.setString(1, type);   ps.setString(2, subject);
            ps.setString(3, "\u2014".equals(severity) ? null : severity);
            ps.setString(4, status); ps.setString(5, description == null || description.isEmpty() ? null : description);
            ps.setString(6, actionTaken == null || actionTaken.isEmpty() ? null : actionTaken);
            ps.setString(7, status); ps.setString(8, erId);
            ps.executeUpdate();
        }} catch (Exception ex) {
            log.error("ER save error: " + ex.getMessage());
        }
    }

    public static void updatePayDisputeStatus(int disputeId, String status, String resolutionNotes) {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "UPDATE payslip_dispute SET status=?, resolution_notes=?, " +
                "resolution_date=CASE WHEN ? IN ('Resolved','Rejected') " +
                "  THEN CURDATE() ELSE resolution_date END " +
                "WHERE dispute_id=?")) {
            ps.setString(1, status);
            ps.setString(2, resolutionNotes == null || resolutionNotes.isEmpty() ? null : resolutionNotes);
            ps.setString(3, status);
            ps.setInt(4, disputeId);
            ps.executeUpdate();
        }} catch (Exception ex) {
            log.error("Pay dispute save error: " + ex.getMessage());
        }
    }

    /** Per-status counts of an employee's ER cases: [open, inProgress, resolvedOrClosed]. */
    public static long[] getERStatusCounts(String empId) {
        long[] counts = new long[3];
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return counts;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "SELECT status, COUNT(*) AS cnt FROM employee_relations " +
                "WHERE emp_id=? GROUP BY status")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String s = rs.getString("status");
                    long n   = rs.getLong("cnt");
                    if ("Open".equals(s))                                counts[0]  = n;
                    else if ("In Progress".equals(s))                    counts[1]  = n;
                    else if ("Resolved".equals(s) || "Closed".equals(s)) counts[2] += n;
                }
            }}
        } catch (Exception ex) {
            log.error("ER status counts error: " + ex.getMessage());
        }
        return counts;
    }

    /**
     * ER case history for one employee. statusFilter "All" or null returns all.
     * Each row: {erId, type, subject, severity, status, loggedDate, actionTaken}
     */
    public static java.util.List<String[]> getERHistoryRows(String empId, String statusFilter) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        boolean filterStatus = statusFilter != null && !"All".equals(statusFilter);
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return rows;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                    "SELECT er_id, er_type, subject, " +
                    "COALESCE(severity,'\u2014'), status, " +
                    "DATE_FORMAT(logged_date,'%Y-%m-%d'), " +
                    "COALESCE(action_taken,'\u2014') " +
                    "FROM employee_relations WHERE emp_id=?" +
                    (filterStatus ? " AND er.status=?" : "") +
                    " ORDER BY logged_date DESC, er_id DESC")) {
                ps.setString(1, empId);
                if (filterStatus) ps.setString(2, statusFilter);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) rows.add(new String[]{
                        String.valueOf(rs.getInt(1)), rs.getString(2),
                        rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getString(6), rs.getString(7)
                    });
                }
            }
        } catch (Exception ex) {
            log.error("HR tab load error: " + ex.getMessage());
        }
        return rows;
    }

    // ======================================================================
    // Performance Reviews
    // ======================================================================

    public static void ensurePerformanceReviewsTable() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            try (java.sql.Statement st = c.createStatement()) { st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS performance_reviews (" +
                "  review_id          INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id             VARCHAR(20) NOT NULL," +
                "  reviewer_id        VARCHAR(20)," +
                "  review_period      VARCHAR(20)," +
                "  overall_rating     VARCHAR(30)," +
                "  attendance_score   INT DEFAULT 0," +
                "  productivity_score INT DEFAULT 0," +
                "  teamwork_score     INT DEFAULT 0," +
                "  comments           TEXT," +
                "  goals              TEXT," +
                "  review_status      VARCHAR(20) DEFAULT 'Submitted'," +
                "  reviewed_at        DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uq_emp_period (emp_id, review_period)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }
        } catch (Exception ex) {
            log.error("ensurePerformanceReviewsTable error: " + ex.getMessage());
        }
    }

    /**
     * Review table rows for a period.
     * Each row: {empId, empName, position, department, rating, status}
     */
    public static java.util.List<String[]> getPerformanceReviewRows(String period) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return rows;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "SELECT e.emp_id, " +
                "CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                "COALESCE(jp.position_name,'') AS pos, " +
                "COALESCE(d.department_name,'') AS dept, " +
                "COALESCE(pr.overall_rating,'\u2014') AS rating, " +
                "CASE WHEN pr.review_id IS NOT NULL " +
                "  THEN 'Reviewed' ELSE 'Pending' END AS status " +
                "FROM employee e " +
                "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                "LEFT JOIN department d ON e.department_id = d.department_id " +
                "LEFT JOIN performance_reviews pr " +
                "  ON e.emp_id = pr.emp_id AND pr.review_period = ? " +
                "ORDER BY e.last_name")) {
            ps.setString(1, period);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rows.add(new String[]{
                    rs.getString("emp_id"), rs.getString("emp_name"),
                    rs.getString("pos"),    rs.getString("dept"),
                    rs.getString("rating"), rs.getString("status")
                });
            }}
        } catch (Exception ex) {
            log.error("Error loading performance reviews: " + ex.getMessage());
        }
        return rows;
    }

    /** Department name of an employee, or null. */
    public static String getEmployeeDepartmentName(String empId) {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return null;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "SELECT d.department_name FROM employee e " +
                "JOIN department d ON e.department_id = d.department_id " +
                "WHERE e.emp_id = ?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }}
        } catch (Exception ex) {
            log.error("Department lookup error: " + ex.getMessage());
        }
        return null;
    }

    /**
     * Existing review for edit, or null.
     * Returns {overallRating, attendanceScore, productivityScore, teamworkScore, comments, goals}
     */
    public static String[] getPerformanceReview(String empId, String period) {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return null;
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                "SELECT overall_rating, attendance_score, productivity_score, " +
                "teamwork_score, comments, goals " +
                "FROM performance_reviews WHERE emp_id=? AND review_period=?")) {
            ps.setString(1, empId); ps.setString(2, period);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{
                        rs.getString("overall_rating"),
                        String.valueOf(rs.getInt("attendance_score")),
                        String.valueOf(rs.getInt("productivity_score")),
                        String.valueOf(rs.getInt("teamwork_score")),
                        rs.getString("comments"),
                        rs.getString("goals")
                    };
                }
            }}
        } catch (Exception ex) {
            log.error("Review load error: " + ex.getMessage());
        }
        return null;
    }

    public static void savePerformanceReview(boolean isEdit, String rating, int att, int prod,
                                             int team, String comments, String goals,
                                             String reviewerId, String empId, String period) {
        String sql = isEdit
            ? "UPDATE performance_reviews SET overall_rating=?," +
              " attendance_score=?, productivity_score=?, teamwork_score=?," +
              " comments=?, goals=?, reviewer_id=?, reviewed_at=NOW()" +
              " WHERE emp_id=? AND review_period=?"
            : "INSERT INTO performance_reviews" +
              " (overall_rating, attendance_score, productivity_score," +
              "  teamwork_score, comments, goals, reviewer_id, emp_id," +
              "  review_period) VALUES (?,?,?,?,?,?,?,?,?)";
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            try (java.sql.PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, rating);
            ps.setInt(2, att); ps.setInt(3, prod); ps.setInt(4, team);
            ps.setString(5, comments); ps.setString(6, goals);
            ps.setString(7, reviewerId);
            ps.setString(8, empId); ps.setString(9, period);
            ps.executeUpdate();
        }} catch (Exception ex) {
            log.error("Review save error: " + ex.getMessage());
        }
    }

    // ======================================================================
    // Payslip Approval
    // ======================================================================

    public static void ensurePayslipApprovalColumns() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return;
            try (java.sql.Statement st = conn.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'employee_payslip' AND COLUMN_NAME = 'approval_status'")) {
                rs.next();
                if (rs.getInt(1) == 0) {
                    try (java.sql.Statement s1 = conn.createStatement()) { s1.executeUpdate(
                        "ALTER TABLE employee_payslip ADD COLUMN approval_status VARCHAR(20) DEFAULT 'Pending'"); }
                    try (java.sql.Statement s2 = conn.createStatement()) { s2.executeUpdate(
                        "ALTER TABLE employee_payslip ADD COLUMN approved_by VARCHAR(100)"); }
                    try (java.sql.Statement s3 = conn.createStatement()) { s3.executeUpdate(
                        "ALTER TABLE employee_payslip ADD COLUMN approval_date DATETIME"); }
                }
            }
        } catch (Exception e) {
            log.error("ensurePayslipApprovalColumns: " + e.getMessage());
        }
    }

    /**
     * Payslip rows for the approval table.
     * Each row: {payslipNo, empId, employeeName, position, department, period, gross, net, generatedBy, approvalStatus, approvedBy}
     */
    public static java.util.List<String[]> getPayslipsForApproval() {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return list;
            try (java.sql.Statement st = conn.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(
                    "SELECT ep.payslip_no, ep.emp_id, ep.employee_name, ep.employee_position, ep.department, " +
                    "CONCAT(DATE_FORMAT(ep.period_start_date,'%b %d'),' - ',DATE_FORMAT(ep.period_end_date,'%b %d, %Y')) AS period, " +
                    "ep.gross_income, ep.take_home_pay, ep.generated_by, " +
                    "COALESCE(ep.approval_status,'Pending') AS approval_status, " +
                    "ep.approved_by " +
                    "FROM employee_payslip ep " +
                    "ORDER BY ep.period_end_date DESC, ep.employee_name ASC")) {
                while (rs.next()) {
                    list.add(new String[]{
                        rs.getString("payslip_no"),
                        rs.getString("emp_id"),
                        rs.getString("employee_name"),
                        rs.getString("employee_position"),
                        rs.getString("department"),
                        rs.getString("period"),
                        String.format("%.2f", rs.getDouble("gross_income")),
                        String.format("%.2f", rs.getDouble("take_home_pay")),
                        rs.getString("generated_by") != null ? rs.getString("generated_by") : "System",
                        rs.getString("approval_status"),
                        rs.getString("approved_by") != null ? rs.getString("approved_by") : ""
                    });
                }
            }
        } catch (Exception e) {
            log.error("getPayslipsForApproval: " + e.getMessage());
        }
        return list;
    }

    public static boolean applyPayslipApproval(String payslipNo, String empId, String status, String approver) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return false;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE employee_payslip SET approval_status=?, approved_by=?, approval_date=NOW() " +
                "WHERE payslip_no=? AND emp_id=?")) {
            ps.setString(1, status);
            ps.setString(2, approver);
            ps.setString(3, payslipNo);
            ps.setString(4, empId);
            return ps.executeUpdate() > 0;
        }} catch (Exception e) {
            log.error("applyPayslipApproval: " + e.getMessage());
            return false;
        }
    }

    // ======================================================================
    // IT Access Requests
    // ======================================================================

    public static void ensureAccessRequestTable() {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return;
            try (java.sql.Statement st = conn.createStatement()) { st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS it_access_request (" +
                "  request_id    INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id        VARCHAR(20)  NOT NULL," +
                "  employee_name VARCHAR(150)," +
                "  department    VARCHAR(100)," +
                "  system_name   VARCHAR(100) NOT NULL," +
                "  access_level  VARCHAR(50)  NOT NULL," +
                "  reason        TEXT," +
                "  status        VARCHAR(20)  NOT NULL DEFAULT 'Pending'," +
                "  requested_by  VARCHAR(100)," +
                "  requested_at  DATETIME     DEFAULT CURRENT_TIMESTAMP," +
                "  reviewed_by   VARCHAR(100)," +
                "  reviewed_at   DATETIME," +
                "  review_remarks TEXT" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"); }
        } catch (Exception e) {
            log.error("ensureAccessRequestTable: " + e.getMessage());
        }
    }

    /** Full name for an emp_id, falling back to the raw id on error. */
    public static String resolveEmployeeName(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return empId;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT CONCAT(first_name,' ',last_name) FROM employee WHERE emp_id=?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }}
        } catch (Exception e) {
            log.error("resolveEmployeeName: " + e.getMessage());
        }
        return empId;
    }

    /** Department name for an emp_id, empty string on error. */
    public static String resolveEmployeeDept(String empId) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return "";
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT d.department_name FROM employee e JOIN department d ON e.department_id=d.department_id WHERE e.emp_id=?")) {
            ps.setString(1, empId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }}
        } catch (Exception e) {
            log.error("resolveEmployeeDept: " + e.getMessage());
        }
        return "";
    }

    public static boolean submitAccessRequest(String empId, String empName, String dept,
                                              String system, String level, String reason, String requestedBy) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return false;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO it_access_request (emp_id, employee_name, department, system_name, access_level, reason, requested_by) " +
                "VALUES (?,?,?,?,?,?,?)")) {
            ps.setString(1, empId);
            ps.setString(2, empName);
            ps.setString(3, dept);
            ps.setString(4, system);
            ps.setString(5, level);
            ps.setString(6, reason);
            ps.setString(7, requestedBy);
            return ps.executeUpdate() > 0;
        }} catch (Exception e) {
            log.error("submitAccessRequest: " + e.getMessage());
            return false;
        }
    }

    /**
     * Access request rows. statusFilter "All" returns everything.
     * Each row: {requestId, employeeName, empId, department, system, level, reason, requestedBy, requestedAt, status, reviewedBy}
     */
    public static java.util.List<String[]> getAccessRequests(String statusFilter) {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return list;
            String sql = "SELECT request_id, employee_name, emp_id, department, system_name, access_level, reason, " +
                         "requested_by, requested_at, status, reviewed_by, review_remarks " +
                         "FROM it_access_request";
            if (!"All".equals(statusFilter)) sql += " WHERE status=?";
            sql += " ORDER BY requested_at DESC";
            try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
                if (!"All".equals(statusFilter)) ps.setString(1, statusFilter);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new String[]{
                            String.valueOf(rs.getInt("request_id")),
                            rs.getString("employee_name") != null ? rs.getString("employee_name") : rs.getString("emp_id"),
                            rs.getString("emp_id"),
                            rs.getString("department") != null ? rs.getString("department") : "",
                            rs.getString("system_name"),
                            rs.getString("access_level"),
                            rs.getString("reason") != null ? rs.getString("reason") : "",
                            rs.getString("requested_by") != null ? rs.getString("requested_by") : "",
                            rs.getString("requested_at") != null ? rs.getString("requested_at").toString().substring(0, 10) : "",
                            rs.getString("status"),
                            rs.getString("reviewed_by") != null ? rs.getString("reviewed_by") : ""
                        });
                    }
                }
            }
        } catch (Exception e) {
            log.error("loadAccessRequests: " + e.getMessage());
        }
        return list;
    }

    public static boolean applyAccessRequestDecision(String requestId, String status, String reviewer, String remarks) {
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return false;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE it_access_request SET status=?, reviewed_by=?, reviewed_at=NOW(), review_remarks=? WHERE request_id=?")) {
            ps.setString(1, status);
            ps.setString(2, reviewer);
            ps.setString(3, remarks);
            ps.setInt(4, Integer.parseInt(requestId));
            return ps.executeUpdate() > 0;
        }} catch (Exception e) {
            log.error("applyAccessRequestDecision: " + e.getMessage());
            return false;
        }
    }

    // ======================================================================
    // Budget Planning
    // ======================================================================

    /**
     * Per-department payroll aggregation for a year.
     * Each row: {department, headcount, gross, benefits, deductions, net} (raw numeric strings).
     */
    public static java.util.List<String[]> getDepartmentBudgetRows(int year) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        String deptSql =
            "SELECT d.department_name AS department, COUNT(DISTINCT p.emp_id) AS headcount, " +
            "  SUM(p.gross_income) AS gross, " +
            "  SUM(COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS benefits, " +
            "  SUM(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS deductions, " +
            "  SUM(p.gross_income - (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS net " +
            "FROM employee_payslip p " +
            "LEFT JOIN employee e ON p.emp_id=e.emp_id " +
            "LEFT JOIN department d ON e.department_id=d.department_id " +
            "WHERE YEAR(p.period_start_date)=? AND d.department_name IS NOT NULL " +
            "GROUP BY d.department_name ORDER BY gross DESC";
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (conn == null) return rows;
            try (java.sql.PreparedStatement ps = conn.prepareStatement(deptSql)) {
            ps.setInt(1, year);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                        rs.getString("department"),
                        String.valueOf(rs.getInt("headcount")),
                        String.valueOf(rs.getDouble("gross")),
                        String.valueOf(rs.getDouble("benefits")),
                        String.valueOf(rs.getDouble("deductions")),
                        String.valueOf(rs.getDouble("net"))
                    });
                }
            }}
        } catch (Exception ex) {
            log.error("Budget rows error: " + ex.getMessage());
        }
        return rows;
    }

}
