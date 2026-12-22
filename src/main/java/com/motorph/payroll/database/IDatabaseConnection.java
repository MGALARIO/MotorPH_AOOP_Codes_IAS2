package com.motorph.payroll.database;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Interface for all database operations in the payroll system.
 * Used by services to run queries without depending on a specific database.
 */
public interface IDatabaseConnection {

    /** Returns a reusable connection from the pool. */
    Connection getConnection() throws Exception;

    /** Creates a fresh connection outside the pool. */
    Connection getNewConnection();

    /** Releases the current connection back to the pool. */
    void closeConnection();

    /** Checks username and password against the database. Returns user data map on success, null on failure. */
    Map<String, Object> authenticateUser(String username, String password);

    /** Returns all employee data as a map for the given employee ID. */
    Map<String, Object> getEmployeeData(String employeeId);

    /** Returns true if the employee ID exists in the database. */
    boolean employeeExists(String employeeId);

    /** Returns all payslip records for the given employee, sorted by most recent. */
    List<Map<String, Object>> getEmployeePayslips(String employeeId);

    /** Returns a specific payslip by its number and employee ID. */
    Map<String, Object> getPayslipByNumber(String payslipNo, String employeeId);

    /** Returns payslip data for an employee within a date range. */
    Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate);

    /** Returns a list of months (e.g., "January") that have payslip data for an employee in a given year. */
    List<String> getAvailablePayslipMonths(String employeeId, int year);

    // Payroll Data
    List<Map<String, Object>> getEmployeeDataForPayroll(LocalDate startDate, LocalDate endDate);
    List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate);

    // Payslip Generation
    List<Map<String, Object>> getPayslipDataForGeneration(LocalDate startDate, LocalDate endDate);
    boolean callGeneratePayslipProcedure(LocalDate startDate, LocalDate endDate);
    boolean createSamplePayslipData(String employeeId);

    // Payslip Save
    boolean savePayslipToDatabase(String payslipNo, String employeeId, String employeeName,
        LocalDate periodStart, LocalDate periodEnd, String position, String department,
        double monthlyRate, double dailyRate, int daysWorked, double overtime,
        double grossIncome, double totalBenefits, double totalDeductions, double takeHomePay,
        String generatedBy);

    // Attendance
    int getActualDaysWorked(String employeeId, LocalDate startDate, LocalDate endDate);
    double getActualOvertimeHours(String employeeId, LocalDate startDate, LocalDate endDate);
    int getActualLateMinutes(String employeeId, LocalDate startDate, LocalDate endDate);

    // Validation
    boolean hasAttendanceData(LocalDate startDate, LocalDate endDate);
    boolean hasEmployeeRates();
    boolean hasLeaveData(LocalDate startDate, LocalDate endDate);

    // Holiday Management
    List<Map<String, Object>> getHolidaysInPeriod(LocalDate startDate, LocalDate endDate);
    boolean isHoliday(LocalDate date);
    Map<String, Object> getHolidayDetails(LocalDate date);
    boolean recordHolidayWork(String empId, LocalDate holidayDate, double hoursWorked, double overtimeHours);
    List<Map<String, Object>> getHolidayWorkAttendance(String empId, LocalDate startDate, LocalDate endDate);

    // Attendance Log (clock-in/out persistence)
    /**
     * Ensures the attendance_record table has a UNIQUE constraint on (emp_id, date).
     * Safe to call on every app launch; skips if the key already exists.
     */
    void ensureAttendanceUniqueConstraint();

    /**
     * Insert or update a clock-in/out record for the given employee and date.
     * Null values for clockOut / lunchStart / lunchEnd are preserved (partial saves
     * happen after Clock In and after each lunch toggle so progress is not lost).
     *
     * @param empId      employee id (e.g. "10001")
     * @param date       attendance date
     * @param clockIn    time the employee clocked in, or null
     * @param clockOut   time the employee clocked out, or null
     * @param lunchStart time the lunch break started, or null
     * @param lunchEnd   time the lunch break ended, or null
     * @param overbreak  overbreak duration as a LocalTime (HH:mm:ss), or null
     * @return true if the record was saved successfully
     */
    boolean saveAttendanceRecord(String empId, LocalDate date,
                                 java.time.LocalTime clockIn,
                                 java.time.LocalTime clockOut,
                                 java.time.LocalTime lunchStart,
                                 java.time.LocalTime lunchEnd,
                                 java.time.LocalTime overbreak);

    /**
     * Fetch the most recent attendance records for the given employee.
     *
     * @param empId employee id (e.g. "10001")
     * @param limit max number of rows to return
     * @return list of maps with keys: date, time_in, break_out, break_in, time_out, over_break,
     *         overtime_hours, late_minutes, notes
     */
    List<Map<String, Object>> getAttendanceHistory(String empId, int limit);

    /**
     * Save or update the explanatory note for an attendance record.
     *
     * @param empId employee id (e.g. "10001")
     * @param date  the attendance date
     * @param notes the employee's explanation text
     * @return true if the record was updated
     */
    boolean saveAttendanceNote(String empId, LocalDate date, String notes);
}