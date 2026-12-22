package com.motorph.payroll.util;

import com.motorph.payroll.model.employee.Employee;

/**
 * Interface for payroll calculations.
 * StandardPayrollCalculator and EnhancedPayrollCalculator both implement this.
 */
public interface PayrollCalculator {

    /** Returns the employee's base monthly salary. */
    double calculateBasicSalary(Employee employee);

    /** Returns overtime pay based on hours worked beyond regular time. */
    double calculateOvertimePay(Employee employee, double overtimeHours);

    /** Returns the bonus amount for the employee. */
    double calculateBonus(Employee employee);

    /** Returns total deductions (tax, SSS, PhilHealth, Pag-IBIG, etc.). */
    double calculateDeductions(Employee employee);

    /** Returns net salary: (basic + overtime + bonus) - deductions. */
    default double calculateNetSalary(Employee employee, double overtimeHours) {
        double grossSalary = calculateBasicSalary(employee) +
                           calculateOvertimePay(employee, overtimeHours) +
                           calculateBonus(employee);
        return grossSalary - calculateDeductions(employee);
    }

    /** Returns a text breakdown of the payroll computation. */
    default String generatePayrollBreakdown(Employee employee, double overtimeHours) {
        StringBuilder breakdown = new StringBuilder();
        breakdown.append("Payroll Breakdown for ").append(employee.getFullName()).append("\n");
        breakdown.append("========================\n");
        breakdown.append("Basic Salary: ").append(calculateBasicSalary(employee)).append("\n");
        breakdown.append("Overtime Pay: ").append(calculateOvertimePay(employee, overtimeHours)).append("\n");
        breakdown.append("Bonus: ").append(calculateBonus(employee)).append("\n");
        breakdown.append("Gross Salary: ").append(
            calculateBasicSalary(employee) + calculateOvertimePay(employee, overtimeHours) + calculateBonus(employee)
        ).append("\n");
        breakdown.append("Deductions: ").append(calculateDeductions(employee)).append("\n");
        breakdown.append("Net Salary: ").append(calculateNetSalary(employee, overtimeHours)).append("\n");
        return breakdown.toString();
    }
}
