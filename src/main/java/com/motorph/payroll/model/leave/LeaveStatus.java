package com.motorph.payroll.model.leave;

/**
 * Enum for Leave Status with business rules
 * Industry standard type-safe enum
 */
public enum LeaveStatus {
    SENT("Sent", "Submitted and waiting to be received"),
    RECEIVED("Received", "Received by HR, waiting for approval"),
    APPROVED("Approved", "Approved by manager"),
    REJECTED("Rejected", "Rejected by manager"),
    CANCELLED("Cancelled", "Cancelled by employee");

    private final String displayName;
    private final String description;

    LeaveStatus(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }

    /**
     * Check if status allows modification
     */
    public boolean isModifiable() {
        return this == SENT || this == RECEIVED || this == APPROVED;
    }

    /**
     * Check if status is final (no further changes allowed)
     */
    public boolean isFinal() {
        return this == REJECTED || this == CANCELLED;
    }

    /**
     * Check if status can be approved
     */
    public boolean canBeApproved() {
        return this == RECEIVED;
    }

    /**
     * Check if status can be rejected
     */
    public boolean canBeRejected() {
        return this == RECEIVED;
    }

    /**
     * Check if status can be marked as received
     */
    public boolean canBeReceived() {
        return this == SENT;
    }

    /**
     * Check if status can be cancelled
     */
    public boolean canBeCancelled() {
        return this == SENT || this == RECEIVED || this == APPROVED;
    }

    /**
     * Find LeaveStatus by display name
     */
    public static LeaveStatus fromDisplayName(String displayName) {
        if (displayName == null) return null;
        
        for (LeaveStatus status : values()) {
            if (status.displayName.equalsIgnoreCase(displayName)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown leave status: " + displayName);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
