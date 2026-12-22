package com.motorph.payroll.service;

import com.motorph.payroll.dao.DashboardDAO;
import com.motorph.payroll.service.impl.EmployeeServiceImpl;

/**
 * Service facade for dashboard statistics.
 *
 * <p>All persistence logic previously contained directly in this class has
 * been moved to {@link DashboardDAO}, an explicitly DAO-named class in the
 * {@code dao} package. This class now does nothing but delegate, preserving
 * the exact same public static API so that none of the many existing call
 * sites (across {@code BaseDashboard} and other UI classes) needed to
 * change. This was done to close the gap where a class literally named
 * "Service" was running hundreds of raw SQL statements directly, contrary
 * to the persistence-boundary principle established in the Milestone 1
 * Design Log.
 */
public final class DashboardDataService {

    private DashboardDataService() {}

    public static int getActualEmployeeCount() {
        return DashboardDAO.getActualEmployeeCount();
    }

    public static int getEmployeesOnLeaveToday() {
        return DashboardDAO.getEmployeesOnLeaveToday();
    }

    public static double[] getMonthlyPayrollStats() {
        return DashboardDAO.getMonthlyPayrollStats();
    }

    public static int[] getItTicketCounts() {
        return DashboardDAO.getItTicketCounts();
    }

    public static void ensureItTicketTable(java.sql.Connection conn) throws Exception {
        DashboardDAO.ensureItTicketTable(conn);
    }

    public static int getDepartmentCount() {
        return DashboardDAO.getDepartmentCount();
    }

    public static java.util.List<String> getDepartmentNames() {
        return DashboardDAO.getDepartmentNames();
    }

    public static java.util.List<String[]> getEmployeeTimecard(String empId, java.time.LocalDate start, java.time.LocalDate end) {
        return DashboardDAO.getEmployeeTimecard(empId, start, end);
    }

    public static int getEmployeesPresentToday() {
        return DashboardDAO.getEmployeesPresentToday();
    }

    public static int getEmployeesLateToday() {
        return DashboardDAO.getEmployeesLateToday();
    }

    public static int getPendingLeaveCount() {
        return DashboardDAO.getPendingLeaveCount();
    }

    public static int[] getBatchedHRStats() {
        return DashboardDAO.getBatchedHRStats();
    }

    public static int[] getBatchedAdminStats() {
        return DashboardDAO.getBatchedAdminStats();
    }

    public static void ensureLeaveRequestSchema(java.sql.Connection conn) throws Exception {
        DashboardDAO.ensureLeaveRequestSchema(conn);
    }

    public static void logAuditEntry(java.sql.Connection conn, String empId, String empName, String action) throws Exception {
        DashboardDAO.logAuditEntry(conn, empId, empName, action);
    }

    public static void logLeaveAuditEntry(int requestId, String performedBy, String oldStatus, String newStatus) {
        DashboardDAO.logLeaveAuditEntry(requestId, performedBy, oldStatus, newStatus);
    }

    public static java.util.List<String[]> getEmployeeLeaveHistory(String empId) {
        return DashboardDAO.getEmployeeLeaveHistory(empId);
    }

    public static String[] getLatestLeaveStatus(String empId) {
        return DashboardDAO.getLatestLeaveStatus(empId);
    }

    public static java.util.List<String> getDepartmentList() {
        return DashboardDAO.getDepartmentList();
    }

    public static java.util.List<String[]> getAttendanceRecords() {
        return DashboardDAO.getAttendanceRecords();
    }

    public static java.util.List<String[]> getAllLeaveRequests(String filter) {
        return DashboardDAO.getAllLeaveRequests(filter);
    }

    public static boolean updateLeaveStatuses(java.util.List<String[]> actionable, String newStatus, String reviewedBy) {
        return DashboardDAO.updateLeaveStatuses(actionable, newStatus, reviewedBy);
    }

    public static java.util.List<String[]> getAllEmployeesForManagement() {
        return new EmployeeServiceImpl().getAllEmployeesForManagement();
    }

