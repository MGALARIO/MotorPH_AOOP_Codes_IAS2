package com.motorph.payroll.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Data access interface for payroll transaction records.
 *
 * <p>Introduced so that {@code PayrollServiceImpl} no longer needs to call
 * {@code IDatabaseConnection} directly for payroll transaction data and
 * batch payroll saves. The three attendance-derived figures
 * (days worked, overtime hours, late minutes) are intentionally not part
 * of this interface &mdash; they are attendance data, not payroll data, and
 * are left as a direct {@code IDatabaseConnection} dependency pending a
 * dedicated {@code AttendanceDAO} (see Milestone 1 Design Log open
 * question on attendance persistence).
 */
public interface PayrollDAO {

    /** Returns employee data assembled for payroll processing within a date range. */
    List<Map<String, Object>> getEmployeeDataForPayroll(LocalDate startDate, LocalDate endDate) throws Exception;

    /** Returns payroll transaction records within a date range. */
    List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate) throws Exception;

    /** Replaces payroll transaction records for the given period with the supplied batch. */
    boolean savePayrollData(List<Map<String, Object>> payrollData, LocalDate startDate, LocalDate endDate) throws Exception;
}
