package com.motorph.payroll.model.auth;

/**
 * Role enum representing system access roles
 * Replaces the redundant UserRole class
 */
public enum Role {
    ADMIN("Administrator", "System administrator with full access"),
    MANAGEMENT("Management", "Management staff with elevated access"),
    HR("HR", "Human Resources staff"),
    FINANCE("Finance", "Finance department staff"),
    PAYROLL("Payroll", "Payroll department staff"),
    IT("IT", "Information Technology staff"),
    EMPLOYEE("Employee", "Regular employee with basic access");
    
    private final String displayName;
    private final String description;
    
    Role(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    public boolean canAccessAdminFeatures() {
        return this == ADMIN || this == MANAGEMENT;
    }
    
    public boolean canAccessHRFeatures() {
        return this == ADMIN || this == MANAGEMENT || this == HR;
    }
    
    public boolean canAccessFinanceFeatures() {
        return this == ADMIN || this == MANAGEMENT || this == FINANCE || this == PAYROLL;
    }
    
    public boolean canAccessITFeatures() {
        return this == ADMIN || this == MANAGEMENT || this == IT;
    }
    
    public boolean canAccessPayrollFeatures() {
        return this == ADMIN || this == MANAGEMENT || this == PAYROLL || this == FINANCE;
    }
    
    public boolean canManageEmployees() {
        return this == ADMIN || this == MANAGEMENT || this == HR;
    }
    
    public boolean canViewAllReports() {
        return this == ADMIN || this == MANAGEMENT;
    }
    
    @Override
    public String toString() {
        return displayName;
    }
}
