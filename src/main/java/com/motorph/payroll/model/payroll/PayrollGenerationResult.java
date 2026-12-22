package com.motorph.payroll.model.payroll;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Type-safe Payroll Generation Result
 * Encapsulates the status and summary data of a batch payroll run
 */
public class PayrollGenerationResult {
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private List<EmployeePayrollResult> payrollResults;
    private List<String> processedEmployees;
    private int totalEmployees;
    private double totalPayrollAmount;
    private boolean successful;
    private String message;
    
    public PayrollGenerationResult() {
        this.successful = false;
        this.payrollResults = new ArrayList<>();
        this.processedEmployees = new ArrayList<>();
    }
    
    public static class EmployeePayrollResult {
        private String employeeId;
        private String employeeName;
        private String position;
        private String department;
        private double basicSalary;
        private double overtimePay;
        private double allowances;
        private double deductions;
        private double netSalary;
        private String payslipNumber;
        private boolean generatedSuccessfully;
        private String errorMessage;
        
        public EmployeePayrollResult(String employeeId, String employeeName, String position, 
                                     String department, double basicSalary) {
            this.employeeId = employeeId;
            this.employeeName = employeeName;
            this.position = position;
            this.department = department;
            this.basicSalary = basicSalary;
            this.generatedSuccessfully = false;
        }
        
        public String getEmployeeId() { return employeeId; }
        public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
        
        public String getEmployeeName() { return employeeName; }
        public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }
        
        public double getBasicSalary() { return basicSalary; }
        public void setBasicSalary(double basicSalary) { this.basicSalary = basicSalary; }
        
        public double getOvertimePay() { return overtimePay; }
        public void setOvertimePay(double overtimePay) { this.overtimePay = overtimePay; }
        
        public double getAllowances() { return allowances; }
        public void setAllowances(double allowances) { this.allowances = allowances; }
        
        public double getDeductions() { return deductions; }
        public void setDeductions(double deductions) { this.deductions = deductions; }
        
        public double getNetSalary() { return netSalary; }
        public void setNetSalary(double netSalary) { this.netSalary = netSalary; }
        
        public String getPayslipNumber() { return payslipNumber; }
        public void setPayslipNumber(String payslipNumber) { this.payslipNumber = payslipNumber; }
        
        public boolean isGeneratedSuccessfully() { return generatedSuccessfully; }
        public void setGeneratedSuccessfully(boolean generatedSuccessfully) { this.generatedSuccessfully = generatedSuccessfully; }
        
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        
        public double getTotalCompensation() {
            return basicSalary + overtimePay + allowances;
        }
        
        @Override
        public String toString() {
            return "EmployeePayrollResult{" +
                    "employeeId='" + employeeId + '\'' +
                    ", employeeName='" + employeeName + '\'' +
                    ", netSalary=" + netSalary +
                    ", success=" + generatedSuccessfully +
                    '}';
        }
    }
    
    public void addEmployeeResult(EmployeePayrollResult result) {
        if (result == null) {
            throw new IllegalArgumentException("Employee payroll result cannot be null");
        }
        this.payrollResults.add(result);
        this.processedEmployees.add(result.getEmployeeId());
        
        // Update totals
        if (result.isGeneratedSuccessfully()) {
            this.totalPayrollAmount += result.getNetSalary();
        }
    }
    
    public void addSuccessfulEmployee(String employeeId, String employeeName, String position, 
                                      String department, double netSalary, String payslipNumber) {
        EmployeePayrollResult result = new EmployeePayrollResult(employeeId, employeeName, position, department, 0);
        result.setNetSalary(netSalary);
        result.setPayslipNumber(payslipNumber);
        result.setGeneratedSuccessfully(true);
        addEmployeeResult(result);
    }
    
    public void addFailedEmployee(String employeeId, String employeeName, String position, 
                                 String department, String errorMessage) {
        EmployeePayrollResult result = new EmployeePayrollResult(employeeId, employeeName, position, department, 0);
        result.setErrorMessage(errorMessage);
        result.setGeneratedSuccessfully(false);
        addEmployeeResult(result);
    }
    
    public List<EmployeePayrollResult> getSuccessfulResults() {
        return payrollResults.stream()
                .filter(EmployeePayrollResult::isGeneratedSuccessfully)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }
    
    public List<EmployeePayrollResult> getFailedResults() {
        return payrollResults.stream()
                .filter(result -> !result.isGeneratedSuccessfully())
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }
    
    public double getSuccessRate() {
        if (totalEmployees == 0) return 0.0;
        return (double) getSuccessfulResults().size() / totalEmployees * 100;
    }
    
    public void markAsSuccessful(String message) {
        this.successful = true;
        this.message = message;
        this.totalEmployees = payrollResults.size();
    }
    
    public void markAsFailed(String message) {
        this.successful = false;
        this.message = message;
        this.totalEmployees = payrollResults.size();
    }
    
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { 
        if (periodStart == null) {
            throw new IllegalArgumentException("Period start date cannot be null");
        }
        this.periodStart = periodStart; 
    }
    
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { 
        if (periodEnd == null) {
            throw new IllegalArgumentException("Period end date cannot be null");
        }
        if (periodStart != null && periodEnd.isBefore(periodStart)) {
            throw new IllegalArgumentException("Period end date cannot be before start date");
        }
        this.periodEnd = periodEnd; 
    }
    
    public List<EmployeePayrollResult> getPayrollResults() { 
        return Collections.unmodifiableList(payrollResults); 
    }
    
    public List<String> getProcessedEmployees() { 
        return Collections.unmodifiableList(processedEmployees); 
    }
    
    public int getTotalEmployees() { return totalEmployees; }
    public void setTotalEmployees(int totalEmployees) { 
        if (totalEmployees < 0) {
            throw new IllegalArgumentException("Total employees cannot be negative");
        }
        this.totalEmployees = totalEmployees; 
    }
    
    public double getTotalPayrollAmount() { return totalPayrollAmount; }
    public void setTotalPayrollAmount(double totalPayrollAmount) { 
        if (totalPayrollAmount < 0) {
            throw new IllegalArgumentException("Total payroll amount cannot be negative");
        }
        this.totalPayrollAmount = totalPayrollAmount; 
    }
    
    public boolean isSuccessful() { return successful; }
    public void setSuccessful(boolean successful) { this.successful = successful; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public int getSuccessfulCount() {
        return (int) getSuccessfulResults().size();
    }
    
    public int getFailedCount() {
        return (int) getFailedResults().size();
    }
    
    public double getAverageNetSalary() {
        List<EmployeePayrollResult> successful = getSuccessfulResults();
        if (successful.isEmpty()) return 0.0;
        return successful.stream()
                .mapToDouble(EmployeePayrollResult::getNetSalary)
                .average()
                .orElse(0.0);
    }
    
    @Override
    public String toString() {
        return "PayrollGenerationResult{" +
                "periodStart=" + periodStart +
                ", periodEnd=" + periodEnd +
                ", totalEmployees=" + totalEmployees +
                ", successfulCount=" + getSuccessfulCount() +
                ", failedCount=" + getFailedCount() +
                ", totalPayrollAmount=" + totalPayrollAmount +
                ", successRate=" + String.format("%.1f%%", getSuccessRate()) +
                ", successful=" + successful +
                ", message='" + message + '\'' +
                '}';
    }
}