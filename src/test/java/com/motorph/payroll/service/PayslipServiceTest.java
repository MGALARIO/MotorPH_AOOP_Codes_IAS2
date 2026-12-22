package com.motorph.payroll.service;

import com.motorph.payroll.service.impl.PayslipServiceImpl;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

public class PayslipServiceTest {

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGeneratePayslips_ReturnsResult() {
        PayslipServiceImpl service = new PayslipServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        assertNotNull(service.generatePayslips(startDate, endDate));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetPayslipData_ReturnsList() {
        PayslipServiceImpl service = new PayslipServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        assertNotNull(service.getPayslipData(startDate, endDate));
    }

    @Test
    public void testCalculations_ReturnsCorrectValues() {
        PayslipServiceImpl service = new PayslipServiceImpl();
        
        // Overtime pay calculation
        double hourlyRate = 100.0;
        double overtimeHours = 8.0;
        double expectedOvertime = 100.0 * 8.0 * 1.25;
        double overtimeResult = service.calculateOvertimePay(hourlyRate, overtimeHours);
        assertEquals(expectedOvertime, overtimeResult, 0.01);
        
        // Gross income calculation
        double dailyRate = 800.0;
        int daysWorked = 22;
        double expectedGross = (800.0 * 22) + (100.0 * 4.0 * 1.25);
        double grossResult = service.calculateGrossIncome(dailyRate, daysWorked, 4.0);
        assertEquals(expectedGross, grossResult, 0.01);
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testEmployeeExists_KnownEmployee_ReturnsTrue() {
        assertTrue(new PayslipServiceImpl().employeeExists("10001"));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetAvailablePayslipMonths_ReturnsMonths() {
        assertNotNull(new PayslipServiceImpl().getAvailablePayslipMonths("10001", 2025));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetEmployeePayslips_ReturnsList() {
        assertNotNull(new PayslipServiceImpl().getEmployeePayslips("10001"));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetIndividualPayslipData_ReturnsMap() {
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        assertNotNull(new PayslipServiceImpl().getIndividualPayslipDataAsMap("10001", startDate, endDate));
    }
}
