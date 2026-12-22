package com.motorph.payroll.model.employee;

/**
 * Employee Level enum representing employee hierarchy levels

 */
public enum EmployeeLevel {
    INTERN("Intern", "Learning position", 0.05),
    JUNIOR("Junior", "Entry level position", 0.08),
    REGULAR("Regular", "Standard employee", 0.10),
    SENIOR("Senior", "Experienced employee", 0.15),
    MANAGER("Manager", "Team leader", 0.20),
    EXECUTIVE("Executive", "Senior leadership", 0.25);
    
    private final String displayName;
    private final String description;
    private final double bonusMultiplier;
    
    EmployeeLevel(String displayName, String description, double bonusMultiplier) {
        this.displayName = displayName;
        this.description = description;
        this.bonusMultiplier = bonusMultiplier;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    public double getBonusMultiplier() {
        return bonusMultiplier;
    }
    
    public boolean isManagementRole() {
        return this == MANAGER || this == EXECUTIVE;
    }
    
    public boolean isSeniorLevel() {
        return this == SENIOR || this == MANAGER || this == EXECUTIVE;
    }
    
    public boolean isEntryLevel() {
        return this == INTERN || this == JUNIOR;
    }
    
    public boolean canApproveExpenses() {
        return isManagementRole();
    }
    
    public boolean canHireEmployees() {
        return this == MANAGER || this == EXECUTIVE;
    }
    
    public boolean canSignContracts() {
        return this == EXECUTIVE;
    }
    
    public int getMaxLeaveDays() {
        switch (this) {
            case INTERN: return 10;
            case JUNIOR: return 12;
            case REGULAR: return 15;
            case SENIOR: return 18;
            case MANAGER: return 22;
            case EXECUTIVE: return 30;
            default: return 15;
        }
    }
    
    @Override
    public String toString() {
        return displayName;
    }
}
