package com.motorph.payroll.model.payroll;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Result of batch payslip generation operation
 * Contains summary information for multiple employees
 */
public class BatchPayslipGenerationResult {
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private int totalEmployees;
    private int processedEmployees;
    private int successfulEmployees;
    private int failedEmployees;
    private boolean success;
    private String errorMessage;
    private List<Map<String, Object>> payslipData;
    
    public BatchPayslipGenerationResult() {
        this.success = false;
        this.totalEmployees = 0;
        this.processedEmployees = 0;
        this.successfulEmployees = 0;
        this.failedEmployees = 0;
    }
    
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate start) { this.periodStart = start; }
    
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate end) { this.periodEnd = end; }
    
    public int getTotalEmployees() { return totalEmployees; }
    public void setTotalEmployees(int total) { this.totalEmployees = total; }
    
    public int getProcessedEmployees() { return processedEmployees; }
    public void setProcessedEmployees(int processed) { this.processedEmployees = processed; }
    
    public int getSuccessfulEmployees() { return successfulEmployees; }
    public void setSuccessfulEmployees(int successful) { this.successfulEmployees = successful; }
    
    public int getFailedEmployees() { return failedEmployees; }
    public void setFailedEmployees(int failed) { this.failedEmployees = failed; }
    
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String error) { this.errorMessage = error; }
    
    public List<Map<String, Object>> getPayslipData() {
        return payslipData == null ? null : java.util.Collections.unmodifiableList(payslipData);
    }
    public void setPayslipData(List<Map<String, Object>> data) {
        this.payslipData = data == null ? null : new java.util.ArrayList<>(data);
    }
}
