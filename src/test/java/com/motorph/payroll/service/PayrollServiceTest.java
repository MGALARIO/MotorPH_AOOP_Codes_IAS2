package com.motorph.payroll.service;

import com.motorph.payroll.dao.AttendanceDAO;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.service.impl.PayrollServiceImpl;
import com.motorph.payroll.service.impl.PhilippineDeductionCalculator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PayrollServiceTest {

    private static final double DELTA = 0.001;

    @Test
    public void testGovernmentDeductions_ReturnExactComputedValues() {
        PayrollService service = new PayrollServiceImpl();

        assertAll(
            () -> assertEquals(135.0, service.calculateSSSDeduction(3_250.0), DELTA),
            () -> assertEquals(157.5, service.calculateSSSDeduction(3_251.0), DELTA),
            () -> assertEquals(900.0, service.calculateSSSDeduction(20_000.0), DELTA),
            () -> assertEquals(1_350.0, service.calculateSSSDeduction(30_000.0), DELTA),
            () -> assertEquals(500.0, service.calculatePhilHealthDeduction(20_000.0), DELTA),
            () -> assertEquals(750.0, service.calculatePhilHealthDeduction(30_000.0), DELTA),
            () -> assertEquals(100.0, service.calculatePagIbigDeduction(5_000.0), DELTA),
            () -> assertEquals(100.0, service.calculatePagIbigDeduction(30_000.0), DELTA)
        );
    }

    @Test
    public void testWithholdingTax_ReturnsExactBracketValues() {
        PayrollService service = new PayrollServiceImpl();

        assertAll(
            () -> assertEquals(0.0, service.calculateTaxDeduction(20_833.0), DELTA),
            () -> assertEquals(1_833.4, service.calculateTaxDeduction(30_000.0), DELTA),
            () -> assertEquals(2_500.0, service.calculateTaxDeduction(33_333.0), DELTA),
            () -> assertEquals(6_666.75, service.calculateTaxDeduction(50_000.0), DELTA)
        );
    }

    @Test
    public void testOvertimeAndLateDeductions_ReturnExactComputedValues() {
        PayrollService service = new PayrollServiceImpl();

        assertAll(
            () -> assertEquals(250.0, service.calculateOvertimePay(24_000.0, 2.0), DELTA),
            () -> assertEquals(0.0, service.calculateOvertimePay(24_000.0, 0.0), DELTA),
            () -> assertEquals(100.0, service.calculateLateDeduction(24_000.0, 60), DELTA),
            () -> assertEquals(800.0, service.calculateLateDeduction(24_000.0, 480), DELTA),
            () -> assertEquals(800.0, service.calculateLateDeduction(24_000.0, 600), DELTA),
            () -> assertEquals(0.0, service.calculateLateDeduction(24_000.0, 0), DELTA)
        );
    }

    @Test
    public void testHolidayPay_UsesHolidayTypeAndRecordedAttendance() {
        LocalDate regularHoliday = LocalDate.of(2025, 1, 1);
        LocalDate workedSpecialHoliday = LocalDate.of(2025, 1, 2);
        LocalDate unworkedSpecialHoliday = LocalDate.of(2025, 1, 3);

        List<Map<String, Object>> holidays = Arrays.asList(
            holiday(regularHoliday, "REGULAR"),
            holiday(workedSpecialHoliday, "SPECIAL"),
            holiday(unworkedSpecialHoliday, "SPECIAL")
        );
        List<Map<String, Object>> holidayAttendance = List.of(
            attendance(workedSpecialHoliday, true, 8.0)
        );

        IDatabaseConnection database = (IDatabaseConnection) Proxy.newProxyInstance(
            IDatabaseConnection.class.getClassLoader(),
            new Class<?>[] {IDatabaseConnection.class},
            (proxy, method, args) -> {
                throw new UnsupportedOperationException(method.getName());
            }
        );
        AttendanceDAO attendance = (AttendanceDAO) Proxy.newProxyInstance(
            AttendanceDAO.class.getClassLoader(),
            new Class<?>[] {AttendanceDAO.class},
            (proxy, method, args) -> {
                if ("getHolidaysInPeriod".equals(method.getName())) {
                    return holidays;
                }
                if ("getHolidayWorkAttendance".equals(method.getName())) {
                    return holidayAttendance;
                }
                throw new UnsupportedOperationException(method.getName());
            }
        );
        PayrollService service = new PayrollServiceImpl(database, new PhilippineDeductionCalculator(), attendance);

        assertEquals(1_300.0,
            service.calculateHolidayPay("10001", regularHoliday, unworkedSpecialHoliday, 1_000.0),
            DELTA);
    }

    private static Map<String, Object> holiday(LocalDate date, String type) {
        Map<String, Object> holiday = new HashMap<>();
        holiday.put("holidayDate", java.sql.Date.valueOf(date));
        holiday.put("holidayType", type);
        return holiday;
    }

    private static Map<String, Object> attendance(LocalDate date, boolean worked, double hours) {
        Map<String, Object> attendance = new HashMap<>();
        attendance.put("holidayDate", java.sql.Date.valueOf(date));
        attendance.put("isWorked", worked);
        attendance.put("hoursWorked", hours);
        return attendance;
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetPayrollSummary_ReturnsReport() {
        PayrollServiceImpl service = new PayrollServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        assertNotNull(service.getPayrollSummary(startDate, endDate));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGenerateMonthlySummaryReport_ReturnsReport() {
        assertNotNull(new PayrollServiceImpl().generateMonthlySummaryReport(YearMonth.of(2025, 1)));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetEmployeeDataForPayroll_ReturnsList() {
        PayrollServiceImpl service = new PayrollServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        assertNotNull(service.getEmployeeDataForPayroll(startDate, endDate));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetPayrollTransactions_ReturnsList() {
        PayrollServiceImpl service = new PayrollServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        assertNotNull(service.getPayrollTransactions(startDate, endDate));
    }

    @Test
    @com.motorph.payroll.testutil.RequiresDatabase
    public void testGetActualWorkMetrics_ReturnsValidValues() {
        PayrollServiceImpl service = new PayrollServiceImpl();
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);
        
        int days = service.getActualDaysWorked("10001", startDate, endDate);
        double hours = service.getActualOvertimeHours("10001", startDate, endDate);
        int minutes = service.getActualLateMinutes("10001", startDate, endDate);
        
        assertTrue(days >= 0);
        assertTrue(hours >= 0);
        assertTrue(minutes >= 0);
    }
}
