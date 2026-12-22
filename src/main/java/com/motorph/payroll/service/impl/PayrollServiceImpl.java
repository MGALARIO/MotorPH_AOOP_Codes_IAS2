package com.motorph.payroll.service.impl;

import com.motorph.payroll.service.PayrollService;
import com.motorph.payroll.model.payroll.PayrollSummaryReport;
import com.motorph.payroll.dao.AttendanceDAO;
import com.motorph.payroll.dao.PayrollDAO;
import com.motorph.payroll.dao.impl.AttendanceDAOImpl;
import com.motorph.payroll.dao.impl.PayrollDAOImpl;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;
import com.motorph.payroll.util.DeductionCalculator;

import java.time.LocalDate;
import java.util.*;

/**
 * Implementation of PayrollService
 * Handles payroll-related business logic; delegates payroll transaction
 * persistence to {@link PayrollDAO} and attendance-derived reads
 * ({@link #getActualDaysWorked}, {@link #getActualOvertimeHours},
 * {@link #getActualLateMinutes}, holiday work) to {@link AttendanceDAO}.
 */
public class PayrollServiceImpl implements PayrollService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PayrollServiceImpl.class);


    private final PayrollDAO payrollDAO;
    private final AttendanceDAO attendanceDAO;
    private static final double PHILHEALTH_MAX = 900.0;
    private static final double PAGIBIG_MAX = 100.0;
    private static final double DAYS_PER_MONTH = 30.0;
    private static final double HOURS_PER_DAY = 8.0;
    private static final double OVERTIME_MULTIPLIER = 1.25;
    private static final double SPECIAL_HOLIDAY_PREMIUM = 0.30;
    private final DeductionCalculator deductionCalculator;

    public PayrollServiceImpl(IDatabaseConnection databaseConnection) {
        this(databaseConnection, new PhilippineDeductionCalculator());
    }

    public PayrollServiceImpl(IDatabaseConnection databaseConnection,
                              DeductionCalculator deductionCalculator) {
        this(databaseConnection, deductionCalculator, new AttendanceDAOImpl(databaseConnection));
    }

    public PayrollServiceImpl(IDatabaseConnection databaseConnection,
                              DeductionCalculator deductionCalculator,
                              AttendanceDAO attendanceDAO) {
        this.payrollDAO = new PayrollDAOImpl(databaseConnection);
        this.attendanceDAO = attendanceDAO;
        this.deductionCalculator = Objects.requireNonNull(deductionCalculator);
    }

    public PayrollServiceImpl() {
        this(MySQLDatabaseConnection.getInstance());
    }

    @Override
    public PayrollSummaryReport getPayrollSummary(LocalDate startDate, LocalDate endDate) {
        PayrollSummaryReport report = new PayrollSummaryReport();
        report.setPeriodStart(startDate);
        report.setPeriodEnd(endDate);

        try {
            List<Map<String, Object>> employeeData = payrollDAO.getEmployeeDataForPayroll(startDate, endDate);

            int totalEmployees = employeeData.size();
            double totalGrossPayroll = 0;
            double totalNetPayroll = 0;

            for (Map<String, Object> empData : employeeData) {
                double monthlyRate = ((Number) empData.getOrDefault("monthlyRate", 0)).doubleValue();
                totalGrossPayroll += monthlyRate;
                totalNetPayroll += (monthlyRate * 0.85); // Approximate
            }

            report.setTotalEmployees(totalEmployees);
            report.setTotalGrossPay(totalGrossPayroll);
            report.setTotalNetPay(totalNetPayroll);
            report.setTotalDeductions(totalGrossPayroll - totalNetPayroll);

        } catch (Exception e) {
            log.error("Error generating payroll summary: " + e.getMessage());
        }

        return report;
    }

    @Override
    public PayrollSummaryReport generateMonthlySummaryReport(java.time.YearMonth month) {
        return getPayrollSummary(month.atDay(1), month.atEndOfMonth());
    }

    @Override
    public List<Map<String, Object>> getEmployeeDataForPayroll(LocalDate startDate, LocalDate endDate) {
        try {
            return payrollDAO.getEmployeeDataForPayroll(startDate, endDate);
        } catch (Exception e) {
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public List<Map<String, Object>> getPayrollTransactions(LocalDate startDate, LocalDate endDate) {
        try {
            return payrollDAO.getPayrollTransactions(startDate, endDate);
        } catch (Exception e) {
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public int getActualDaysWorked(String employeeId, LocalDate startDate, LocalDate endDate) {
        return attendanceDAO.getActualDaysWorked(employeeId, startDate, endDate);
    }

    @Override
    public double getActualOvertimeHours(String employeeId, LocalDate startDate, LocalDate endDate) {
        return attendanceDAO.getActualOvertimeHours(employeeId, startDate, endDate);
    }

    @Override
    public int getActualLateMinutes(String employeeId, LocalDate startDate, LocalDate endDate) {
        return attendanceDAO.getActualLateMinutes(employeeId, startDate, endDate);
    }

    @Override
    public double calculateSSSDeduction(double basicSalary) {
        return deductionCalculator.calculateSSS(basicSalary);
    }

    @Override
    public double calculatePhilHealthDeduction(double basicSalary) {
        return Math.min(deductionCalculator.calculatePhilHealth(basicSalary), PHILHEALTH_MAX);
    }

    @Override
    public double calculatePagIbigDeduction(double basicSalary) {
        return Math.min(deductionCalculator.calculatePagIbig(basicSalary), PAGIBIG_MAX);
    }

    @Override
    public double calculateTaxDeduction(double taxableIncome) {
        return deductionCalculator.calculateTax(taxableIncome);
    }

    @Override
    public double calculateOvertimePay(double basicSalary, double overtimeHours) {
        if (basicSalary <= 0 || overtimeHours <= 0) {
            return 0.0;
        }
        double hourlyRate = basicSalary / DAYS_PER_MONTH / HOURS_PER_DAY;
        return overtimeHours * hourlyRate * OVERTIME_MULTIPLIER;
    }

    @Override
    public double calculateLateDeduction(double basicSalary, int lateMinutes) {
        if (basicSalary <= 0 || lateMinutes <= 0) {
            return 0.0;
        }
        double dailyRate = basicSalary / DAYS_PER_MONTH;
        double lateHours = Math.min(lateMinutes / 60.0, HOURS_PER_DAY);
        return lateHours * (dailyRate / HOURS_PER_DAY);
    }

    @Override
    public double calculateHolidayPay(String employeeId, LocalDate startDate,
                                      LocalDate endDate, double dailyRate) {
        if (dailyRate <= 0 || startDate == null || endDate == null || startDate.isAfter(endDate)) {
            return 0.0;
        }

        Set<LocalDate> workedHolidayDates = new HashSet<>();
        for (Map<String, Object> attendance
                : attendanceDAO.getHolidayWorkAttendance(employeeId, startDate, endDate)) {
            if (Boolean.TRUE.equals(attendance.get("isWorked"))
                    || numberValue(attendance.get("hoursWorked")) > 0) {
                LocalDate date = localDateValue(attendance.get("holidayDate"));
                if (date != null) {
                    workedHolidayDates.add(date);
                }
            }
        }

        double additionalHolidayPay = 0.0;
        for (Map<String, Object> holiday : attendanceDAO.getHolidaysInPeriod(startDate, endDate)) {
            LocalDate date = localDateValue(holiday.get("holidayDate"));
            String type = String.valueOf(holiday.getOrDefault("holidayType", ""));
            boolean worked = date != null && workedHolidayDates.contains(date);

            if ("REGULAR".equalsIgnoreCase(type)) {
                additionalHolidayPay += dailyRate;
            } else if ("SPECIAL".equalsIgnoreCase(type) && worked) {
                additionalHolidayPay += dailyRate * SPECIAL_HOLIDAY_PREMIUM;
            }
        }
        return additionalHolidayPay;
    }

    private static double numberValue(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }

    private static LocalDate localDateValue(Object value) {
        if (value instanceof LocalDate) {
            return (LocalDate) value;
        }
        if (value instanceof java.sql.Date) {
            return ((java.sql.Date) value).toLocalDate();
        }
        return null;
    }

    @Override
    public boolean savePayrollData(List<Map<String, Object>> payrollData, LocalDate startDate, LocalDate endDate) {
        try {
            return payrollDAO.savePayrollData(payrollData, startDate, endDate);
        } catch (Exception e) {
            log.error("Error saving payroll data: " + e.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }
}
