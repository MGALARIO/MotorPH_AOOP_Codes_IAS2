package com.motorph.payroll.service;

import com.motorph.payroll.model.leave.ApprovalResult;
import com.motorph.payroll.model.leave.LeaveRequestResult;
import com.motorph.payroll.model.leave.LeaveBalance;
import com.motorph.payroll.model.leave.LeaveRequest;
import com.motorph.payroll.model.leave.LeaveStatus;
import com.motorph.payroll.model.leave.LeaveType;
import com.motorph.payroll.dao.LeaveBalanceDAO;
import com.motorph.payroll.dao.LeaveRequestDAO;
import com.motorph.payroll.dao.impl.LeaveBalanceDAOImpl;
import com.motorph.payroll.dao.impl.LeaveRequestDAOImpl;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;

/**
 * Leave Management Service
 * Handles all leave-related operations with proper business logic.
 *
 * <p>Persistence is owned entirely by {@link LeaveRequestDAO} (leave
 * requests) and {@link LeaveBalanceDAO} (leave balances). This class
 * previously also held a direct {@code MySQLDatabaseConnection} field and
 * ran raw JDBC for leave balances alongside its use of
 * {@code LeaveRequestDAO} for leave requests &mdash; that hybrid pattern,
 * flagged as an open inconsistency in the Milestone 1 Design Log, is
 * resolved by introducing {@code LeaveBalanceDAO}.
 */
public class LeaveManagementService implements ILeaveManagementService {

    private static LeaveManagementService instance;
    private final LeaveRequestDAO leaveRequestRepository;
    private final LeaveBalanceDAO leaveBalanceRepository;

    public static synchronized ILeaveManagementService getInstance() {
        if (instance == null) {
            instance = new LeaveManagementService();
        }
        return instance;
    }

    private LeaveManagementService() {
        this.leaveRequestRepository = new LeaveRequestDAOImpl();
        this.leaveBalanceRepository = new LeaveBalanceDAOImpl();
    }

