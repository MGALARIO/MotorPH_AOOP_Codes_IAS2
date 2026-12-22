package com.motorph.payroll.dao.impl;

import com.motorph.payroll.dao.LeaveRequestDAO;
import com.motorph.payroll.database.MySQLDatabaseConnection;
import com.motorph.payroll.model.leave.LeaveRequest;
import com.motorph.payroll.model.leave.LeaveStatus;
import com.motorph.payroll.model.leave.LeaveType;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO implementation for Leave Request
 */
public class LeaveRequestDAOImpl implements LeaveRequestDAO {

    private final MySQLDatabaseConnection db;

    public LeaveRequestDAOImpl() {
        this.db = MySQLDatabaseConnection.getInstance();
    }

    @Override
    public LeaveRequest save(LeaveRequest leaveRequest) {
        try (Connection conn = db.getNewConnection()) {
            String sql;

            if (leaveRequest.getRequestId() == null) {
                // Insert new request
                sql = "INSERT INTO leave_request (emp_id, leave_type_id, start_date, end_date, " +
                      "days_requested, reason, attachment, status, submitted_at) " +
                      "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    mapToPreparedStatement(leaveRequest, ps);
                    ps.executeUpdate();

                    try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            leaveRequest.setRequestId(generatedKeys.getLong(1));
                        }
                    }
                }
            } else {
                // Update existing request - only update mutable fields
                sql = "UPDATE leave_request SET status=?, reviewed_at=?, reviewed_by=?, review_remarks=? WHERE request_id=?";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, leaveRequest.getStatus().getDisplayName());

                    if (leaveRequest.getReviewedAt() != null) {
                        ps.setTimestamp(2, Timestamp.valueOf(leaveRequest.getReviewedAt()));
                    } else {
                        ps.setNull(2, Types.TIMESTAMP);
                    }

                    ps.setString(3, leaveRequest.getReviewedBy());
                    ps.setString(4, leaveRequest.getReviewRemarks());
                    ps.setLong(5, leaveRequest.getRequestId());

                    ps.executeUpdate();
                }
            }

            return leaveRequest;

        } catch (SQLException e) {
            throw new RuntimeException("Failed to save leave request", e);
        }
    }

    @Override
    public Optional<LeaveRequest> findById(Long requestId) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE lr.request_id = ?";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, requestId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave request by ID", e);
        }

        return Optional.empty();
    }

    @Override
    public List<LeaveRequest> findAll() {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "ORDER BY lr.submitted_at DESC";

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {

                while (rs.next()) {
                    requests.add(mapFromResultSet(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all leave requests", e);
        }

        return requests;
    }

    @Override
    public void deleteById(Long requestId) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "DELETE FROM leave_request WHERE request_id = ?";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, requestId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete leave request", e);
        }
    }

    @Override
    public List<LeaveRequest> findByEmployeeId(String employeeId) {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE lr.emp_id = ? ORDER BY lr.submitted_at DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, employeeId);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        requests.add(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave requests by employee", e);
        }

        return requests;
    }

    @Override
    public List<LeaveRequest> findByEmployeeIdAndYear(String employeeId, int year) {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE lr.emp_id = ? AND YEAR(lr.start_date) = ? ORDER BY lr.submitted_at DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, employeeId);
                ps.setInt(2, year);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        requests.add(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave requests by employee and year", e);
        }

        return requests;
    }

    @Override
    public List<LeaveRequest> findByStatus(LeaveStatus status) {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE lr.status = ? ORDER BY lr.submitted_at DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status.getDisplayName());

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        requests.add(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave requests by status", e);
        }

        return requests;
    }

    @Override
    public List<LeaveRequest> findByEmployeeIdAndStatus(String employeeId, LeaveStatus status) {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE lr.emp_id = ? AND lr.status = ? ORDER BY lr.submitted_at DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, employeeId);
                ps.setString(2, status.getDisplayName());

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        requests.add(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave requests by employee and status", e);
        }

        return requests;
    }

    @Override
    public List<LeaveRequest> findPendingApprovals(String managerDepartment) {
        return findByStatus(LeaveStatus.RECEIVED);
    }

    @Override
    public List<LeaveRequest> findByDateRange(LocalDate startDate, LocalDate endDate) {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE lr.start_date >= ? AND lr.end_date <= ? ORDER BY lr.submitted_at DESC";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(startDate));
                ps.setDate(2, Date.valueOf(endDate));

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        requests.add(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave requests by date range", e);
        }

        return requests;
    }

    @Override
    public boolean existsOverlappingLeave(String employeeId, LocalDate startDate, LocalDate endDate, Long excludeRequestId) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT COUNT(*) FROM leave_request WHERE emp_id = ? AND " +
                        "((start_date <= ? AND end_date >= ?) OR " +
                        "(start_date <= ? AND end_date >= ?) OR " +
                        "(start_date >= ? AND end_date <= ?)) AND " +
                        "status IN ('Sent', 'Received', 'Approved')";

            if (excludeRequestId != null) {
                sql += " AND request_id != ?";
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, employeeId);
                ps.setDate(2, Date.valueOf(startDate));
                ps.setDate(3, Date.valueOf(startDate));
                ps.setDate(4, Date.valueOf(endDate));
                ps.setDate(5, Date.valueOf(endDate));
                ps.setDate(6, Date.valueOf(startDate));
                ps.setDate(7, Date.valueOf(endDate));

                if (excludeRequestId != null) {
                    ps.setLong(8, excludeRequestId);
                }

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check overlapping leave", e);
        }

        return false;
    }

    @Override
    public long countByStatus(LeaveStatus status) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT COUNT(*) FROM leave_request WHERE status = ?";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status.getDisplayName());

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count leave requests by status", e);
        }

        return 0;
    }

    @Override
    public long countByEmployeeIdAndStatus(String employeeId, LeaveStatus status) {
        try (Connection conn = db.getNewConnection()) {
            String sql = "SELECT COUNT(*) FROM leave_request WHERE emp_id = ? AND status = ?";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, employeeId);
                ps.setString(2, status.getDisplayName());

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count leave requests by employee and status", e);
        }

        return 0;
    }

    @Override
    public List<LeaveRequest> findCurrentlyOnLeave(LocalDate date) {
        List<LeaveRequest> requests = new ArrayList<>();

        try (Connection conn = db.getNewConnection()) {
            if (conn == null) return requests;
            String sql = "SELECT lr.*, CONCAT(e.first_name,' ',e.last_name) AS emp_name, lt.leave_name AS leave_type " +
                         "FROM leave_request lr " +
                         "LEFT JOIN employee e ON lr.emp_id=e.emp_id " +
                         "LEFT JOIN leave_types lt ON lr.leave_type_id=lt.leave_type_id " +
                         "WHERE ? BETWEEN lr.start_date AND lr.end_date " +
                         "AND lr.status = 'Approved' ORDER BY lr.start_date";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(date));

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        requests.add(mapFromResultSet(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find current leave requests", e);
        }

        return requests;
    }

    @Override
    public LeaveRequest mapFromResultSet(ResultSet rs) throws SQLException {
        LeaveRequest request = new LeaveRequest();

        request.setRequestId(rs.getLong("request_id"));
        request.setEmployeeId(rs.getString("emp_id"));
        request.setEmployeeName(rs.getString("emp_name"));

        String leaveTypeStr = rs.getString("leave_type");
        try {
            request.setLeaveType(LeaveType.fromDisplayName(leaveTypeStr));
        } catch (IllegalArgumentException e) {
            request.setLeaveType(LeaveType.SICK_LEAVE);
        }

        request.setStartDate(rs.getDate("start_date").toLocalDate());
        request.setEndDate(rs.getDate("end_date").toLocalDate());
        request.setDaysRequested(rs.getDouble("days_requested"));
        request.setReason(rs.getString("reason"));
        request.setAttachmentPath(rs.getString("attachment"));

        String statusStr = rs.getString("status");
        try {
            request.setStatus(LeaveStatus.fromDisplayName(statusStr));
        } catch (IllegalArgumentException e) {
            request.setStatus(LeaveStatus.SENT);
        }

        Timestamp submittedAt = rs.getTimestamp("submitted_at");
        if (submittedAt != null) {
            request.setSubmittedAt(submittedAt.toLocalDateTime());
        }

        Timestamp reviewedAt = rs.getTimestamp("reviewed_at");
        if (reviewedAt != null) {
            request.setReviewedAt(reviewedAt.toLocalDateTime());
        }

        request.setReviewedBy(rs.getString("reviewed_by"));
        try {
            request.setReviewRemarks(rs.getString("review_remarks"));
        } catch (SQLException ignored) {
            // review_remarks column may not exist in older schema versions
        }

        return request;
    }

    @Override
    public void mapToPreparedStatement(LeaveRequest leaveRequest, PreparedStatement ps) throws SQLException {
        ps.setString(1, leaveRequest.getEmployeeId());
        ps.setInt(2, lookupLeaveTypeId(leaveRequest.getLeaveType().getDisplayName()));
        ps.setDate(3, Date.valueOf(leaveRequest.getStartDate()));
        ps.setDate(4, Date.valueOf(leaveRequest.getEndDate()));
        ps.setDouble(5, leaveRequest.getDaysRequested());
        ps.setString(6, leaveRequest.getReason());
        ps.setString(7, leaveRequest.getAttachmentPath());
        ps.setString(8, leaveRequest.getStatus().getDisplayName());
        ps.setTimestamp(9, Timestamp.valueOf(leaveRequest.getSubmittedAt()));
    }

    /** Looks up leave_type_id by leave name. Returns 1 as fallback. */
    private int lookupLeaveTypeId(String leaveTypeName) {
        try (Connection conn = db.getNewConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT leave_type_id FROM leave_types WHERE leave_name=?")) {
            ps.setString(1, leaveTypeName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException ignored) {
            // Leave balance may not exist yet; default entitlement applies
        }
        return 1;
    }
}
