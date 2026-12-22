package com.motorph.payroll.model.leave;

/**
 * Domain model for Leave Balance
 * Industry standard value object
 */
public class LeaveBalance {
    private Long balanceId;
    private String employeeId;
    private LeaveType leaveType;
    private int year;
    private double totalDays;
    private double usedDays;
    private double availableDays;

    public LeaveBalance() {}

    public LeaveBalance(String employeeId, LeaveType leaveType, int year, double totalDays) {
        this.employeeId = employeeId;
        this.leaveType = leaveType;
        this.year = year;
        this.totalDays = totalDays;
        this.usedDays = 0.0;
        this.availableDays = totalDays;
    }

    public Long getBalanceId() { return balanceId; }
    public void setBalanceId(Long balanceId) { this.balanceId = balanceId; }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }

    public LeaveType getLeaveType() { return leaveType; }
    public void setLeaveType(LeaveType leaveType) { this.leaveType = leaveType; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getTotalDays() { return totalDays; }
    public void setTotalDays(double totalDays) { 
        this.totalDays = totalDays;
        updateAvailableDays();
    }

    public double getUsedDays() { return usedDays; }
    public void setUsedDays(double usedDays) { 
        this.usedDays = usedDays;
        updateAvailableDays();
    }

    public double getAvailableDays() { return availableDays; }

    public boolean hasSufficientBalance(double requestedDays) {
        return availableDays >= requestedDays;
    }

    public boolean deductDays(double daysToDeduct) {
        if (!hasSufficientBalance(daysToDeduct)) {
            return false;
        }
        this.usedDays += daysToDeduct;
        updateAvailableDays();
        return true;
    }

    public boolean refundDays(double daysToRefund) {
        if (usedDays < daysToRefund) {
            return false;
        }
        this.usedDays -= daysToRefund;
        updateAvailableDays();
        return true;
    }

    public void updateAvailableDays() {
        this.availableDays = totalDays - usedDays;
    }

    public double getUtilizationPercentage() {
        if (totalDays == 0) return 0.0;
        return (usedDays / totalDays) * 100;
    }

    @Override
    public String toString() {
        return String.format("LeaveBalance{employeeId='%s', leaveType=%s, year=%d, used=%.1f, available=%.1f}", 
                employeeId, leaveType, year, usedDays, availableDays);
    }
}
