package com.motorph.payroll.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportServiceTest {

    private Map<String, Object> buildPayslipData() {
        Map<String, Object> data = new HashMap<>();
        data.put("payslipNo", "PS-001");
        data.put("employeeName", "John Doe");
        data.put("empId", "10001");
        data.put("employeePosition", "Developer");
        data.put("department", "IT");
        data.put("periodStartDate", LocalDate.of(2025, 1, 1));
        data.put("periodEndDate", LocalDate.of(2025, 1, 31));
        data.put("daysWorked", 22);
        data.put("overtime", 4.0);
        data.put("dailyRate", 800.0);
        data.put("monthlyRate", 17600.0);
        data.put("riceSubsidy", 1500.0);
        data.put("phoneAllowance", 500.0);
        data.put("clothingAllowance", 1000.0);
        data.put("grossIncome", 18100.0);
        data.put("socialSecuritySystem", 900.0);
        data.put("philhealth", 452.5);
        data.put("pagIbig", 100.0);
        data.put("withholdingTax", 0.0);
        data.put("totalDeductions", 1452.5);
        data.put("totalBenefits", 3000.0);
        data.put("takeHomePay", 19647.5);
        return data;
    }

    @Test
    public void testGeneratePayslipPdf_WithValidData_ReturnsTrue() {
        File output = new File("test_payslip.pdf");
        boolean result = new ReportService().generatePayslipPdf(buildPayslipData(), output);
        assertTrue(result);
        if (output.exists()) output.delete();
    }

    @Test
    public void testGenerateAttendanceReportPdf_WithValidData_ReturnsTrue() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"10001", "John Doe", "IT", "2025-01-01", "08:00", "17:00", "8.0", "Manager", "Present"});
        File output = new File("test_attendance.pdf");
        boolean result = new ReportService().generateAttendanceReportPdf(rows, "January 2025", "IT", "admin", output);
        assertTrue(result);
        if (output.exists()) output.delete();
    }

    @Test
    public void testGeneratePayrollSummaryPdf_WithValidData_ReturnsTrue() {
        Map<String, Object> row = new HashMap<>();
        row.put("empId", "10001");
        row.put("employeeName", "John Doe");
        row.put("department", "IT");
        row.put("position", "Developer");
        row.put("grossIncome", 18100.0);
        row.put("totalDeductions", 1452.5);
        row.put("netPay", 19647.5);
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(row);
        File output = new File("test_payroll_summary.pdf");
        boolean result = new ReportService().generatePayrollSummaryPdf(rows, "January 2025", "IT", "admin", output);
        assertTrue(result);
        if (output.exists()) output.delete();
    }

    @Test
    public void testGenerateAttendanceTimecardPdf_WithValidData_ReturnsTrue() {
        Map<String, Object> row = new HashMap<>();
        row.put("empId", "10001");
        row.put("employeeName", "John Doe");
        row.put("position", "Developer");
        row.put("department", "IT");
        row.put("periodEndDate", "2025-01-31");
        row.put("date", "2025-01-01");
        row.put("day", "Monday");
        row.put("timeIn", "08:00");
        row.put("breakOut", "12:00");
        row.put("breakIn", "13:00");
        row.put("timeOut", "17:00");
        row.put("totalHours", "8.0");
        row.put("remarks", "");
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(row);
        File output = new File("test_timecard.pdf");
        boolean result = new ReportService().generateAttendanceTimecardPdf(rows, "admin", output);
        assertTrue(result);
        if (output.exists()) output.delete();
    }

    @Test
    public void testExportReportWithEmptyData_Payslip_ReturnsTrue() {
        ReportService service = new ReportService();
        Map<String, Object> emptyPayslipData = new HashMap<>();
        emptyPayslipData.put("payslipNo", "PS-EMPTY");
        emptyPayslipData.put("employeeName", "Test User");
        emptyPayslipData.put("empId", "99999");
        emptyPayslipData.put("employeePosition", "Test");
        emptyPayslipData.put("department", "Test");
        emptyPayslipData.put("periodStartDate", LocalDate.of(2025, 1, 1));
        emptyPayslipData.put("periodEndDate", LocalDate.of(2025, 1, 31));
        emptyPayslipData.put("daysWorked", 0);
        emptyPayslipData.put("overtime", 0.0);
        emptyPayslipData.put("dailyRate", 0.0);
        emptyPayslipData.put("monthlyRate", 0.0);
        emptyPayslipData.put("riceSubsidy", 0.0);
        emptyPayslipData.put("phoneAllowance", 0.0);
        emptyPayslipData.put("clothingAllowance", 0.0);
        emptyPayslipData.put("grossIncome", 0.0);
        emptyPayslipData.put("socialSecuritySystem", 0.0);
        emptyPayslipData.put("philhealth", 0.0);
        emptyPayslipData.put("pagIbig", 0.0);
        emptyPayslipData.put("withholdingTax", 0.0);
        emptyPayslipData.put("totalDeductions", 0.0);
        emptyPayslipData.put("totalBenefits", 0.0);
        emptyPayslipData.put("takeHomePay", 0.0);

        File emptyPayslipFile = new File("test_empty_payslip.pdf");
        boolean result = service.generatePayslipPdf(emptyPayslipData, emptyPayslipFile);
        assertTrue(result);
        if (emptyPayslipFile.exists()) emptyPayslipFile.delete();
    }

    @Test
    public void testExportReportWithEmptyData_AttendanceReport_ReturnsTrue() {
        ReportService service = new ReportService();
        List<String[]> emptyAttendanceRows = new ArrayList<>();
        File emptyAttendanceFile = new File("test_empty_attendance.pdf");
        boolean result = service.generateAttendanceReportPdf(emptyAttendanceRows, "January 2025", "All Departments", "admin", emptyAttendanceFile);
        assertTrue(result);
        if (emptyAttendanceFile.exists()) emptyAttendanceFile.delete();
    }

    @Test
    public void testExportReportWithEmptyData_PayrollSummary_ReturnsTrue() {
        ReportService service = new ReportService();
        List<Map<String, Object>> emptyPayslipRows = new ArrayList<>();
        File emptySummaryFile = new File("test_empty_payroll_summary.pdf");
        boolean result = service.generatePayrollSummaryPdf(emptyPayslipRows, "January 2025", "All Departments", "admin", emptySummaryFile);
        assertTrue(result);
        if (emptySummaryFile.exists()) emptySummaryFile.delete();
    }

    @Test
    public void testGenerateAttendanceTimecardPdf_WithEmptyData_ReturnsFalse() {
        // Timecard generation requires at least one data row; empty list is rejected
        File output = new File("test_empty_timecard.pdf");
        boolean result = new ReportService().generateAttendanceTimecardPdf(new ArrayList<>(), "admin", output);
        assertFalse(result);
        if (output.exists()) output.delete();
    }
}
