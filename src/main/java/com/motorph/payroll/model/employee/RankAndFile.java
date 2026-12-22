package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * Rank and File employee class with department-specific behavior
 * Represents non-managerial employees
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class RankAndFile extends Employee {
    private Department department;
    private EmployeeLevel role;
    private String employmentType;
    private String skillLevel;
    private double overtimeRate;
    
    public RankAndFile(String employeeId, String firstName, String lastName,
                          String position, Department department, EmployeeLevel role,
                          LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position, department.name(), hireDate, baseSalary);
        setDepartment(department);
        setRole(role);
        this.overtimeRate = 1.5; // Standard overtime rate
    }
    
    public RankAndFile(String employeeId, String firstName, String lastName,
                          String position, Department department, EmployeeLevel role,
                          String employmentType, String skillLevel, LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position, department.name(), hireDate, baseSalary);
        setDepartment(department);
        setRole(role);
        setEmploymentType(employmentType);
        setSkillLevel(skillLevel);
        this.overtimeRate = 1.5; // Standard overtime rate
    }
    
    @Override
    public double calculateBonus() {
        return getBaseSalaryValue() * role.getBonusMultiplier();
    }
    
    @Override
    public String getEmployeeType() {
        return "Rank and File";
    }
    
    @Override
    public double getMaxLeaveDays() {
        return role.getMaxLeaveDays();
    }
    
    public boolean canApproveLeave() {
        return department == Department.HR && role.isSeniorLevel();
    }
    
    public boolean canConductInterviews() {
        return department == Department.HR && role.isEntryLevel();
    }
    
    public boolean hasAdminAccess() {
        return department == Department.IT && role.isSeniorLevel();
    }
    
    public boolean canApproveExpenses(double amount) {
        if (department == Department.FINANCE && role.isSeniorLevel()) {
            return amount <= 10000; // Finance senior staff can approve up to 10k
        }
        return false;
    }
    
    public boolean canProcessPayroll() {
        return department == Department.PAYROLL && role.isSeniorLevel();
    }
    
    public boolean canGenerateReports() {
        return department == Department.PAYROLL && role.isSeniorLevel();
    }
    
    public Department getDepartmentEnum() {
        return department;
    }
    
    @Override
    public String getDepartment() {
        return department.name();
    }
    
    public void setDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("Department cannot be null");
        }
        this.department = department;
    }
    
    public EmployeeLevel getRole() {
        return role;
    }
    
    public void setRole(EmployeeLevel role) {
        if (role == null) {
            throw new IllegalArgumentException("Role cannot be null");
        }
        this.role = role;
    }
    
    public String getEmploymentType() {
        return employmentType;
    }
    
    public void setEmploymentType(String employmentType) {
        if (employmentType == null || employmentType.trim().isEmpty()) {
            throw new IllegalArgumentException("Employment type cannot be null or empty");
        }
        String[] validTypes = {"Full-time", "Part-time", "Contract", "Intern", "Probationary"};
        boolean isValid = false;
        for (String validType : validTypes) {
            if (validType.equalsIgnoreCase(employmentType.trim())) {
                isValid = true;
                break;
            }
        }
        if (!isValid) {
            throw new IllegalArgumentException("Invalid employment type. Must be: Full-time, Part-time, Contract, Intern, or Probationary");
        }
        this.employmentType = employmentType.trim();
    }
    
    public String getSkillLevel() {
        return skillLevel;
    }
    
    public void setSkillLevel(String skillLevel) {
        if (skillLevel == null || skillLevel.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill level cannot be null or empty");
        }
        String[] validLevels = {"Junior", "Mid-level", "Senior", "Expert", "Lead"};
        boolean isValid = false;
        for (String validLevel : validLevels) {
            if (validLevel.equalsIgnoreCase(skillLevel.trim())) {
                isValid = true;
                break;
            }
        }
        if (!isValid) {
            throw new IllegalArgumentException("Invalid skill level. Must be: Junior, Mid-level, Senior, Expert, or Lead");
        }
        this.skillLevel = skillLevel.trim();
    }
    
    public double getOvertimeRate() {
        return overtimeRate;
    }
    
    public void setOvertimeRate(double overtimeRate) {
        if (overtimeRate < 1.0) {
            throw new IllegalArgumentException("Overtime rate cannot be less than 1.0");
        }
        if (overtimeRate > 3.0) {
            throw new IllegalArgumentException("Overtime rate cannot exceed 3.0");
        }
        this.overtimeRate = overtimeRate;
    }
    
    public double calculateOvertimePay(double overtimeHours) {
        if (overtimeHours < 0) {
            throw new IllegalArgumentException("Overtime hours cannot be negative");
        }
        if (overtimeHours > 100) {
            throw new IllegalArgumentException("Overtime hours cannot exceed 100 per month");
        }
        
        double hourlyRate = getBaseSalaryValue() / 160; // Assuming 160 working hours per month
        return hourlyRate * overtimeHours * overtimeRate;
    }
    
    public String getDepartmentCapabilities() {
        StringBuilder capabilities = new StringBuilder();
        capabilities.append("Department: ").append(department.getDisplayName()).append("\n");
        capabilities.append("Role: ").append(role.getDisplayName()).append("\n");
        capabilities.append("Capabilities: ");
        
        switch (department) {
            case HR:
                if (canApproveLeave()) capabilities.append("Can approve leave requests, ");
                if (canConductInterviews()) capabilities.append("Can conduct interviews, ");
                break;
            case IT:
                if (hasAdminAccess()) capabilities.append("Has admin access, ");
                break;
            case FINANCE:
                if (canApproveExpenses(1000)) capabilities.append("Can approve expenses, ");
                break;
            case PAYROLL:
                if (canProcessPayroll()) capabilities.append("Can process payroll, ");
                if (canGenerateReports()) capabilities.append("Can generate reports, ");
                break;
            case OPERATIONS:
                capabilities.append("Can manage operations, ");
                break;
            case ADMIN:
                capabilities.append("Can handle admin tasks, ");
                break;
            case MARKETING:
                capabilities.append("Can create marketing campaigns, ");
                break;
            case SALES:
                capabilities.append("Can manage sales, ");
                break;
            default:
                break;
        }
        
        return capabilities.toString();
    }
    
    @Override
    public String toString() {
        return "RankAndFile " + getFullName() + " (" + department.getDisplayName() + ", " + role.getDisplayName() + ")";
    }
}
