package com.motorph.payroll.service;

import com.motorph.payroll.model.leave.LeaveType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

public class LeaveManagementServiceTest {

    @Test
    public void testGetInstance_ReturnsInstance() {
        ILeaveManagementService service = LeaveManagementService.getInstance();
        assertNotNull(service);
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetEmployeeLeaveHistory_ReturnsList() {
        assertNotNull(LeaveManagementService.getInstance().getEmployeeLeaveHistory("10001"));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetEmployeeLeaveHistoryByYear_ReturnsList() {
        assertNotNull(LeaveManagementService.getInstance().getEmployeeLeaveHistory("10001", 2025));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetPendingApprovals_ReturnsList() {
        assertNotNull(LeaveManagementService.getInstance().getPendingApprovals());
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetPendingLeaveCount_ReturnsNonNegative() {
        assertTrue(LeaveManagementService.getInstance().getPendingLeaveCount() >= 0);
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetEmployeesOnLeaveToday_ReturnsNonNegative() {
        assertTrue(LeaveManagementService.getInstance().getEmployeesOnLeaveToday() >= 0);
    }

    @Test
    public void testApplyForLeave_EndDateBeforeStartDate_ReturnsFailed() {
        LocalDate start = LocalDate.of(2025, 1, 10);
        LocalDate end = LocalDate.of(2025, 1, 5);
        var result = LeaveManagementService.getInstance()
                .applyForLeave("10001", "John Doe", LeaveType.SICK_LEAVE, start, end, 5, "Test", null);
        assertFalse(result.isSuccess());
    }

    @Test
    public void testApplyForLeave_ZeroDays_ReturnsFailed() {
        LocalDate start = LocalDate.of(2025, 1, 5);
        LocalDate end = LocalDate.of(2025, 1, 10);
        var result = LeaveManagementService.getInstance()
                .applyForLeave("10001", "John Doe", LeaveType.SICK_LEAVE, start, end, 0, "Test", null);
        assertFalse(result.isSuccess());
    }
}