    /**
     * Apply for leave with proper validation.
     */
    @Override
    public LeaveRequestResult applyForLeave(String employeeId, String employeeName, LeaveType leaveType,
                                          LocalDate startDate, LocalDate endDate, double daysRequested,
                                          String reason, String attachmentPath) {

        try {
            if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
                return LeaveRequestResult.rejected("Invalid date range");
            }

            if (daysRequested <= 0) {
                return LeaveRequestResult.rejected("Invalid number of days requested");
            }

            if (leaveRequestRepository.existsOverlappingLeave(employeeId, startDate, endDate, null)) {
                return LeaveRequestResult.rejected("Overlapping leave request exists");
            }

            Optional<LeaveBalance> balance = getLeaveBalance(employeeId, leaveType, Year.now().getValue());
            if (balance.isPresent() && !balance.get().hasSufficientBalance(daysRequested)) {
                return LeaveRequestResult.rejected("Insufficient leave balance. Available: " +
                                                  balance.get().getAvailableDays() + " days");
            }

            LeaveRequest leaveRequest = new LeaveRequest(employeeId, employeeName, leaveType,
                                                       startDate, endDate, daysRequested, reason);
            leaveRequest.setAttachmentPath(attachmentPath);

            LeaveRequest savedRequest = leaveRequestRepository.save(leaveRequest);

            return LeaveRequestResult.success(savedRequest, "Leave request submitted successfully");

        } catch (Exception e) {
            return LeaveRequestResult.error("Failed to submit leave request: " + e.getMessage());
        }
    }

    /**
     * Mark leave as received. Updates status without adjusting leave balance.
     */
    @Override
    public ApprovalResult markAsReceived(Long requestId, String receiverName) {
        try {
            Optional<LeaveRequest> requestOpt = leaveRequestRepository.findById(requestId);
            if (requestOpt.isEmpty()) {
                return ApprovalResult.failed("Leave request not found");
            }

            LeaveRequest request = requestOpt.get();

            if (!request.getStatus().equals(LeaveStatus.SENT)) {
                return ApprovalResult.failed("Leave request cannot be marked as received (current status: " +
                                            request.getStatus().getDisplayName() + ")");
            }

            request.setStatus(LeaveStatus.RECEIVED);
            request.setReviewedAt(java.time.LocalDateTime.now());
            request.setReviewedBy(receiverName);
            request.setReviewRemarks("Marked as received");

            LeaveRequest updatedRequest = leaveRequestRepository.save(request);

            return ApprovalResult.success(updatedRequest, receiverName, "Leave request marked as received successfully");

        } catch (Exception e) {
            return ApprovalResult.error("Failed to mark leave as received: " + e.getMessage(), "ERROR");
        }
    }

    /**
     * Approve leave request with balance deduction.
     */
    @Override
    public ApprovalResult approveLeave(Long requestId, String approverId, String remarks) {
        try {
            Optional<LeaveRequest> requestOpt = leaveRequestRepository.findById(requestId);
            if (requestOpt.isEmpty()) {
                return ApprovalResult.failed("Leave request not found");
            }

            LeaveRequest request = requestOpt.get();

            if (!request.canBeApproved()) {
                return ApprovalResult.failed("Leave request cannot be approved (current status: " +
                                            request.getStatus().getDisplayName() + ")");
            }

            request.setStatus(LeaveStatus.APPROVED);
            request.setReviewedAt(java.time.LocalDateTime.now());
            request.setReviewedBy(approverId);
            request.setReviewRemarks(remarks);

            LeaveRequest updatedRequest = leaveRequestRepository.save(request);

            Optional<LeaveBalance> balance = getLeaveBalance(request.getEmployeeId(), request.getLeaveType(),
                                                           request.getStartDate().getYear());
            if (balance.isPresent()) {
                if (!balance.get().deductDays(request.getDaysRequested())) {
                    // This shouldn't happen if checked during application, but handle gracefully
                    return ApprovalResult.failed("Failed to update leave balance");
                }
                saveLeaveBalance(balance.get());
            }

            return ApprovalResult.success(updatedRequest, approverId, "Leave request approved successfully");

        } catch (Exception e) {
            return ApprovalResult.error("Failed to approve leave request: " + e.getMessage(), "ERROR");
        }
    }

    /**
     * Reject leave request.
     */
    @Override
    public ApprovalResult rejectLeave(Long requestId, String rejectorId, String reason) {
        try {
            Optional<LeaveRequest> requestOpt = leaveRequestRepository.findById(requestId);
            if (requestOpt.isEmpty()) {
                return ApprovalResult.failed("Leave request not found");
            }

            LeaveRequest request = requestOpt.get();

            if (!request.canBeRejected()) {
                return ApprovalResult.failed("Leave request cannot be rejected (current status: " +
                                            request.getStatus().getDisplayName() + ")");
            }

            request.setStatus(LeaveStatus.REJECTED);
            request.setReviewedAt(java.time.LocalDateTime.now());
            request.setReviewedBy(rejectorId);
            request.setReviewRemarks(reason);

            LeaveRequest updatedRequest = leaveRequestRepository.save(request);

            return ApprovalResult.success(updatedRequest, rejectorId, "Leave request rejected");

        } catch (Exception e) {
            return ApprovalResult.error("Failed to reject leave request: " + e.getMessage(), "ERROR");
        }
    }

    /**
     * Cancel leave request. If it was already approved, the deducted days are refunded.
     */
    @Override
    public ApprovalResult cancelLeave(Long requestId, String cancellerId) {
        try {
            Optional<LeaveRequest> requestOpt = leaveRequestRepository.findById(requestId);
            if (requestOpt.isEmpty()) {
                return ApprovalResult.failed("Leave request not found");
            }

            LeaveRequest request = requestOpt.get();
            boolean wasApproved = request.isApproved();

            if (!request.canBeCancelled()) {
                return ApprovalResult.failed("Leave request cannot be cancelled (current status: " +
                                            request.getStatus().getDisplayName() + ")");
            }

            request.setStatus(LeaveStatus.CANCELLED);
            request.setReviewedAt(java.time.LocalDateTime.now());
            request.setReviewedBy(cancellerId);
            request.setReviewRemarks("Cancelled by employee");

            LeaveRequest updatedRequest = leaveRequestRepository.save(request);

            if (wasApproved) {
                // Refund to employee_leave_balances (authoritative normalized table)
                Optional<LeaveBalance> balance = getLeaveBalance(request.getEmployeeId(), request.getLeaveType(),
                                                               request.getStartDate().getYear());
                if (balance.isPresent()) {
                    balance.get().refundDays(request.getDaysRequested());
                    saveLeaveBalance(balance.get());
                }
            }

            return ApprovalResult.success(updatedRequest, cancellerId, "Leave request cancelled");

        } catch (Exception e) {
            return ApprovalResult.error("Failed to cancel leave request: " + e.getMessage(), "ERROR");
        }
    }

    @Override
    public List<LeaveRequest> getEmployeeLeaveHistory(String employeeId, int year) {
        return leaveRequestRepository.findByEmployeeIdAndYear(employeeId, year);
    }

    /**
     * Get employee's full leave history (all years), ordered by submitted_at DESC.
     * Used by the employee self-service Leave Status &amp; History screen.
     */
    @Override
    public List<LeaveRequest> getEmployeeLeaveHistory(String employeeId) {
        return leaveRequestRepository.findByEmployeeId(employeeId);
    }

    @Override
    public List<LeaveRequest> getPendingApprovals() {
        return leaveRequestRepository.findByStatus(LeaveStatus.RECEIVED);
    }

    @Override
    public long getPendingLeaveCount() {
        return leaveRequestRepository.countByStatus(LeaveStatus.SENT) +
               leaveRequestRepository.countByStatus(LeaveStatus.RECEIVED);
    }

    @Override
    public long getEmployeesOnLeaveToday() {
        return leaveRequestRepository.findCurrentlyOnLeave(LocalDate.now()).size();
    }

    private Optional<LeaveBalance> getLeaveBalance(String employeeId, LeaveType leaveType, int year) {
        return leaveBalanceRepository.findBalance(employeeId, leaveType, year);
    }

    private void saveLeaveBalance(LeaveBalance balance) {
        leaveBalanceRepository.save(balance);
    }
}
