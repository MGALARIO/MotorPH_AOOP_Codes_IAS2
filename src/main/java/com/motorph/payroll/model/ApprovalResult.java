package com.motorph.payroll.model;

import com.motorph.payroll.model.leave.LeaveRequest;

/**
 * Result object for leave approval operations
 */
public class ApprovalResult {
    private boolean success;
    private String message;
    private LeaveRequest leaveRequest;
    private String approverId;
    private String errorCode;

    private ApprovalResult(boolean success, String message, LeaveRequest leaveRequest, String approverId, String errorCode) {
        this.success = success;
        this.message = message;
        this.leaveRequest = leaveRequest;
        this.approverId = approverId;
        this.errorCode = errorCode;
    }

    public static ApprovalResult success(LeaveRequest leaveRequest, String approverId) {
        return new ApprovalResult(true, "Leave request approved successfully", leaveRequest, approverId, null);
    }

    public static ApprovalResult success(LeaveRequest leaveRequest, String approverId, String message) {
        return new ApprovalResult(true, message, leaveRequest, approverId, null);
    }

    public static ApprovalResult failed(String reason) {
        return new ApprovalResult(false, reason, null, null, "FAILED");
    }

    public static ApprovalResult failed(String reason, String errorCode) {
        return new ApprovalResult(false, reason, null, null, errorCode);
    }

    public static ApprovalResult error(String message, String errorCode) {
        return new ApprovalResult(false, message, null, null, errorCode);
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    @edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
        value = "EI_EXPOSE_REP",
        justification = "Result object intentionally exposes the request for caller use.")
    public LeaveRequest getLeaveRequest() { return leaveRequest; }
    public String getApproverId() { return approverId; }
    public String getErrorCode() { return errorCode; }
    public boolean hasLeaveRequest() { return leaveRequest != null; }
    public boolean hasError() { return errorCode != null; }

    @Override
    public String toString() {
        return String.format("ApprovalResult{success=%s, message='%s', approverId='%s', errorCode='%s'}",
                success, message, approverId, errorCode);
    }
}
