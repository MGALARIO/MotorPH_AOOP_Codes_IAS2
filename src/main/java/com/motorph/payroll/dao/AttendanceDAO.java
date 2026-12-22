package com.motorph.payroll.dao;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Data access interface for attendance records and holiday attendance.
 *
 * <p>Introduced so that services and dashboards no longer call
 * {@code IDatabaseConnection} directly for attendance-derived data
 * (days worked, overtime hours, late minutes, clock events, holiday
 * work). This closes the gap noted in {@code EmployeeServiceImpl} and
 * {@code PayrollServiceImpl} where attendance queries had no dedicated
 * persistence owner.
 */
public interface AttendanceDAO {

    /** Counts attendance days for an employee within a date range. */
    int getActualDaysWorked(String employeeId, LocalDate startDate, LocalDate endDate);

    /** Sums overtime hours for an employee within a date range. */
    double getActualOvertimeHours(String employeeId, LocalDate startDate, LocalDate endDate);

    /** Sums late minutes for an employee within a date range. */
    int getActualLateMinutes(String employeeId, LocalDate startDate, LocalDate endDate);

    /** Inserts or updates a daily attendance record (clock in/out, lunch, overbreak). */
    boolean saveAttendanceRecord(String empId, LocalDate date,
                                 LocalTime clockIn, LocalTime clockOut,
                                 LocalTime lunchStart, LocalTime lunchEnd,
                                 LocalTime overbreak);

    /** Saves a free-text note on an attendance record. */
    boolean saveAttendanceNote(String empId, LocalDate date, String notes);

    /** Returns recent attendance rows for an employee, most recent first. */
    List<Map<String, Object>> getAttendanceHistory(String empId, int limit);

    /** Returns active holidays within a date range. */
    List<Map<String, Object>> getHolidaysInPeriod(LocalDate startDate, LocalDate endDate);

    /** Returns holiday work attendance rows for an employee within a date range. */
    List<Map<String, Object>> getHolidayWorkAttendance(String empId, LocalDate startDate, LocalDate endDate);
}