    public static String deleteEmployees(java.util.List<String> empIds) {
        return new EmployeeServiceImpl().deleteEmployees(empIds);
    }

    public static java.util.List<String[]> getSupervisors() {
        return new EmployeeServiceImpl().getSupervisors();
    }

    public static java.util.List<String[]> getSupervisorsByDept(String dept) {
        return new EmployeeServiceImpl().getSupervisorsByDept(dept);
    }

    public static void fixPositionNameRankFile() {
        DashboardDAO.fixPositionNameRankFile();
    }

    public static int generateNextEmployeeId() {
        return new EmployeeServiceImpl().generateNextEmployeeId();
    }

    public static boolean saveProfileChanges(String empId, String phone, String streetName) {
        return DashboardDAO.saveProfileChanges(empId, phone, streetName);
    }

    public static int saveNewEmployee(java.util.Map<String, Object> d) {
        return new EmployeeServiceImpl().saveNewEmployee(d);
    }

    public static void updateEmployee(String employeeId, java.util.Map<String, Object> d) {
        new EmployeeServiceImpl().updateEmployee(employeeId, d);
    }

    public static java.util.Map<String, String> getEmployeeFormDetails(String empId) {
        return new EmployeeServiceImpl().getEmployeeFormDetails(empId);
    }

    public static String[] getEmployeeLeaveCredits(String empId) {
        return DashboardDAO.getEmployeeLeaveCredits(empId);
    }

    public static void seedAllEmployeeLeaveBalances() {
        DashboardDAO.seedAllEmployeeLeaveBalances();
    }

    public static void seedLeaveBalancesForEmployee(String empId) {
        DashboardDAO.seedLeaveBalancesForEmployee(empId);
    }

    public static void seedMissingEmployeeLeaveBalances() {
        DashboardDAO.seedMissingEmployeeLeaveBalances();
    }

    public static void ensurePayslipGeneratedByColumn() {
        DashboardDAO.ensurePayslipGeneratedByColumn();
    }

    public static java.util.List<String> getDepartmentsFromDepartmentTable() {
        return DashboardDAO.getDepartmentsFromDepartmentTable();
    }

    public static java.util.List<String[]> getPayrollSummaryReport(java.time.LocalDate start, java.time.LocalDate end) {
        return DashboardDAO.getPayrollSummaryReport(start, end);
    }

    public static java.util.List<String[]> getPayrollSummaryReport(java.time.LocalDate start, java.time.LocalDate end, String departmentFilter) {
        return DashboardDAO.getPayrollSummaryReport(start, end, departmentFilter);
    }

    public static java.util.List<String[]> getPayrollSummaryReport(java.time.LocalDate start, java.time.LocalDate end, String departmentFilter, String employeeIdFilter) {
        return DashboardDAO.getPayrollSummaryReport(start, end, departmentFilter, employeeIdFilter);
    }

    public static java.util.List<String[]> searchPayslips(String scope, String dept, String empId, java.time.LocalDate start, java.time.LocalDate end) {
        return DashboardDAO.searchPayslips(scope, dept, empId, start, end);
    }

    public static boolean deletePayslip(String payslipNo) {
        return DashboardDAO.deletePayslip(payslipNo);
    }

    public static int batchDeletePayslips(java.util.List<String> payslipNos) {
        return DashboardDAO.batchDeletePayslips(payslipNos);
    }

    public static double[] getEmployeeLeaveBalance(String empId) {
        return DashboardDAO.getEmployeeLeaveBalance(empId);
    }

    public static void ensureLeaveRequestSchema() {
        DashboardDAO.ensureLeaveRequestSchema();
    }

    public static void logAuditEntry(String empId, String empName, String description) {
        DashboardDAO.logAuditEntry(empId, empName, description);
    }

    public static java.util.List<String[]> getAuditLog(int limit) {
        return DashboardDAO.getAuditLog(limit);
    }

    public static java.util.List<String[]> getAuditLogForEmployee(String empId, int limit) {
        return DashboardDAO.getAuditLogForEmployee(empId, limit);
    }

    public static int[] getItTicketStats(String empId) {
        return DashboardDAO.getItTicketStats(empId);
    }

