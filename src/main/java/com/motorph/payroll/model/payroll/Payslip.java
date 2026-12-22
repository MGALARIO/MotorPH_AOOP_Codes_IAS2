package com.motorph.payroll.model.payroll;

import java.time.LocalDate;

/**
 * Enhanced Payslip model with validation and business methods
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class Payslip {
    private String payslipNo;
    private String employeeId;
    private String employeeName;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String position;
    private String department;
    private double monthlyRate;
    private double dailyRate;
    private int daysWorked;
    private double overtimeHours;
    private double basicIncome;
    private double overtimeIncome;
    private double grossIncome;
    private double riceSubsidy;
    private double phoneAllowance;
    private double clothingAllowance;
    private double totalAllowances;
    private double totalDeductions;
    private double takeHomePay;
    private String generatedBy;
    private String status;
    private LocalDate generatedDate;
    
    public Payslip() {
        this.generatedDate = LocalDate.now();
        this.status = "Draft";
    }
    
    public Payslip(String payslipNo, String employeeId, String employeeName, 
                   LocalDate periodStart, LocalDate periodEnd, String position, String department,
                   double monthlyRate, double dailyRate, int daysWorked, double overtimeHours) {
        setPayslipNo(payslipNo);
        setEmployeeId(employeeId);
        setEmployeeName(employeeName);
        setPeriod(periodStart, periodEnd);
        setPosition(position);
        setDepartment(department);
        setRates(monthlyRate, dailyRate);
        setWorkDetails(daysWorked, overtimeHours);
        calculateTotals();
        this.generatedDate = LocalDate.now();
        this.status = "Generated";
        this.generatedBy = "System";
    }
    
    public void setPayslipNo(String payslipNo) {
        if (payslipNo == null || payslipNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Payslip number cannot be null or empty");
        }
        this.payslipNo = payslipNo.trim();
    }
    
    public void setEmployeeId(String employeeId) {
        if (employeeId == null || employeeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee ID cannot be null or empty");
        }
        this.employeeId = employeeId.trim();
    }
    
    public void setEmployeeName(String employeeName) {
        if (employeeName == null || employeeName.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee name cannot be null or empty");
        }
        this.employeeName = employeeName.trim();
    }
    
    public void setPeriod(LocalDate periodStart, LocalDate periodEnd) {
        if (periodStart == null) {
            throw new IllegalArgumentException("Period start date cannot be null");
        }
        if (periodEnd == null) {
            throw new IllegalArgumentException("Period end date cannot be null");
        }
        if (periodEnd.isBefore(periodStart)) {
            throw new IllegalArgumentException("Period end date cannot be before start date");
        }
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
    }
    
    public void setPosition(String position) {
        if (position == null || position.trim().isEmpty()) {
            throw new IllegalArgumentException("Position cannot be null or empty");
        }
        this.position = position.trim();
    }
    
    public void setDepartment(String department) {
        if (department == null || department.trim().isEmpty()) {
            throw new IllegalArgumentException("Department cannot be null or empty");
        }
        this.department = department.trim();
    }
    
    public void setRates(double monthlyRate, double dailyRate) {
        if (monthlyRate < 0) {
            throw new IllegalArgumentException("Monthly rate cannot be negative");
        }
        if (dailyRate < 0) {
            throw new IllegalArgumentException("Daily rate cannot be negative");
        }
        this.monthlyRate = monthlyRate;
        this.dailyRate = dailyRate;
    }
    
    public void setWorkDetails(int daysWorked, double overtimeHours) {
        if (daysWorked < 0) {
            throw new IllegalArgumentException("Days worked cannot be negative");
        }
        if (daysWorked > 31) {
            throw new IllegalArgumentException("Days worked cannot exceed 31");
        }
        if (overtimeHours < 0) {
            throw new IllegalArgumentException("Overtime hours cannot be negative");
        }
        if (overtimeHours > 100) {
            throw new IllegalArgumentException("Overtime hours cannot exceed 100");
        }
        this.daysWorked = daysWorked;
        this.overtimeHours = overtimeHours;
    }
    
    private void calculateTotals() {
        // Pro-rated basic income based on actual days worked
        this.basicIncome = dailyRate * daysWorked;
        this.overtimeIncome = (dailyRate / 8) * overtimeHours * 1.25; // 1.25x overtime rate
        this.grossIncome = basicIncome + overtimeIncome;

        // Standard statutory allowances
        this.riceSubsidy = 500.00;
        this.phoneAllowance = 200.00;
        this.clothingAllowance = 300.00;
        this.totalAllowances = riceSubsidy + phoneAllowance + clothingAllowance;

        // Statutory deductions with contribution caps
        double sss = Math.min(grossIncome * 0.045, 900.00); // 4.5% SSS, max 900
        double philHealth = Math.min(grossIncome * 0.0275, 450.00); // 2.75% PhilHealth, max 450
        double pagIbig = Math.min(grossIncome * 0.02, 100.00); // 2% Pag-IBIG, max 100
        double withholdingTax = calculateWithholdingTax(grossIncome);

        this.totalDeductions = sss + philHealth + pagIbig + withholdingTax;
        this.takeHomePay = grossIncome + totalAllowances - totalDeductions;
    }
    
    private double calculateWithholdingTax(double taxableIncome) {
        // Simplified withholding tax calculation
        if (taxableIncome <= 20833) return 0;
        if (taxableIncome <= 33333) return (taxableIncome - 20833) * 0.20;
        if (taxableIncome <= 66667) return 2500 + (taxableIncome - 33333) * 0.25;
        if (taxableIncome <= 166667) return 10833 + (taxableIncome - 66667) * 0.30;
        if (taxableIncome <= 833333) return 40833 + (taxableIncome - 166667) * 0.32;
        return 200833 + (taxableIncome - 833333) * 0.35;
    }
    
    public double getEffectiveHourlyRate() {
        return monthlyRate / 160; // Assuming 160 working hours per month
    }
    
    public double getOvertimeRate() {
        return getEffectiveHourlyRate() * 1.25;
    }
    
    public double getDeductionRate() {
        return grossIncome > 0 ? (totalDeductions / grossIncome) * 100 : 0;
    }
    
    public boolean isValidPayslip() {
        return payslipNo != null && !payslipNo.isEmpty() &&
               employeeId != null && !employeeId.isEmpty() &&
               employeeName != null && !employeeName.isEmpty() &&
               takeHomePay >= 0;
    }
    
    public String getPayPeriod() {
        return periodStart.getMonth() + " " + periodStart.getYear();
    }
    
    public void setGeneratedBy(String generatedBy) {
        if (generatedBy == null || generatedBy.trim().isEmpty()) {
            throw new IllegalArgumentException("Generated by cannot be null or empty");
        }
        this.generatedBy = generatedBy.trim();
    }
    
    public void updateAllowances(double riceSubsidy, double phoneAllowance, double clothingAllowance) {
        if (riceSubsidy < 0) throw new IllegalArgumentException("Rice subsidy cannot be negative");
        if (phoneAllowance < 0) throw new IllegalArgumentException("Phone allowance cannot be negative");
        if (clothingAllowance < 0) throw new IllegalArgumentException("Clothing allowance cannot be negative");
        
        this.riceSubsidy = riceSubsidy;
        this.phoneAllowance = phoneAllowance;
        this.clothingAllowance = clothingAllowance;
        this.totalAllowances = riceSubsidy + phoneAllowance + clothingAllowance;
        this.takeHomePay = grossIncome + totalAllowances - totalDeductions;
    }
    
    public void updateDeductions(double sss, double philHealth, double pagIbig, double withholdingTax) {
        if (sss < 0) throw new IllegalArgumentException("SSS deduction cannot be negative");
        if (philHealth < 0) throw new IllegalArgumentException("PhilHealth deduction cannot be negative");
        if (pagIbig < 0) throw new IllegalArgumentException("Pag-IBIG deduction cannot be negative");
        if (withholdingTax < 0) throw new IllegalArgumentException("Withholding tax cannot be negative");
        
        this.totalDeductions = sss + philHealth + pagIbig + withholdingTax;
        this.takeHomePay = grossIncome + totalAllowances - totalDeductions;
    }
    
    public String getPayslipNo() { return payslipNo; }
    public String getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public String getPosition() { return position; }
    public String getDepartment() { return department; }
    public double getMonthlyRate() { return monthlyRate; }
    public void setMonthlyRate(double monthlyRate) { this.monthlyRate = monthlyRate; }
    public double getDailyRate() { return dailyRate; }
    public void setDailyRate(double dailyRate) { this.dailyRate = dailyRate; }
    public int getDaysWorked() { return daysWorked; }
    public void setDaysWorked(int daysWorked) { this.daysWorked = daysWorked; }
    public double getOvertimeHours() { return overtimeHours; }
    public void setOvertimeHours(double overtimeHours) { this.overtimeHours = overtimeHours; }
    public double getBasicIncome() { return basicIncome; }
    public void setBasicIncome(double basicIncome) { this.basicIncome = basicIncome; }
    public double getOvertimeIncome() { return overtimeIncome; }
    public void setOvertimeIncome(double overtimeIncome) { this.overtimeIncome = overtimeIncome; }
    public double getGrossIncome() { return grossIncome; }
    public void setGrossIncome(double grossIncome) { this.grossIncome = grossIncome; }
    public double getRiceSubsidy() { return riceSubsidy; }
    public void setRiceSubsidy(double riceSubsidy) { this.riceSubsidy = riceSubsidy; }
    public double getPhoneAllowance() { return phoneAllowance; }
    public void setPhoneAllowance(double phoneAllowance) { this.phoneAllowance = phoneAllowance; }
    public double getClothingAllowance() { return clothingAllowance; }
    public void setClothingAllowance(double clothingAllowance) { this.clothingAllowance = clothingAllowance; }
    public double getTotalAllowances() { return totalAllowances; }
    public void setTotalAllowances(double totalAllowances) { this.totalAllowances = totalAllowances; }
    public double getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(double totalDeductions) { this.totalDeductions = totalDeductions; }
    public double getTakeHomePay() { return takeHomePay; }
    public void setTakeHomePay(double takeHomePay) { this.takeHomePay = takeHomePay; }
    public String getGeneratedBy() { return generatedBy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getGeneratedDate() { return generatedDate; }
    public void setGeneratedDate(LocalDate generatedDate) { this.generatedDate = generatedDate; }
    
    @Override
    public String toString() {
        return "Payslip{" +
                "payslipNo='" + payslipNo + '\'' +
                ", employeeId='" + employeeId + '\'' +
                ", employeeName='" + employeeName + '\'' +
                ", payPeriod='" + getPayPeriod() + '\'' +
                ", takeHomePay=" + takeHomePay +
                ", status='" + status + '\'' +
                '}';
    }
}
