package com.motorph.payroll.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

@com.motorph.payroll.testutil.RequiresDatabase
public class DashboardDataServiceTest {

    @Test
    public void testGetEmployeeCounts_ReturnsValidValues() {
        int actualCount = DashboardDataService.getActualEmployeeCount();
        int onLeaveCount = DashboardDataService.getEmployeesOnLeaveToday();
        int presentCount = DashboardDataService.getEmployeesPresentToday();
        int lateCount = DashboardDataService.getEmployeesLateToday();
        
        assertTrue(actualCount >= 0);
        assertTrue(onLeaveCount >= 0);
        assertTrue(presentCount >= 0);
        assertTrue(lateCount >= 0);
    }

    @Test
    public void testGetStatsArrays_ReturnsValidArrays() {
        double[] payrollStats = DashboardDataService.getMonthlyPayrollStats();
        int[] ticketCounts = DashboardDataService.getItTicketCounts();
        int[] hrStats = DashboardDataService.getBatchedHRStats();
        int[] adminStats = DashboardDataService.getBatchedAdminStats();
        
        assertNotNull(payrollStats);
        assertEquals(3, payrollStats.length);
        assertNotNull(ticketCounts);
        assertEquals(3, ticketCounts.length);
        assertNotNull(hrStats);
        assertEquals(5, hrStats.length);
        assertNotNull(adminStats);
        assertEquals(4, adminStats.length);
    }

    @Test
    public void testGetDepartmentData_ReturnsValidData() {
        int count = DashboardDataService.getDepartmentCount();
        List<String> names = DashboardDataService.getDepartmentNames();
        List<String> list = DashboardDataService.getDepartmentList();
        
        assertTrue(count >= 0);
        assertNotNull(names);
        assertNotNull(list);
    }

    @Test
    public void testGetAttendanceData_ReturnsValidData() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 1, 31);
        List<String[]> timecard = DashboardDataService.getEmployeeTimecard("10001", start, end);
        List<String[]> records = DashboardDataService.getAttendanceRecords();
        
        assertNotNull(timecard);
        assertNotNull(records);
    }

    @Test
    public void testGetPendingLeaveCount_ReturnsInt() {
        int count = DashboardDataService.getPendingLeaveCount();
        assertTrue(count >= 0);
    }

    @Test
    public void testGetLeaveData_ReturnsValidData() {
        List<String[]> history = DashboardDataService.getEmployeeLeaveHistory("10001");
        String[] status = DashboardDataService.getLatestLeaveStatus("10001");
        List<String[]> requests = DashboardDataService.getAllLeaveRequests("All");
        
        assertNotNull(history);
        assertNotNull(status);
        assertEquals(2, status.length);
        assertNotNull(requests);
    }

}