    public static java.util.List<String[]> getItTicketHistory(String empId, String statusFilter, String scopeFilter) {
        return DashboardDAO.getItTicketHistory(empId, statusFilter, scopeFilter);
    }

    public static String submitItTicket(String empId, String empName, String scope, String dept, String category, String priority, String subject, String description) {
        return DashboardDAO.submitItTicket(empId, empName, scope, dept, category, priority, subject, description);
    }

    public static java.util.List<String> getDepartmentsFromEmployeeTable() {
        return DashboardDAO.getDepartmentsFromEmployeeTable();
    }

    public static boolean testDbConnection() {
        return DashboardDAO.testDbConnection();
    }

    public static void ensureUserCredentialsTable() {
        DashboardDAO.ensureUserCredentialsTable();
    }

    public static java.util.List<String[]> getEmployeesWithoutCredentials() {
        return DashboardDAO.getEmployeesWithoutCredentials();
    }

    public static java.util.List<String[]> getAccountManagementData(String statusFilter, String search) {
        return DashboardDAO.getAccountManagementData(statusFilter, search);
    }

    public static boolean createUserAccount(String empId, String empName, String password, String createdBy) {
        return DashboardDAO.createUserAccount(empId, empName, password, createdBy);
    }

    public static boolean toggleAccountStatus(String empId, String newStatus) {
        return DashboardDAO.toggleAccountStatus(empId, newStatus);
    }

    public static boolean resetUserPassword(String empId, String newPassword, String resetBy) {
        return DashboardDAO.resetUserPassword(empId, newPassword, resetBy);
    }

    public static java.util.List<String[]> getItTickets(String statusFilter, String priorityFilter, String categoryFilter, String search) {
        return DashboardDAO.getItTickets(statusFilter, priorityFilter, categoryFilter, search);
    }

    public static boolean updateItTicket(int ticketId, String status, String assignedTo, String resolution) {
        return DashboardDAO.updateItTicket(ticketId, status, assignedTo, resolution);
    }

    public static java.util.List<String[]> getEmployeeItTicketHistory(String empId, String statusFilter) {
        return DashboardDAO.getEmployeeItTicketHistory(empId, statusFilter);
    }

    public static java.util.List<String[]> getEmployeeDirectoryAdmin() {
        return DashboardDAO.getEmployeeDirectoryAdmin();
    }

    public static java.util.List<String[]> getEmployeeDirectoryReadOnly() {
        return DashboardDAO.getEmployeeDirectoryReadOnly();
    }

    public static Object[] generateDepartmentReport(String reportType, String periodType, java.time.LocalDate customStart, java.time.LocalDate customEnd) {
        return DashboardDAO.generateDepartmentReport(reportType, periodType, customStart, customEnd);
    }

    public static Object[] generateDepartmentReport(String reportType, String periodType) {
        return DashboardDAO.generateDepartmentReport(reportType, periodType);
    }

    public static boolean savePayrollTransactions(java.time.LocalDate startDate, java.time.LocalDate endDate, java.util.List<java.util.Map<String, Object>> records) {
        return DashboardDAO.savePayrollTransactions(startDate, endDate, records);
    }

    public static int getLeaveCountToday() {
        return DashboardDAO.getLeaveCountToday();
    }

    public static boolean isLockedOut(String empId) {
        return DashboardDAO.isLockedOut(empId);
    }

    public static String getLockoutExpiry(String empId) {
        return DashboardDAO.getLockoutExpiry(empId);
    }

    public static int getFailedAttemptCount(String empId) {
        return DashboardDAO.getFailedAttemptCount(empId);
    }

    public static void recordFailedAttempt(String empId) {
        DashboardDAO.recordFailedAttempt(empId);
    }

    public static void resetFailedAttempts(String empId) {
        DashboardDAO.resetFailedAttempts(empId);
    }


    // ======================================================================
    // Facade delegates for methods migrated out of BaseDashboard.
    // ======================================================================

    public static boolean analyzeTable(String tableName) {
        return DashboardDAO.analyzeTable(tableName);
    }

