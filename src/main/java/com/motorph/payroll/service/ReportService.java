package com.motorph.payroll.service;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;

import java.io.File;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Service for generating JasperReports PDF reports.
 * Compiles .jrxml templates from resources, fills them with data, and exports to PDF.
 */
public class ReportService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ReportService.class);


    private static final String REPORTS_PATH = "/reports/";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMMM dd, yyyy");

    // ── Payslip Report ──────────────────────────────────────────────────────

    /**
     * Generates a payslip PDF and saves it to the specified file.
     * @param payslipData map containing all payslip fields from the database
     * @param outputFile  target PDF file
     * @return true if the PDF was generated successfully
     */
    public boolean generatePayslipPdf(Map<String, Object> payslipData, File outputFile) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("companyName",       "MotorPH");

            // Load logo from classpath
            java.net.URL logoUrl = getClass().getResource("/images/motorph-logo.png");
            params.put("logoPath", logoUrl != null ? logoUrl.toString() : "");

            params.put("payslipNo",         str(payslipData, "payslipNo"));
            params.put("employeeName",      str(payslipData, "employeeName"));
            params.put("empId",             str(payslipData, "empId"));
            params.put("position",          str(payslipData, "employeePosition"));
            params.put("department",        str(payslipData, "department"));

            // Safely handle dates
            Object startDateObj = payslipData.get("periodStartDate");
            Object endDateObj   = payslipData.get("periodEndDate");
            if (startDateObj instanceof LocalDate) {
                params.put("periodStart", ((LocalDate) startDateObj).format(DATE_FMT));
            } else if (startDateObj instanceof java.sql.Date) {
                params.put("periodStart", ((java.sql.Date) startDateObj).toLocalDate().format(DATE_FMT));
            } else {
                params.put("periodStart", startDateObj != null ? startDateObj.toString() : "N/A");
            }
            if (endDateObj instanceof LocalDate) {
                params.put("periodEnd", ((LocalDate) endDateObj).format(DATE_FMT));
            } else if (endDateObj instanceof java.sql.Date) {
                params.put("periodEnd", ((java.sql.Date) endDateObj).toLocalDate().format(DATE_FMT));
            } else {
                params.put("periodEnd", endDateObj != null ? endDateObj.toString() : "N/A");
            }

            int    daysWorked    = intVal(payslipData, "daysWorked");
            double overtimeHours = dbl(payslipData, "overtime");
            double dailyRate     = dbl(payslipData, "dailyRate");
            double monthlyRate   = dbl(payslipData, "monthlyRate");

            params.put("daysWorked",        daysWorked);
            params.put("overtimeHours",     overtimeHours);
            params.put("monthlyRate",       monthlyRate);
            params.put("dailyRate",         dailyRate);
            params.put("basicPayEarned",    dailyRate * daysWorked);
            params.put("overtimePay",       (dailyRate / 8.0) * 1.25 * overtimeHours);
            params.put("riceSubsidy",       dbl(payslipData, "riceSubsidy"));
            params.put("phoneAllowance",    dbl(payslipData, "phoneAllowance"));
            params.put("clothingAllowance", dbl(payslipData, "clothingAllowance"));
            params.put("grossIncome",       dbl(payslipData, "grossIncome"));
            params.put("sss",              dbl(payslipData, "socialSecuritySystem"));
            params.put("philhealth",       dbl(payslipData, "philhealth"));
            params.put("pagibig",          dbl(payslipData, "pagIbig"));
            params.put("withholdingTax",   dbl(payslipData, "withholdingTax"));
            params.put("totalDeductions",  dbl(payslipData, "totalDeductions"));
            params.put("totalBenefits",    dbl(payslipData, "totalBenefits"));
            params.put("takeHomePay",      dbl(payslipData, "takeHomePay"));

            return exportPdf("payslip_report.jrxml", params, new JREmptyDataSource(), outputFile);
        } catch (Exception e) {
            log.error("[ReportService] Error generating payslip PDF: " + e.getMessage());
            log.error("Unhandled exception", e);
            return false;
        }
    }

    // ── Attendance Report ────────────────────────────────────────────────────

    /**
     * Generates an attendance report PDF.
     * @param attendanceRows list of String[] rows: [empId, empName, department, date, timeIn, timeOut, netHrs, supervisor, status]
     * @param reportPeriod   display string for the report period
     * @param generatedBy    username who generated the report
     * @param outputFile     target PDF file
     * @return true if the PDF was generated successfully
     */
    public boolean generateAttendanceReportPdf(List<String[]> attendanceRows, String reportPeriod,
                                                String reportDepartment, String generatedBy, File outputFile) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("reportPeriod",     reportPeriod);
            params.put("reportDepartment", reportDepartment != null ? reportDepartment : "All Departments");
            params.put("generatedBy",      generatedBy);
            params.put("generatedDate",    LocalDate.now().format(DATE_FMT));

            if (getClass().getResource("/images/motorph-logo.png") != null) {
                params.put("logoPath", getClass().getResource("/images/motorph-logo.png").toString());
            } else {
                params.put("logoPath", "");
            }

            List<Map<String, Object>> dataList = new ArrayList<>();
            for (String[] row : attendanceRows) {
                Map<String, Object> map = new HashMap<>();
                map.put("empId",        row.length > 0 ? row[0] : "");
                map.put("employeeName", row.length > 1 ? row[1] : "");
                map.put("department",   row.length > 2 ? row[2] : "");
                map.put("date",         row.length > 3 ? row[3] : "");
                map.put("timeIn",       row.length > 4 ? row[4] : "");
                map.put("timeOut",      row.length > 5 ? row[5] : "");
                map.put("netHours",     row.length > 6 ? row[6] : "");
                map.put("status",       row.length > 8 ? row[8] : "");
                dataList.add(map);
            }

            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(dataList);
            return exportPdf("attendance_report.jrxml", params, dataSource, outputFile);
        } catch (Exception e) {
            log.error("Error generating attendance PDF: " + e.getMessage());
            log.error("Unhandled exception", e);
            return false;
        }
    }

    // ── Payroll Summary Report ───────────────────────────────────────────────

    /**
     * Generates a payroll summary report PDF.
     * @param payslipRows list of maps with keys: empId, employeeName, department, position, grossIncome, totalDeductions, netPay
     * @param reportPeriod display string for the report period
     * @param generatedBy  username who generated the report
     * @param outputFile   target PDF file
     * @return true if the PDF was generated successfully
     */
    public boolean generatePayrollSummaryPdf(List<Map<String, Object>> payslipRows, String reportPeriod,
                                              String reportDepartment, String generatedBy, File outputFile) {
        try {
            double totalGross = 0, totalDed = 0, totalNet = 0;
            for (Map<String, Object> row : payslipRows) {
                totalGross += dbl(row, "grossIncome");
                totalDed   += dbl(row, "totalDeductions");
                totalNet   += dbl(row, "netPay");
            }

            Map<String, Object> params = new HashMap<>();
            params.put("reportPeriod",      reportPeriod);
            params.put("reportDepartment",  reportDepartment != null && !reportDepartment.isEmpty() ? reportDepartment : "All Departments");
            params.put("generatedBy",       generatedBy);
            params.put("generatedDate",     LocalDate.now().format(DATE_FMT));
            params.put("totalEmployees",    payslipRows.size());
            params.put("totalGross",        totalGross);
            params.put("totalDeductions",   totalDed);
            params.put("totalNet",          totalNet);

            // Load logo from classpath
            if (getClass().getResource("/images/motorph-logo.png") != null) {
                params.put("logoPath", getClass().getResource("/images/motorph-logo.png").toString());
            } else {
                params.put("logoPath", "");
            }

            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(payslipRows);
            return exportPdf("payroll_summary_report.jrxml", params, dataSource, outputFile);
        } catch (Exception e) {
            log.error("Error generating payroll summary PDF: " + e.getMessage());
            log.error("Unhandled exception", e);
            return false;
        }
    }

    // ── Attendance Timecard Report ─────────────────────────────────────────────

    /**
     * Generates an employee timecard PDF.
     * @param timecardRows list of maps with keys: empId, employeeName, position, department, periodEndDate, date, day, timeIn, breakOut, breakIn, timeOut, totalHours, remarks
     * @param generatedBy  username who generated the report
     * @param outputFile   target PDF file
     * @return true if the PDF was generated successfully
     */
    public boolean generateAttendanceTimecardPdf(List<Map<String, Object>> timecardRows, String generatedBy, File outputFile) {
        try {
            if (timecardRows.isEmpty()) return false;
            Map<String, Object> first = timecardRows.get(0);

            // Extract employee-level info from first row and pass as parameters
            String pos  = String.valueOf(first.getOrDefault("position",   ""));
            String dept = String.valueOf(first.getOrDefault("department",  ""));

            Map<String, Object> params = new HashMap<>();
            params.put("generatedBy",   generatedBy);
            params.put("generatedDate", LocalDate.now().format(DATE_FMT));
            params.put("empId",         String.valueOf(first.getOrDefault("empId",        "")));
            params.put("employeeName",  String.valueOf(first.getOrDefault("employeeName", "")));
            params.put("positionDept",  pos + " / " + dept);
            params.put("periodEndDate", String.valueOf(first.getOrDefault("periodEndDate", "")));

            if (getClass().getResource("/images/motorph-logo.png") != null) {
                params.put("logoPath", getClass().getResource("/images/motorph-logo.png").toString());
            } else {
                params.put("logoPath", "");
            }

            // Only row-level fields in the data source
            List<Map<String, Object>> rowData = new ArrayList<>();
            for (Map<String, Object> row : timecardRows) {
                Map<String, Object> r = new HashMap<>();
                r.put("date",       row.getOrDefault("date",       ""));
                r.put("day",        row.getOrDefault("day",        ""));
                r.put("timeIn",     row.getOrDefault("timeIn",     ""));
                r.put("breakOut",   row.getOrDefault("breakOut",   ""));
                r.put("breakIn",    row.getOrDefault("breakIn",    ""));
                r.put("timeOut",    row.getOrDefault("timeOut",    ""));
                r.put("totalHours", row.getOrDefault("totalHours", ""));
                r.put("remarks",    row.getOrDefault("remarks",    ""));
                rowData.add(r);
            }

            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(rowData);
            return exportPdf("attendance_timecard.jrxml", params, dataSource, outputFile);
        } catch (Exception e) {
            log.error("Error generating attendance timecard PDF: " + e.getMessage());
            log.error("Unhandled exception", e);
            return false;
        }
    }

    // ── Core export method ───────────────────────────────────────────────────

    private boolean exportPdf(String jrxmlFile, Map<String, Object> params,
                               JRDataSource dataSource, File outputFile) throws Exception {
        InputStream is = getClass().getResourceAsStream(REPORTS_PATH + jrxmlFile);
        if (is == null) {
            log.error("[ReportService] Report template not found: " + REPORTS_PATH + jrxmlFile);
            return false;
        }

        JasperReport jasperReport = JasperCompileManager.compileReport(is);
        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, params, dataSource);

        JRPdfExporter exporter = new JRPdfExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputFile));
        exporter.exportReport();

        return true;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static String str(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v != null ? v.toString() : "";
    }

    private static int intVal(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v instanceof Number) return ((Number) v).intValue();
        return 0;
    }

    private static double dbl(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v instanceof Number) return ((Number) v).doubleValue();
        return 0.0;
    }
}
