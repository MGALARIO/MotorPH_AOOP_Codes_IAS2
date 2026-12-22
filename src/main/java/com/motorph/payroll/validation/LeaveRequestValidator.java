package com.motorph.payroll.validation;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates leave request data before submission.
 * Checks dates, advance notice, duration, reason, and cancellation rules.
 */
public class LeaveRequestValidator {
    
    // Business rule constants
    private static final int MIN_ADVANCE_NOTICE_DAYS = 3;
    private static final int MAX_LEAVE_DURATION_DAYS = 30;
    private static final int MIN_LEAVE_DURATION_DAYS = 1;
    private static final int MAX_REASON_LENGTH = 500;
    
    /**
     * Validation result container
     */
    public static class ValidationResult {
        private boolean valid;
        private List<String> errors;
        private List<String> warnings;
        
        public ValidationResult() {
            this.valid = true;
            this.errors = new ArrayList<>();
            this.warnings = new ArrayList<>();
        }
        
        public boolean isValid() {
            return valid && errors.isEmpty();
        }
        
        public void setValid(boolean valid) {
            this.valid = valid;
        }
        
        public void addError(String error) {
            this.errors.add(error);
            this.valid = false;
        }
        
        public void addWarning(String warning) {
            this.warnings.add(warning);
        }
        
        public List<String> getErrors() {
            return java.util.Collections.unmodifiableList(errors);
        }
        
        public List<String> getWarnings() {
            return java.util.Collections.unmodifiableList(warnings);
        }
        
        public String getErrorMessage() {
            if (errors.isEmpty()) return "";
            return String.join("\n", errors);
        }
        
        public String getWarningMessage() {
            if (warnings.isEmpty()) return "";
            return String.join("\n", warnings);
        }
    }
    
    /** Validates a leave request. Returns errors/warnings in a ValidationResult. */
    public static ValidationResult validateLeaveRequest(
            String leaveType, 
            LocalDate startDate, 
            LocalDate endDate, 
            String reason) {
        
        ValidationResult result = new ValidationResult();
        
        // 1. Validate leave type
        if (leaveType == null || leaveType.trim().isEmpty()) {
            result.addError("Leave type is required.");
        } else if (!isValidLeaveType(leaveType)) {
            result.addError("Invalid leave type selected.");
        }
        
        // 2. Validate dates are not null
        if (startDate == null) {
            result.addError("Start date is required.");
        }
        if (endDate == null) {
            result.addError("End date is required.");
        }
        
        // If dates are null, cannot continue with date validations
        if (startDate == null || endDate == null) {
            return result;
        }
        
        // 3. Validate date logic
        LocalDate today = LocalDate.now();
        
        // Start date must be in the future
        if (startDate.isBefore(today)) {
            result.addError("Start date cannot be in the past.");
        }
        
        // End date must be on or after start date
        if (endDate.isBefore(startDate)) {
            result.addError("End date must be on or after start date.");
        }
        
        // 4. Validate advance notice (minimum 3 days)
        long daysUntilStart = ChronoUnit.DAYS.between(today, startDate);
        if (daysUntilStart < MIN_ADVANCE_NOTICE_DAYS) {
            result.addError(
                String.format("Leave requests must be submitted at least %d days in advance. " +
                             "You are requesting leave %d day(s) from now.",
                             MIN_ADVANCE_NOTICE_DAYS, daysUntilStart)
            );
        }
        
        // 5. Validate leave duration
        long leaveDuration = ChronoUnit.DAYS.between(startDate, endDate) + 1; // +1 to include both days
        
        if (leaveDuration < MIN_LEAVE_DURATION_DAYS) {
            result.addError("Leave duration must be at least 1 day.");
        }
        
        if (leaveDuration > MAX_LEAVE_DURATION_DAYS) {
            result.addError(
                String.format("Leave duration cannot exceed %d days. Requested: %d days.",
                             MAX_LEAVE_DURATION_DAYS, leaveDuration)
            );
        }
        
        // 6. Validate reason
        if (reason == null || reason.trim().isEmpty()) {
            result.addError("Reason for leave is required.");
        } else if (reason.length() > MAX_REASON_LENGTH) {
            result.addError(
                String.format("Reason cannot exceed %d characters. Current: %d characters.",
                             MAX_REASON_LENGTH, reason.length())
            );
        } else if (reason.trim().length() < 10) {
            result.addWarning("Please provide a more detailed reason for your leave request.");
        }
        
        // 7. Business day warnings
        if (startDate.getDayOfWeek() == DayOfWeek.SATURDAY || 
            startDate.getDayOfWeek() == DayOfWeek.SUNDAY) {
            result.addWarning("Leave start date falls on a weekend.");
        }
        
        // 8. Peak season warning (example: December)
        if (startDate.getMonthValue() == 12 || endDate.getMonthValue() == 12) {
            result.addWarning("Leave request falls during peak season (December). " +
                            "Approval may require additional review.");
        }
        
        // 9. Long duration warning
        if (leaveDuration > 14) {
            result.addWarning(
                String.format("You are requesting %d days of leave. " +
                             "Extended leave requests may require additional documentation.",
                             leaveDuration)
            );
        }
        
        return result;
    }
    
