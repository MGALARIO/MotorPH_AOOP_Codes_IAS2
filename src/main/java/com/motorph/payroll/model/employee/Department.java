package com.motorph.payroll.model.employee;

/**
 * Department enum for employee classification
 * Simple and extensible approach
 */
public enum Department {
    HR("Human Resources", "Employee management and welfare"),
    IT("Information Technology", "System maintenance and support"),
    FINANCE("Finance", "Financial planning and accounting"),
    PAYROLL("Payroll", "Employee compensation and compliance"),
    ADMIN("Administration", "Office management and support"),
    MARKETING("Marketing", "Sales and marketing"),
    SALES("Sales", "Revenue generation"),
    OPERATIONS("Operations", "Business operations");
    
    private final String displayName;
    private final String description;
    
    Department(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    @Override
    public String toString() {
        return displayName;
    }
}