    public static java.util.List<String[]> getDbTableStats() {
        return DashboardDAO.getDbTableStats();
    }

    public static String runDbTableOp(String op, String tableName) {
        return DashboardDAO.runDbTableOp(op, tableName);
    }

    public static int purgeOldAuditLogs() {
        return DashboardDAO.purgeOldAuditLogs();
    }

    public static int getAuditLogCount() {
        return DashboardDAO.getAuditLogCount();
    }

    public static void ensureEmployeeRelationsTable() {
        DashboardDAO.ensureEmployeeRelationsTable();
    }

    public static java.util.List<String[]> getEmployeeRelationsRows() {
        return DashboardDAO.getEmployeeRelationsRows();
    }

    public static void insertERCase(String empId, String type, String subject, String severity,
                                    String status, String description, String actionTaken,
                                    String loggedBy) {
        DashboardDAO.insertERCase(empId, type, subject, severity, status, description, actionTaken, loggedBy);
    }

    public static void updateERCase(String erId, String type, String subject, String severity,
                                    String status, String description, String actionTaken) {
        DashboardDAO.updateERCase(erId, type, subject, severity, status, description, actionTaken);
    }

    public static void updatePayDisputeStatus(int disputeId, String status, String resolutionNotes) {
        DashboardDAO.updatePayDisputeStatus(disputeId, status, resolutionNotes);
    }

    public static long[] getERStatusCounts(String empId) {
        return DashboardDAO.getERStatusCounts(empId);
    }

    public static java.util.List<String[]> getERHistoryRows(String empId, String statusFilter) {
        return DashboardDAO.getERHistoryRows(empId, statusFilter);
    }

    public static void ensurePerformanceReviewsTable() {
        DashboardDAO.ensurePerformanceReviewsTable();
    }

    public static java.util.List<String[]> getPerformanceReviewRows(String period) {
        return DashboardDAO.getPerformanceReviewRows(period);
    }

    public static String getEmployeeDepartmentName(String empId) {
        return DashboardDAO.getEmployeeDepartmentName(empId);
    }

    public static String[] getPerformanceReview(String empId, String period) {
        return DashboardDAO.getPerformanceReview(empId, period);
    }

    public static void savePerformanceReview(boolean isEdit, String rating, int att, int prod,
                                             int team, String comments, String goals,
                                             String reviewerId, String empId, String period) {
        DashboardDAO.savePerformanceReview(isEdit, rating, att, prod, team, comments, goals,
            reviewerId, empId, period);
    }

    public static void ensurePayslipApprovalColumns() {
        DashboardDAO.ensurePayslipApprovalColumns();
    }

    public static java.util.List<String[]> getPayslipsForApproval() {
        return DashboardDAO.getPayslipsForApproval();
    }

    public static boolean applyPayslipApproval(String payslipNo, String empId, String status, String approver) {
        return DashboardDAO.applyPayslipApproval(payslipNo, empId, status, approver);
    }

    public static void ensureAccessRequestTable() {
        DashboardDAO.ensureAccessRequestTable();
    }

    public static String resolveEmployeeName(String empId) {
        return DashboardDAO.resolveEmployeeName(empId);
    }

    public static String resolveEmployeeDept(String empId) {
        return DashboardDAO.resolveEmployeeDept(empId);
    }

    public static boolean submitAccessRequest(String empId, String empName, String dept,
                                              String system, String level, String reason, String requestedBy) {
        return DashboardDAO.submitAccessRequest(empId, empName, dept, system, level, reason, requestedBy);
    }

    public static java.util.List<String[]> getAccessRequests(String statusFilter) {
        return DashboardDAO.getAccessRequests(statusFilter);
    }

    public static boolean applyAccessRequestDecision(String requestId, String status, String reviewer, String remarks) {
        return DashboardDAO.applyAccessRequestDecision(requestId, status, reviewer, remarks);
    }

    public static java.util.List<String[]> getDepartmentBudgetRows(int year) {
        return DashboardDAO.getDepartmentBudgetRows(year);
    }
}
