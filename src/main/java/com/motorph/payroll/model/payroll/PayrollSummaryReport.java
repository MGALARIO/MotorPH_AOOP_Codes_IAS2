package com.motorph.payroll.model.payroll;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PayrollSummaryReport {
    private String reportId;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private YearMonth reportPeriod;
    private LocalDateTime generatedAt;
    private String generatedBy;
    private int totalEmployees;
    private double totalGrossPayroll;
    private double totalNetPayroll;
    private double totalDeductions;
    private List<DepartmentSummary> departmentSummaries = new ArrayList<>();
    private List<EmployeePayrollSummary> employeeSummaries = new ArrayList<>();

    public void setReportId(String id) { this.reportId = id; }
    public String getReportId() { return reportId; }

    public void setPeriodStart(LocalDate start) { this.periodStart = start; }
    public void setPeriodEnd(LocalDate end) { this.periodEnd = end; }
    public LocalDate getPeriodStart() { return periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }

    public void setReportPeriod(YearMonth period) { this.reportPeriod = period; }
    public YearMonth getReportPeriod() { return reportPeriod; }
    public void setGeneratedAt(LocalDateTime time) { this.generatedAt = time; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedBy(String user) { this.generatedBy = user; }
    public String getGeneratedBy() { return generatedBy; }

    public void setTotalEmployees(int count) { this.totalEmployees = count; }
    public int getTotalEmployees() { return totalEmployees; }
    
    public void setTotalGrossPayroll(double amount) { this.totalGrossPayroll = amount; }
    public double getTotalGrossPayroll() { return totalGrossPayroll; }
    
    public void setTotalNetPayroll(double amount) { this.totalNetPayroll = amount; }
    public double getTotalNetPayroll() { return totalNetPayroll; }
    
    public void setTotalDeductions(double amount) { this.totalDeductions = amount; }
    public double getTotalDeductions() { return totalDeductions; }
    
    // Missing methods that were referenced
    public void setTotalGrossPay(double amount) { this.totalGrossPayroll = amount; }
    public double getTotalGrossPay() { return totalGrossPayroll; }
    
    public void setTotalNetPay(double amount) { this.totalNetPayroll = amount; }
    public double getTotalNetPay() { return totalNetPayroll; }
    
    public double getAverageGrossSalary() { 
        return totalEmployees > 0 ? totalGrossPayroll / totalEmployees : 0; 
    }
    
    public void setAverageGrossSalary(double amount) { /* calculated field */ }
    
    public double getAverageNetSalary() { 
        return totalEmployees > 0 ? totalNetPayroll / totalEmployees : 0; 
    }
    
    public void setAverageNetSalary(double amount) { /* calculated field */ }

    public List<DepartmentSummary> getDepartmentSummaries() { 
        return Collections.unmodifiableList(departmentSummaries); // Defensive copy
    }
    public void setDepartmentSummaries(List<DepartmentSummary> summaries) { 
        if (summaries == null) {
            this.departmentSummaries = new ArrayList<>();
        } else {
            this.departmentSummaries = new ArrayList<>(summaries); // Defensive copy
        }
    }
    
    public List<EmployeePayrollSummary> getEmployeeSummaries() { 
        return Collections.unmodifiableList(employeeSummaries); // Defensive copy
    }
    public void setEmployeeSummaries(List<EmployeePayrollSummary> summaries) { 
        if (summaries == null) {
            this.employeeSummaries = new ArrayList<>();
        } else {
            this.employeeSummaries = new ArrayList<>(summaries); // Defensive copy
        }
    }

    // Inner Classes
    public static class DepartmentSummary {
        private String departmentName;
        private int employeeCount;
        private double totalNetPay;
        private double totalGrossPay;
        private double totalDeductions;

        public String getDepartmentName() { return departmentName; }
        public void setDepartmentName(String name) { this.departmentName = name; }
        
        public int getEmployeeCount() { return employeeCount; }
        public void setEmployeeCount(int count) { this.employeeCount = count; }
        
        public double getTotalNetPay() { return totalNetPay; }
        public void setTotalNetPay(double amount) { this.totalNetPay = amount; }
        
        public double getTotalGrossPay() { return totalGrossPay; }
        public void setTotalGrossPay(double amount) { this.totalGrossPay = amount; }
        
        public double getTotalDeductions() { return totalDeductions; }
        public void setTotalDeductions(double amount) { this.totalDeductions = amount; }
    }

    public static class EmployeePayrollSummary {
        private String employeeId;
        private String employeeName;
        private String department;
        private String position;
        private double grossIncome;
        private double netIncome;
        private double totalDeductions;
        private String payslipStatus;

        public String getEmployeeId() { return employeeId; }
        public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
        
        public String getEmployeeName() { return employeeName; }
        public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
        
        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public double getGrossIncome() { return grossIncome; }
        public void setGrossIncome(double grossIncome) { this.grossIncome = grossIncome; }
        
        public double getNetIncome() { return netIncome; }
        public void setNetIncome(double netIncome) { this.netIncome = netIncome; }
        
        public double getTotalDeductions() { return totalDeductions; }
        public void setTotalDeductions(double totalDeductions) { this.totalDeductions = totalDeductions; }
        
        public String getPayslipStatus() { return payslipStatus; }
        public void setPayslipStatus(String payslipStatus) { this.payslipStatus = payslipStatus; }
    }
}