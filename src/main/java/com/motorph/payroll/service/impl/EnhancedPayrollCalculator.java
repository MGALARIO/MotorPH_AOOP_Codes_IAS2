package com.motorph.payroll.service.impl;

import com.motorph.payroll.model.employee.Employee;
import com.motorph.payroll.model.employee.Manager;
import com.motorph.payroll.util.PayrollCalculator;

/**
 * Enhanced payroll calculator with progressive tax rates and tiered benefit deductions.
 * Used for Manager-class employees; differs from StandardPayrollCalculator in how overtime,
 * government contributions, health insurance, and bonuses are calculated.
 */
public class EnhancedPayrollCalculator implements PayrollCalculator {
    
    // Progressive tax brackets
    private static final double[] TAX_BRACKETS = {0.10, 0.15, 0.20, 0.25, 0.30, 0.32, 0.35};
    private static final double[] TAX_THRESHOLDS = {10000, 20000, 40000, 80000, 160000, 320000, 640000};

    // Overtime rates
    private static final double OVERTIME_BASE_RATE   = 1.25;
    private static final double OVERTIME_HIGH_RATE   = 1.50;
    private static final double OVERTIME_DOUBLE_RATE = 2.00;
    private static final double OVERTIME_HIGH_THRESHOLD_HOURS   = 8;
    private static final double OVERTIME_DOUBLE_THRESHOLD_HOURS = 12;
    private static final double WORKING_HOURS_PER_MONTH = 160;

    // Government contribution rates and caps
    private static final double SSS_RATE             = 0.045;
    private static final double SSS_MAX              = 900;
    private static final double PHILHEALTH_RATE      = 0.025;
    private static final double PHILHEALTH_MAX       = 500;
    private static final double PAGIBIG_RATE         = 0.02;
    private static final double PAGIBIG_MAX          = 400;

    // Health insurance tiers (salary thresholds and amounts)
    private static final double PREMIUM_SALARY_THRESHOLD  = 50000;
    private static final double STANDARD_SALARY_THRESHOLD = 25000;
    private static final double PREMIUM_HEALTH_INSURANCE  = 1500;
    private static final double STANDARD_HEALTH_INSURANCE = 800;
    private static final double BASIC_HEALTH_INSURANCE    = 400;
    private static final double LIFE_INSURANCE            = 200;

    // Retirement fund rate
    private static final double RETIREMENT_FUND_RATE = 0.05;

    // Performance multiplier thresholds (years of service)
    private static final int    SENIOR_SERVICE_YEARS    = 10;
    private static final int    MIDCAREER_SERVICE_YEARS = 5;
    private static final int    ESTABLISHED_SERVICE_YEARS = 2;
    private static final double SENIOR_BONUS_MULTIPLIER    = 1.50;
    private static final double MIDCAREER_BONUS_MULTIPLIER = 1.25;
    private static final double ESTABLISHED_BONUS_MULTIPLIER = 1.10;
    
    @Override
    public double calculateBasicSalary(Employee employee) {
        if (employee instanceof Manager) {
            return ((Manager) employee).getPayrollBaseSalary();
        }
        return employee.getBaseSalary();
    }

    @Override
    public double calculateOvertimePay(Employee employee, double overtimeHours) {
        double baseForHourlyRate = employee.getBaseSalary();
        if (employee instanceof Manager) {
            baseForHourlyRate = ((Manager) employee).getPayrollBaseSalary();
        }
        double hourlyRate = baseForHourlyRate / WORKING_HOURS_PER_MONTH;

        double rate = OVERTIME_BASE_RATE;

        if (overtimeHours > OVERTIME_HIGH_THRESHOLD_HOURS) {
            rate = OVERTIME_HIGH_RATE;
        }
        if (overtimeHours > OVERTIME_DOUBLE_THRESHOLD_HOURS) {
            rate = OVERTIME_DOUBLE_RATE;
        }
        
        return hourlyRate * overtimeHours * rate;
    }
    
    @Override
    public double calculateBonus(Employee employee) {
        double baseBonus = employee.calculateBonus();
        
        double performanceMultiplier = calculatePerformanceMultiplier(employee);
        return baseBonus * performanceMultiplier;
    }
    
    @Override
    public double calculateDeductions(Employee employee) {
        double basicSalary = employee.getBaseSalary();
        if (employee instanceof Manager) {
            basicSalary = ((Manager) employee).getPayrollBaseSalary();
        }
        double deductions = 0;
        
        deductions += calculateProgressiveTax(basicSalary);
        deductions += calculateGovernmentContributions(basicSalary);
        deductions += calculateBenefitDeductions(employee);
        
        return deductions;
    }
    
    private double calculateProgressiveTax(double taxableIncome) {
        double tax = 0;
        double remainingIncome = taxableIncome;
        
        for (int i = 0; i < TAX_BRACKETS.length; i++) {
            if (remainingIncome <= TAX_THRESHOLDS[i]) {
                tax += remainingIncome * TAX_BRACKETS[i];
                break;
            } else {
                tax += TAX_THRESHOLDS[i] * TAX_BRACKETS[i];
                remainingIncome -= TAX_THRESHOLDS[i];
            }
        }
        
        return tax;
    }
    
    private double calculateGovernmentContributions(double basicSalary) {
        double sss      = Math.min(basicSalary * SSS_RATE,       SSS_MAX);
        double philhealth = Math.min(basicSalary * PHILHEALTH_RATE, PHILHEALTH_MAX);
        double pagibig  = Math.min(basicSalary * PAGIBIG_RATE,   PAGIBIG_MAX);
        
        return sss + philhealth + pagibig;
    }
    
    private double calculateBenefitDeductions(Employee employee) {
        double deductions = 0;
        
        // Health insurance based on salary tier
        double salaryForTier = employee.getBaseSalary();
        if (employee instanceof Manager) {
            salaryForTier = ((Manager) employee).getPayrollBaseSalary();
        }

        if (salaryForTier > PREMIUM_SALARY_THRESHOLD) {
            deductions += PREMIUM_HEALTH_INSURANCE;
        } else if (salaryForTier > STANDARD_SALARY_THRESHOLD) {
            deductions += STANDARD_HEALTH_INSURANCE;
        } else {
            deductions += BASIC_HEALTH_INSURANCE;
        }

        // Life insurance
        deductions += LIFE_INSURANCE;

        // Retirement fund (mandatory)
        deductions += salaryForTier * RETIREMENT_FUND_RATE;
        
        return deductions;
    }
    
    private double calculatePerformanceMultiplier(Employee employee) {
        // Performance multiplier based on years of service
        int yearsOfService = employee.getYearsOfService();
        
        if (yearsOfService >= SENIOR_SERVICE_YEARS) {
            return SENIOR_BONUS_MULTIPLIER;
        } else if (yearsOfService >= MIDCAREER_SERVICE_YEARS) {
            return MIDCAREER_BONUS_MULTIPLIER;
        } else if (yearsOfService >= ESTABLISHED_SERVICE_YEARS) {
            return ESTABLISHED_BONUS_MULTIPLIER;
        } else {
            return 1.0; // Standard bonus for new employees
        }
    }
}