    /** Checks if a leave request can be cancelled based on status and timing. */
    public static ValidationResult validateCancellation(LocalDate startDate, String currentStatus) {
        ValidationResult result = new ValidationResult();
        
        // 1. Validate status allows cancellation
        if (currentStatus == null) {
            result.addError("Cannot determine leave status.");
            return result;
        }
        
        if (currentStatus.equals("Rejected")) {
            result.addError("Cannot cancel a leave request that has been rejected.");
            return result;
        }
        
        if (currentStatus.equals("Cancelled")) {
            result.addError("This leave request has already been cancelled.");
            return result;
        }
        
        // 2. Validate timing (must be 3+ days before start)
        if (startDate == null) {
            result.addError("Invalid leave start date.");
            return result;
        }
        
        LocalDate today = LocalDate.now();
        long daysUntilStart = ChronoUnit.DAYS.between(today, startDate);
        
        if (daysUntilStart < MIN_ADVANCE_NOTICE_DAYS) {
            result.addError(
                String.format("Leave can only be cancelled at least %d days before the start date. " +
                             "Your leave starts in %d day(s).",
                             MIN_ADVANCE_NOTICE_DAYS, daysUntilStart)
            );
        }
        
        if (startDate.isBefore(today)) {
            result.addError("Cannot cancel leave that has already started or passed.");
        }
        
        return result;
    }
    
    /**
     * Validate leave type against allowed types
     */
    private static boolean isValidLeaveType(String leaveType) {
        String[] validTypes = {
            "Sick Leave",
            "Vacation Leave",
            "Emergency Leave",
            "Maternity/Paternity Leave",
            "Bereavement Leave",
            "Other"
        };
        
        for (String validType : validTypes) {
            if (validType.equalsIgnoreCase(leaveType.trim())) {
                return true;
            }
        }
        return false;
    }
    
    /** Returns the number of working days (Mon-Fri) between two dates, inclusive. */
    public static int calculateWorkingDays(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return 0;
        }
        
        int workingDays = 0;
        LocalDate current = startDate;
        
        while (!current.isAfter(endDate)) {
            DayOfWeek dayOfWeek = current.getDayOfWeek();
            if (dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {
                workingDays++;
            }
            current = current.plusDays(1);
        }
        
        return workingDays;
    }
    
    /**
     * Validate employee ID
     */
    public static ValidationResult validateEmployeeId(String empId) {
        ValidationResult result = new ValidationResult();
        
        if (empId == null || empId.trim().isEmpty()) {
            result.addError("Employee ID is required.");
            return result;
        }
        
        try {
            int id = Integer.parseInt(empId);
            if (id <= 0) {
                result.addError("Invalid employee ID.");
            }
        } catch (NumberFormatException e) {
            result.addError("Employee ID must be a valid number.");
        }
        
        return result;
    }
    
    /**
     * Validate attachment filename
     */
    public static ValidationResult validateAttachment(String filename) {
        ValidationResult result = new ValidationResult();
        
        if (filename == null || filename.trim().isEmpty()) {
            // Attachment is optional
            return result;
        }
        
        // Validate file extension
        String[] allowedExtensions = {".pdf", ".jpg", ".jpeg", ".png", ".doc", ".docx"};
        boolean validExtension = false;
        
        for (String ext : allowedExtensions) {
            if (filename.toLowerCase().endsWith(ext)) {
                validExtension = true;
                break;
            }
        }
        
        if (!validExtension) {
            result.addError("Invalid file type. Allowed: PDF, JPG, PNG, DOC, DOCX");
        }
        
        // Validate filename length
        if (filename.length() > 255) {
            result.addError("Filename is too long (max 255 characters).");
        }
        
        return result;
    }
}
