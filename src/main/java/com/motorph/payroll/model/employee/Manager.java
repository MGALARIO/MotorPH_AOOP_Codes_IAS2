package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * Manager class extending Employee directly.
 * Managers are a distinct employee type — not Rank-and-File with extra fields.
 * Department is stored as a plain String field inherited from Employee.
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class Manager extends Employee {
    private String managementLevel;
    private int teamSize;
    private double managementAllowance;
    
    public Manager(String employeeId, String firstName, String lastName, 
                   String position, String department, String managementLevel,
                   int teamSize, LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position, department, hireDate, baseSalary);
        setManagementLevel(managementLevel);
        setTeamSize(teamSize);
        this.managementAllowance = baseSalary * 0.15; // 15% management allowance
    }
    
    @Override
    public double calculateBonus() {
        return getPayrollBaseSalary() * 0.20 + (teamSize * 500); // 20% bonus + team bonus
    }
    
    @Override
    public String getEmployeeType() {
        return "Manager";
    }
    
    @Override
    public double getMaxLeaveDays() {
        return 25; // Managers get more leave days
    }
    
    public double getManagementAllowance() {
        return managementAllowance;
    }
    
    public void setManagementAllowance(double managementAllowance) {
        if (managementAllowance < 0) {
            throw new IllegalArgumentException("Management allowance cannot be negative");
        }
        if (managementAllowance > super.getBaseSalary() * 0.5) {
            throw new IllegalArgumentException("Management allowance cannot exceed 50% of base salary");
        }
        this.managementAllowance = managementAllowance;
    }
    
    public String getManagementLevel() {
        return managementLevel != null ? managementLevel : "Junior"; // Return defensive copy
    }
    
    public void setManagementLevel(String managementLevel) {
        if (managementLevel == null || managementLevel.trim().isEmpty()) {
            throw new IllegalArgumentException("Management level cannot be null or empty");
        }
        String[] validLevels = {"Junior", "Senior", "Lead", "Department Head", "Director", "VP", "C-Level"};
        boolean isValid = false;
        for (String validLevel : validLevels) {
            if (validLevel.equalsIgnoreCase(managementLevel.trim())) {
                isValid = true;
                break;
            }
        }
        if (!isValid) {
            throw new IllegalArgumentException("Invalid management level. Must be: Junior, Senior, Lead, Department Head, Director, VP, or C-Level");
        }
        this.managementLevel = managementLevel.trim();
    }
    
    public int getTeamSize() {
        return teamSize;
    }
    
    public void setTeamSize(int teamSize) {
        if (teamSize < 0) {
            throw new IllegalArgumentException("Team size cannot be negative");
        }
        if (teamSize > 100) {
            throw new IllegalArgumentException("Team size cannot exceed 100 employees");
        }
        this.teamSize = teamSize;
    }
    
    public boolean isExecutiveLevel() {
        return "Director".equals(managementLevel) || "VP".equals(managementLevel) || "C-Level".equals(managementLevel);
    }
    
    public boolean isSeniorManager() {
        return "Senior".equals(managementLevel) || "Lead".equals(managementLevel) || isExecutiveLevel();
    }
    
    public double getTotalCompensation() {
        return super.getBaseSalary() + managementAllowance;
    }
    
    public double getManagementPercentage() {
        return super.getBaseSalary() > 0 ? (managementAllowance / super.getBaseSalary()) * 100 : 0;
    }
    
    /**
     * Returns base salary inclusive of management allowance.
     * Overrides Employee.getBaseSalary() so that payroll calculators
     * can call getBaseSalary() uniformly without instanceof checks.
     */
    @Override
    public double getBaseSalary() {
        return super.getBaseSalary() + managementAllowance;
    }

    /** @deprecated Use {@link #getBaseSalary()} instead; kept for source compatibility. */
    @Deprecated
    public double getPayrollBaseSalary() {
        return getBaseSalary();
    }
    
    @Override
    public String toString() {
        return "Manager{" +
                "employeeId='" + getEmployeeId() + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", position='" + getPosition() + '\'' +
                ", department='" + getDepartment() + '\'' +
                ", managementLevel='" + getManagementLevel() + '\'' +
                ", teamSize=" + teamSize +
                ", baseSalary=" + getPayrollBaseSalary() +
                ", managementAllowance=" + managementAllowance +
                '}';
    }
}
