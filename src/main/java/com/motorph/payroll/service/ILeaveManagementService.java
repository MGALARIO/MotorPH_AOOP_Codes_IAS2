package com.motorph.payroll.service;

import com.motorph.payroll.model.leave.ApprovalResult;
import com.motorph.payroll.model.leave.LeaveRequestResult;
import com.motorph.payroll.model.leave.LeaveRequest;
import com.motorph.payroll.model.leave.LeaveType;

import java.time.LocalDate;
import java.util.List;

/**
 * Contract for all leave management operations.
 * Consumers depend on this abstraction rather than the concrete
 * LeaveManagementService, satisfying the Dependency Inversion Principle.
 */
public interface ILeaveManagementService {

    LeaveRequestResult applyForLeave(String employeeId, String employeeName,
                                     LeaveType leaveType,
                                     LocalDate startDate, LocalDate endDate,
                                     double daysRequested,
                                     String reason, String attachmentPath);

    ApprovalResult markAsReceived(Long requestId, String receiverName);

    ApprovalResult approveLeave(Long requestId, String approverId, String remarks);

    ApprovalResult rejectLeave(Long requestId, String rejectorId, String reason);

    ApprovalResult cancelLeave(Long requestId, String cancellerId);

    List<LeaveRequest> getEmployeeLeaveHistory(String employeeId, int year);

    List<LeaveRequest> getEmployeeLeaveHistory(String employeeId);

    List<LeaveRequest> getPendingApprovals();

    long getPendingLeaveCount();

    long getEmployeesOnLeaveToday();
}
