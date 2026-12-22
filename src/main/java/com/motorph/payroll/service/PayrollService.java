package com.motorph.payroll.service;

import com.motorph.payroll.model.payroll.PayrollSummaryReport;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Handles payroll business logic and data access abstraction
 */
public interface PayrollService {
    
    PayrollSummaryReport getPayrollSummary(LocalDate startDate, LocalDate endDate);

    PayrollSummaryReport generateMonthlySummaryReport(java.time.YearMonth month);

    List<Map<String, Object>> getEmployeeDataForPayroll(LocalDate startDate, LocalDate endDate);

    List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate);

    int getActualDaysWorked(String employeeId, LocalDate startDate, LocalDate endDate);
    double getActualOvertimeHours(String employeeId, LocalDate startDate, LocalDate endDate);
    int getActualLateMinutes(String employeeId, LocalDate startDate, LocalDate endDate);

    double calculateSSSDeduction(double basicSalary);
    double calculatePhilHealthDeduction(double basicSalary);
    double calculatePagIbigDeduction(double basicSalary);
    double calculateTaxDeduction(double taxableIncome);
    double calculateOvertimePay(double basicSalary, double overtimeHours);
    double calculateLateDeduction(double basicSalary, int lateMinutes);
    double calculateHolidayPay(String employeeId, LocalDate startDate,
                               LocalDate endDate, double dailyRate);

    boolean savePayrollData(List<Map<String, Object>> payrollData, LocalDate startDate, LocalDate endDate);
}
