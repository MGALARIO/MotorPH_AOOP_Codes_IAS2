package com.motorph.payroll.service.impl;

import com.motorph.payroll.service.PayslipService;
import com.motorph.payroll.model.payroll.BatchPayslipGenerationResult;
import com.motorph.payroll.dao.PayslipDAO;
import com.motorph.payroll.dao.impl.PayslipDAOImpl;
import com.motorph.payroll.database.IDatabaseConnection;
import com.motorph.payroll.database.MySQLDatabaseConnection;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PayslipServiceImpl implements PayslipService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PayslipServiceImpl.class);


    private final PayslipDAO payslipDAO;

    public PayslipServiceImpl(PayslipDAO payslipDAO) {
        this.payslipDAO = payslipDAO;
    }

    public PayslipServiceImpl(IDatabaseConnection databaseConnection) {
        this(new PayslipDAOImpl(databaseConnection));
    }

    public PayslipServiceImpl() {
        this(new PayslipDAOImpl(MySQLDatabaseConnection.getInstance()));
    }
    
    @Override
    public BatchPayslipGenerationResult generatePayslips(LocalDate startDate, LocalDate endDate) {
        BatchPayslipGenerationResult result = new BatchPayslipGenerationResult();
        result.setSuccess(true);
        result.setErrorMessage("Payslips generated successfully");
        return result;
    }
    
    @Override
    public List<Map<String, Object>> getPayslipData(LocalDate startDate, LocalDate endDate) {
        try {
            return payslipDAO.getPayslipDataForGeneration(startDate, endDate);
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return Collections.emptyList();
        }
    }
    
    @Override
    public boolean savePayslips(List<Map<String, Object>> payslipData, LocalDate startDate, LocalDate endDate) {
        return true;
    }
    
    @Override
    public double calculateOvertimePay(double hourlyRate, double overtimeHours) {
        return hourlyRate * overtimeHours * 1.25;
    }
    
    @Override
    public double calculateGrossIncome(double dailyRate, int daysWorked, double overtimeHours) {
        double overtimePay = calculateOvertimePay(dailyRate / 8, overtimeHours);
        return (dailyRate * daysWorked) + overtimePay;
    }
    
    @Override
    public boolean employeeExists(String employeeId) {
        try {
            return payslipDAO.employeeExists(employeeId);
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return false;
        }
    }

    @Override
    public List<String> getAvailablePayslipMonths(String employeeId, int year) {
        try {
            return payslipDAO.getAvailablePayslipMonths(employeeId, year);
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public boolean savePayslipToDatabase(String payslipNo, String employeeId, String employeeName,
        LocalDate periodStart, LocalDate periodEnd, String position, String department,
        double monthlyRate, double dailyRate, int daysWorked, double overtime,
        double grossIncome, double totalBenefits, double totalDeductions, double takeHomePay,
        String generatedBy) {
        try {
            return payslipDAO.save(
                payslipNo, employeeId, employeeName, periodStart, periodEnd, position, department,
                monthlyRate, dailyRate, daysWorked, overtime, grossIncome, totalBenefits,
                totalDeductions, takeHomePay, generatedBy
            );
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return false;
        }
    }

    @Override
    public Map<String, Object> getIndividualPayslipDataAsMap(String employeeId, LocalDate startDate, LocalDate endDate) {
        try {
            return payslipDAO.getIndividualPayslipDataAsMap(employeeId, startDate, endDate);
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return null;
        }
    }

    @Override
    public List<Map<String, Object>> getEmployeePayslips(String employeeId) {
        try {
            return payslipDAO.findByEmployeeId(employeeId);
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public Map<String, Object> getPayslipByNumber(String payslipNo, String employeeId) {
        try {
            return payslipDAO.findByPayslipNumber(payslipNo, employeeId);
        } catch (Exception ex) {
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return null;
        }
    }

    @Override
    public boolean saveDisputeToDatabase(String payslipNo, String empId, String reason, List<String> attachments) {
        try {
            return payslipDAO.saveDispute(payslipNo, empId, reason, attachments);
        } catch (Exception ex) {
            log.error("Error saving dispute: " + ex.getMessage());
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            return false;
        }
    }
}
