package com.motorph.payroll.model.leave;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Domain model for Leave Request
 * Industry standard entity with proper encapsulation
 */
public class LeaveRequest {
    private Long requestId;
    private String employeeId;
    private String employeeName;
    private LeaveType leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private double daysRequested;
    private String reason;
    private String attachmentPath;
    private LeaveStatus status;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private String reviewedBy;
    private String reviewRemarks;

    public LeaveRequest() {}

    public LeaveRequest(String employeeId, String employeeName, LeaveType leaveType, 
                       LocalDate startDate, LocalDate endDate, double daysRequested, String reason) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.leaveType = leaveType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.daysRequested = daysRequested;
        this.reason = reason;
        this.status = LeaveStatus.SENT;
        this.submittedAt = LocalDateTime.now();
    }

    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public LeaveType getLeaveType() { return leaveType; }
    public void setLeaveType(LeaveType leaveType) { this.leaveType = leaveType; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public double getDaysRequested() { return daysRequested; }
    public void setDaysRequested(double daysRequested) { this.daysRequested = daysRequested; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getAttachmentPath() { return attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }

    public LeaveStatus getStatus() { return status; }
    public void setStatus(LeaveStatus status) { this.status = status; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }

    public String getReviewRemarks() { return reviewRemarks; }
    public void setReviewRemarks(String reviewRemarks) { this.reviewRemarks = reviewRemarks; }

    public boolean isSent() { return status == LeaveStatus.SENT; }
    public boolean isReceived() { return status == LeaveStatus.RECEIVED; }
    public boolean isApproved() { return status == LeaveStatus.APPROVED; }
    public boolean isRejected() { return status == LeaveStatus.REJECTED; }
    public boolean isCancelled() { return status == LeaveStatus.CANCELLED; }

    public boolean canBeReceived() { return isSent(); }
    public boolean canBeApproved() { return isReceived(); }
    public boolean canBeRejected() { return isReceived(); }
    public boolean canBeCancelled() { return isSent() || isReceived() || isApproved(); }

    @Override
    public String toString() {
        return "LeaveRequest{" +
                "requestId=" + requestId +
                ", employeeId='" + employeeId + '\'' +
                ", leaveType=" + leaveType +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", daysRequested=" + daysRequested +
                ", status=" + status +
                '}';
    }
}
