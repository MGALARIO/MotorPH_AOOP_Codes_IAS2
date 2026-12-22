package com.motorph.payroll.service;

import com.motorph.payroll.model.payroll.BatchPayslipGenerationResult;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Interface for payslip generation, calculation, and retrieval.
 */
public interface PayslipService {

    /** Generates payslips for all employees within the given date range. */
    BatchPayslipGenerationResult generatePayslips(LocalDate startDate, LocalDate endDate);

    /** Returns payslip data for all employees in the given date range. */
    List<Map<String, Object>> getPayslipData(LocalDate startDate, LocalDate endDate);

    /** Saves a list of payslips to the database. Returns true if all saved successfully. */
    boolean savePayslips(List<Map<String, Object>> payslipData, LocalDate startDate, LocalDate endDate);

    /** Returns overtime pay based on hourly rate and hours worked. */
    double calculateOvertimePay(double hourlyRate, double overtimeHours);

    /** Returns gross income based on daily rate, days worked, and overtime hours. */
    double calculateGrossIncome(double dailyRate, int daysWorked, double overtimeHours);

    /** Returns true if the employee exists in the database. */
    boolean employeeExists(String employeeId);

    /** Returns a list of months that have payslip data for the employee in the given year. */
    List<String> getAvailablePayslipMonths(String employeeId, int year);

    /** Saves an individual payslip record to the database. */
    boolean savePayslipToDatabase(String payslipNo, String employeeId, String employeeName,
        LocalDate periodStart, LocalDate periodEnd, String position, String department,
        double monthlyRate, double dailyRate, int daysWorked, double overtime,
        double grossIncome, double totalBenefits, double totalDeductions, double takeHomePay,
        String generatedBy);

    /** Returns payslip data for a specific employee and period, or null if not found. */
    Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate);
    
    /** Returns all payslip records for the given employee, sorted by most recent. */
    List<Map<String, Object>> getEmployeePayslips(String employeeId);
    
    /** Returns a specific payslip by its number and employee ID. */
    Map<String, Object> getPayslipByNumber(String payslipNo, String employeeId);
    
    /** Saves a payslip dispute to the database. */
    boolean saveDisputeToDatabase(String payslipNo, String empId, String reason, List<String> attachments);
}
