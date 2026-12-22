package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.AttendanceDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MySQL implementation of {@link AttendanceDAO}.
 *
 * <p>The SQL moved here verbatim out of {@code MySQLDatabaseConnection}
 * (which previously mixed connection management with every domain query).
 * No query logic was changed in the move.
 */
public class AttendanceDAOImpl implements AttendanceDAO {
    private static LocalDate localDate(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d != null ? d.toLocalDate() : null;
    }

    private static LocalTime localTime(ResultSet rs, String col) throws SQLException {
        java.sql.Time t = rs.getTime(col);
        return t != null ? t.toLocalTime() : null;
    }


    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AttendanceDAOImpl.class);

    private static final LocalTime STANDARD_START = LocalTime.of(8, 0, 0);
    private static final long STANDARD_LUNCH_MINUTES = 60;

    private final IDatabaseConnection databaseConnection;

    public AttendanceDAOImpl(IDatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    public AttendanceDAOImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public int getActualDaysWorked(String employeeId, LocalDate startDate, LocalDate endDate) {
        String query = "SELECT COUNT(*) as days_worked FROM attendance_record " +
                       "WHERE emp_id = ? AND date BETWEEN ? AND ?";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            stmt.setDate(2, java.sql.Date.valueOf(startDate));
            stmt.setDate(3, java.sql.Date.valueOf(endDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("days_worked");
            }
        } catch (Exception ignored) { log.error("[AttendanceDAOImpl] " + ignored.getMessage()); }
        return 0; // No attendance records means no days worked
    }

    @Override
    public double getActualOvertimeHours(String employeeId, LocalDate startDate, LocalDate endDate) {
        String query = "SELECT COALESCE(SUM(overtime_hours), 0) as total_overtime FROM attendance_record " +
                       "WHERE emp_id = ? AND date BETWEEN ? AND ?";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            stmt.setDate(2, java.sql.Date.valueOf(startDate));
            stmt.setDate(3, java.sql.Date.valueOf(endDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total_overtime");
            }
        } catch (Exception ignored) { log.error("[AttendanceDAOImpl] " + ignored.getMessage()); }
        return 0.0;
    }

    @Override
    public int getActualLateMinutes(String employeeId, LocalDate startDate, LocalDate endDate) {
        String query = "SELECT COALESCE(SUM(late_minutes), 0) as total_late FROM attendance_record " +
                       "WHERE emp_id = ? AND date BETWEEN ? AND ?";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, employeeId);
            stmt.setDate(2, java.sql.Date.valueOf(startDate));
            stmt.setDate(3, java.sql.Date.valueOf(endDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("total_late");
            }
        } catch (Exception ignored) { log.error("[AttendanceDAOImpl] " + ignored.getMessage()); }
        return 0;
    }

    @Override
    public boolean saveAttendanceRecord(String empId, LocalDate date,
                                        LocalTime clockIn,
                                        LocalTime clockOut,
                                        LocalTime lunchStart,
                                        LocalTime lunchEnd,
                                        LocalTime overbreak) {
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

        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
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
            log.error("[AttendanceDAOImpl] " + ignored.getMessage());
            return false;
        }
    }

    @Override
    public boolean saveAttendanceNote(String empId, LocalDate date, String notes) {
        String sql = "UPDATE attendance_record SET notes = ? " +
                     "WHERE emp_id = ? AND date = ?";
        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, notes);
            stmt.setInt(2,    Integer.parseInt(empId));
            stmt.setDate(3,   java.sql.Date.valueOf(date));
            return stmt.executeUpdate() > 0;
        } catch (Exception ignored) {
            log.error("[AttendanceDAOImpl] " + ignored.getMessage());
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

        // Stage 1: try the full query (includes columns added by SchemaMigrator)
        String fullSql =
            "SELECT date, time_in, break_out, break_in, time_out, over_break, " +
            "       overtime_hours, late_minutes, notes " +
            "FROM attendance_record " +
            "WHERE emp_id = ? " +
            "ORDER BY date DESC " +
            "LIMIT ?";

        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(fullSql)) {
            stmt.setInt(1, parsedId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("date",           localDate(rs, "date"));
                    row.put("time_in",        localTime(rs, "time_in"));
                    row.put("break_out",      localTime(rs, "break_out"));
                    row.put("break_in",       localTime(rs, "break_in"));
                    row.put("time_out",       localTime(rs, "time_out"));
                    row.put("over_break",     localTime(rs, "over_break"));
                    row.put("overtime_hours", rs.getDouble("overtime_hours"));
                    row.put("late_minutes",   rs.getInt("late_minutes"));
                    row.put("notes",          rs.getString("notes"));
                    records.add(row);
                }
            }
            return records; // success: return full results
        } catch (Exception ignored) { log.error("[AttendanceDAOImpl] " + ignored.getMessage()); }

        // Stage 2 fallback: basic query without the newly added columns
        // (columns may not exist yet if the migrator hasn't run successfully)
        String basicSql =
            "SELECT date, time_in, break_out, break_in, time_out, over_break " +
            "FROM attendance_record " +
            "WHERE emp_id = ? " +
            "ORDER BY date DESC " +
            "LIMIT ?";

        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(basicSql)) {
            stmt.setInt(1, parsedId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("date",           localDate(rs, "date"));
                    row.put("time_in",        localTime(rs, "time_in"));
                    row.put("break_out",      localTime(rs, "break_out"));
                    row.put("break_in",       localTime(rs, "break_in"));
                    row.put("time_out",       localTime(rs, "time_out"));
                    row.put("over_break",     localTime(rs, "over_break"));
                    // New columns absent; supply safe defaults so display still works
                    row.put("overtime_hours", 0.0);
                    row.put("late_minutes",   0);
                    row.put("notes",          null);
                    records.add(row);
                }
            }
        } catch (Exception basicEx) { log.error("[AttendanceDAOImpl] " + basicEx.getMessage()); }
        return records;
    }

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

        try (Connection conn = databaseConnection.getNewConnection();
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
                holiday.put("holidayDate", localDate(rs, "holiday_date"));
                holiday.put("holidayType", rs.getString("holiday_type"));
                holiday.put("isActive", rs.getBoolean("is_active"));
                holidays.add(holiday);
            }
        } catch (Exception ignored) { log.error("[AttendanceDAOImpl] " + ignored.getMessage()); }

        return holidays;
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

        try (Connection conn = databaseConnection.getNewConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setInt(1, Integer.parseInt(empId));
            stmt.setDate(2, java.sql.Date.valueOf(startDate));
            stmt.setDate(3, java.sql.Date.valueOf(endDate));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> record = new HashMap<>();
                record.put("attendanceId", rs.getInt("attendance_id"));
                record.put("empId", rs.getInt("emp_id"));
                record.put("holidayDate", localDate(rs, "holiday_date"));
                record.put("hoursWorked", rs.getDouble("hours_worked"));
                record.put("isWorked", rs.getBoolean("is_worked"));
                record.put("overtimeHours", rs.getDouble("overtime_hours"));
                record.put("holidayName", rs.getString("holiday_name"));
                record.put("holidayType", rs.getString("holiday_type"));
                attendance.add(record);
            }
        } catch (Exception ignored) { log.error("[AttendanceDAOImpl] " + ignored.getMessage()); }

        return attendance;
    }
}
