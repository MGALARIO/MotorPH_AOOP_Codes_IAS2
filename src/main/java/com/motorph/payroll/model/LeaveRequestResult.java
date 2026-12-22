package com.motorph.payroll.model;

import com.motorph.payroll.model.leave.LeaveRequest;

/**
 * Result object for leave request submission operations
 */
public class LeaveRequestResult {
    private boolean success;
    private String message;
    private LeaveRequest leaveRequest;
    private String errorCode;

    private LeaveRequestResult(boolean success, String message, LeaveRequest leaveRequest, String errorCode) {
        this.success = success;
        this.message = message;
        this.leaveRequest = leaveRequest;
        this.errorCode = errorCode;
    }

    public static LeaveRequestResult success(LeaveRequest leaveRequest) {
        return new LeaveRequestResult(true, "Leave request submitted successfully", leaveRequest, null);
    }

    public static LeaveRequestResult success(LeaveRequest leaveRequest, String message) {
        return new LeaveRequestResult(true, message, leaveRequest, null);
    }

    public static LeaveRequestResult rejected(String reason) {
        return new LeaveRequestResult(false, reason, null, "REJECTED");
    }

    public static LeaveRequestResult error(String message, String errorCode) {
        return new LeaveRequestResult(false, message, null, errorCode);
    }

    public static LeaveRequestResult error(String message) {
        return new LeaveRequestResult(false, message, null, "ERROR");
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    @edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
        value = "EI_EXPOSE_REP",
        justification = "Result object intentionally exposes the request for caller use.")
    public LeaveRequest getLeaveRequest() { return leaveRequest; }
    public String getErrorCode() { return errorCode; }
    public boolean hasLeaveRequest() { return leaveRequest != null; }
    public boolean hasError() { return errorCode != null; }

    @Override
    public String toString() {
        return String.format("LeaveRequestResult{success=%s, message='%s', errorCode='%s'}",
                success, message, errorCode);
    }
}
