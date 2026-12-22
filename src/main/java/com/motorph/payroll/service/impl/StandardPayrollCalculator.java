package com.motorph.payroll.service.impl;

import com.motorph.payroll.model.employee.Employee;
import com.motorph.payroll.util.DeductionCalculator;
import com.motorph.payroll.util.PayrollCalculator;

/**
 * Standard payroll calculator using the official Philippine government
 * deduction schedules provided by the injected DeductionCalculator.
 */
public class StandardPayrollCalculator implements PayrollCalculator {

    private static final double WORKING_DAYS_PER_MONTH  = 22.0;
    private static final double WORKING_HOURS_PER_DAY   = 8.0;
    private static final double OVERTIME_RATE           = 1.25;
    private static final double RICE_SUBSIDY            = 1_500.0;
    private static final double PHONE_ALLOWANCE         =   500.0;
    private static final double CLOTHING_ALLOWANCE      =   500.0;

    private final DeductionCalculator deductionCalculator;

    public StandardPayrollCalculator(DeductionCalculator deductionCalculator) {
        this.deductionCalculator = deductionCalculator;
    }

    @Override
    public double calculateBasicSalary(Employee employee) {
        return employee.getBaseSalary();
    }

    @Override
    public double calculateOvertimePay(Employee employee, double overtimeHours) {
        double hourlyRate = employee.getBaseSalary() / (WORKING_DAYS_PER_MONTH * WORKING_HOURS_PER_DAY);
        return hourlyRate * overtimeHours * OVERTIME_RATE;
    }

    @Override
    public double calculateBonus(Employee employee) {
        return employee.calculateBonus();
    }

    @Override
    public double calculateDeductions(Employee employee) {
        return deductionCalculator.calculateTotal(employee.getBaseSalary());
    }

    /**
     * Computes net salary using just the basic salary (no overtime).
     */
    public double calculateNetSalary(Employee employee) {
        return calculateNetSalary(employee, 0);
    }

    /**
     * Computes net salary including standard non-taxable benefits.
     */
    public double calculateNetSalary(Employee employee, double overtimeHours, boolean includeBenefits) {
        double net = calculateNetSalary(employee, overtimeHours);
        return includeBenefits ? net + RICE_SUBSIDY + PHONE_ALLOWANCE + CLOTHING_ALLOWANCE : net;
    }
}
