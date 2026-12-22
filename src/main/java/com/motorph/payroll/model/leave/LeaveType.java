package com.motorph.payroll.model.leave;

/**
 * Enum for Leave Types with business rules
 * Industry standard type-safe enum
 */
public enum LeaveType {
    SICK_LEAVE("SL", "Sick Leave", 5.0, true, true),
    VACATION_LEAVE("VL", "Vacation Leave", 15.0, true, true),
    EMERGENCY_LEAVE("EL", "Emergency Leave", 3.0, true, true),
    MATERNITY_LEAVE("ML", "Maternity Leave", 105.0, true, true),
    PATERNITY_LEAVE("PTL", "Paternity Leave", 7.0, true, true),
    PERSONAL_LEAVE("PL", "Personal Leave", 5.0, true, true);

    private final String code;
    private final String displayName;
    private final double defaultDays;
    private final boolean isPaid;
    private final boolean requiresApproval;

    LeaveType(String code, String displayName, double defaultDays, boolean isPaid, boolean requiresApproval) {
        this.code = code;
        this.displayName = displayName;
        this.defaultDays = defaultDays;
        this.isPaid = isPaid;
        this.requiresApproval = requiresApproval;
    }

    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }
    public double getDefaultDays() { return defaultDays; }
    public boolean isPaid() { return isPaid; }
    public boolean requiresApproval() { return requiresApproval; }

    /**
     * Find LeaveType by code (e.g., "SL" -> SICK_LEAVE)
     */
    public static LeaveType fromCode(String code) {
        if (code == null) return null;
        
        for (LeaveType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown leave type code: " + code);
    }

    /**
     * Find LeaveType by display name (e.g., "Sick Leave" -> SICK_LEAVE)
     */
    public static LeaveType fromDisplayName(String displayName) {
        if (displayName == null) return null;
        
        for (LeaveType type : values()) {
            if (type.displayName.equalsIgnoreCase(displayName)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown leave type: " + displayName);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
