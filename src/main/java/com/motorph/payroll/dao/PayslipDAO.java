package com.motorph.payroll.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Data access interface for payslip records.
 *
 * <p>This interface formalizes the persistence boundary for payslips that
 * was previously implicit: {@code PayslipServiceImpl} called
 * {@code IDatabaseConnection} directly for every payslip-related read and
 * write. Introducing {@code PayslipDAO} gives payslip persistence a single,
 * explicitly named owner, consistent with how {@link EmployeeDAO}
 * and {@link LeaveRequestDAO} already own persistence for their respective entities.
 *
 * <p>This corrects a gap identified during Milestone 2 readiness review:
 * the Milestone 1 Persistence Design Revision Log stated that
 * "PayslipDAOImpl owns all payslip persistence," but no such class existed
 * in the codebase prior to this interface being introduced.
 */
public interface PayslipDAO {

    /** Returns payslip data assembled for batch payslip generation within a date range. */
    List<Map<String, Object>> getPayslipDataForGeneration(LocalDate startDate, LocalDate endDate) throws Exception;

    /** Returns true if the given employee ID exists. */
    boolean employeeExists(String employeeId) throws Exception;

    /** Returns the months that have existing payslip data for an employee in a given year. */
    List<String> getAvailablePayslipMonths(String employeeId, int year) throws Exception;

    /** Persists a newly generated payslip. */
    boolean save(String payslipNo, String employeeId, String employeeName,
                 LocalDate periodStart, LocalDate periodEnd, String position, String department,
                 double monthlyRate, double dailyRate, int daysWorked, double overtime,
                 double grossIncome, double totalBenefits, double totalDeductions, double takeHomePay,
                 String generatedBy) throws Exception;

    /** Returns payslip data for one employee within a date range, as a single map. */
    Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate) throws Exception;

    /** Returns all payslips for the given employee, most recent first. */
    List<Map<String, Object>> findByEmployeeId(String employeeId) throws Exception;

    /** Returns a specific payslip by its payslip number and employee ID. */
    Map<String, Object> findByPayslipNumber(String payslipNo, String employeeId) throws Exception;

    /** Records a payslip dispute filed by an employee. */
    boolean saveDispute(String payslipNo, String employeeId, String reason, List<String> attachments) throws Exception;
}
