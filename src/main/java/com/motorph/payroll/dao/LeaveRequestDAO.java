package com.motorph.payroll.dao;

import com.motorph.payroll.model.leave.LeaveRequest;
import com.motorph.payroll.model.leave.LeaveStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * DAO interface for Leave Request data access
 */
public interface LeaveRequestDAO {

    // CRUD operations
    LeaveRequest save(LeaveRequest leaveRequest);
    Optional<LeaveRequest> findById(Long requestId);
    List<LeaveRequest> findAll();
    void deleteById(Long requestId);

    // Query operations
    List<LeaveRequest> findByEmployeeId(String employeeId);
    List<LeaveRequest> findByEmployeeIdAndYear(String employeeId, int year);
    List<LeaveRequest> findByStatus(LeaveStatus status);
    List<LeaveRequest> findByEmployeeIdAndStatus(String employeeId, LeaveStatus status);

    // Business-specific queries
    List<LeaveRequest> findPendingApprovals(String managerDepartment);
    List<LeaveRequest> findByDateRange(LocalDate startDate, LocalDate endDate);
    boolean existsOverlappingLeave(String employeeId, LocalDate startDate, LocalDate endDate, Long excludeRequestId);

    // Statistics
    long countByStatus(LeaveStatus status);
    long countByEmployeeIdAndStatus(String employeeId, LeaveStatus status);
    List<LeaveRequest> findCurrentlyOnLeave(LocalDate date);

    // Mapping methods
    LeaveRequest mapFromResultSet(java.sql.ResultSet rs) throws java.sql.SQLException;
    void mapToPreparedStatement(LeaveRequest leaveRequest, java.sql.PreparedStatement ps) throws java.sql.SQLException;
}
