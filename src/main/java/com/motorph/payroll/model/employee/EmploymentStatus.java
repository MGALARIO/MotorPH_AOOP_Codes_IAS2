package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * Employment Status model for tracking employee status changes
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class EmploymentStatus {
    private String employeeId;
    private String status; // PROBATIONARY, REGULAR, TERMINATED, ON_LEAVE
    private LocalDate effectiveDate;
    private LocalDate probationEndDate;
    private String reason;
    private String approvedBy;
    private LocalDate approvalDate;
    private boolean isFinal; // Once REGULAR, cannot revert to PROBATIONARY
    
    public EmploymentStatus(String employeeId, String status, LocalDate effectiveDate, 
                           LocalDate probationEndDate, String reason, String approvedBy) {
        setEmployeeId(employeeId);
        setStatus(status, effectiveDate);
        setProbationEndDate(probationEndDate);
        setReason(reason);
        setApprovedBy(approvedBy);
        this.approvalDate = LocalDate.now();
        this.isFinal = "REGULAR".equals(status);
    }
    
    public String getEmployeeId() {
        return employeeId;
    }
    
    public void setEmployeeId(String employeeId) {
        if (employeeId == null || employeeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee ID cannot be null or empty");
        }
        this.employeeId = employeeId.trim();
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status, LocalDate effectiveDate) {
        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException("Status cannot be null or empty");
        }
        
        String upperStatus = status.toUpperCase().trim();
        String[] validStatuses = {"PROBATIONARY", "REGULAR", "TERMINATED", "ON_LEAVE", "ACTIVE", "INACTIVE"};
        
        boolean isValid = false;
        for (String validStatus : validStatuses) {
            if (validStatus.equals(upperStatus)) {
                isValid = true;
                break;
            }
        }
        
        if (!isValid) {
            throw new IllegalArgumentException("Invalid status. Must be: PROBATIONARY, REGULAR, TERMINATED, ON_LEAVE, ACTIVE, or INACTIVE");
        }
        
        // Security validation: Cannot revert from REGULAR to PROBATIONARY
        if (this.isFinal && "PROBATIONARY".equals(upperStatus)) {
            throw new SecurityException("SECURITY VIOLATION: Cannot revert from REGULAR to PROBATIONARY status. This action is permanently blocked.");
        }
        
        this.status = upperStatus;
        this.effectiveDate = effectiveDate;
        
        // Mark as final if becoming REGULAR
        if ("REGULAR".equals(upperStatus)) {
            this.isFinal = true;
        }
    }
    
    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }
    
    public void setEffectiveDate(LocalDate effectiveDate) {
        if (effectiveDate == null) {
            throw new IllegalArgumentException("Effective date cannot be null");
        }
        if (effectiveDate.isAfter(LocalDate.now().plusDays(30))) {
            throw new IllegalArgumentException("Effective date cannot be more than 30 days in the future");
        }
        this.effectiveDate = effectiveDate;
    }
    
    public LocalDate getProbationEndDate() {
        return probationEndDate;
    }
    
    public void setProbationEndDate(LocalDate probationEndDate) {
        // Only allow probation end date for PROBATIONARY status
        if ("PROBATIONARY".equals(this.status) && probationEndDate != null) {
            if (probationEndDate.isBefore(effectiveDate)) {
                throw new IllegalArgumentException("Probation end date cannot be before effective date");
            }
            if (probationEndDate.isAfter(effectiveDate.plusYears(1))) {
                throw new IllegalArgumentException("Probation period cannot exceed 1 year");
            }
        }
        this.probationEndDate = probationEndDate;
    }
    
    public String getReason() {
        return reason;
    }
    
    public void setReason(String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Reason cannot be null or empty");
        }
        if (reason.length() > 500) {
            throw new IllegalArgumentException("Reason cannot exceed 500 characters");
        }
        this.reason = reason.trim();
    }
    
    public String getApprovedBy() {
        return approvedBy;
    }
    
    public void setApprovedBy(String approvedBy) {
        if (approvedBy == null || approvedBy.trim().isEmpty()) {
            throw new IllegalArgumentException("Approved by cannot be null or empty");
        }
        this.approvedBy = approvedBy.trim();
    }
    
    public LocalDate getApprovalDate() {
        return approvalDate;
    }
    
    public boolean isFinal() {
        return isFinal;
    }
    
    public boolean isProbationary() {
        return "PROBATIONARY".equals(this.status);
    }
    
    public boolean isRegular() {
        return "REGULAR".equals(this.status);
    }
    
    public boolean isActive() {
        return "ACTIVE".equals(this.status) || "REGULAR".equals(this.status);
    }
    
    public boolean canTransitionTo(String newStatus) {
        if (this.isFinal && "PROBATIONARY".equals(newStatus.toUpperCase())) {
            return false; // Cannot revert from REGULAR to PROBATIONARY
        }
        return true;
    }
    
    public int getProbationDaysRemaining() {
        if (!isProbationary() || probationEndDate == null) {
            return 0;
        }
        return (int) java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), probationEndDate);
    }
    
    @Override
    public String toString() {
        return "EmploymentStatus{" +
                "employeeId='" + employeeId + '\'' +
                ", status='" + status + '\'' +
                ", effectiveDate=" + effectiveDate +
                ", probationEndDate=" + probationEndDate +
                ", isFinal=" + isFinal +
                '}';
    }
}
