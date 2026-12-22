package com.motorph.payroll.javafx.dashboard;

import com.motorph.payroll.javafx.BaseDashboard;
import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.model.auth.Role;

/**
 * Factory for creating the correct role-specific dashboard.
 * Centralises object creation so callers never reference concrete dashboard constructors.
 * Adding a new role requires only a new subclass and one new switch case here;
 * BaseDashboard.createContentArea() never changes (Open/Closed Principle).
 */
public class DashboardFactory {

    /**
     * Creates and returns the appropriate role dashboard for the given user.
     *
     * @param user the authenticated user whose role determines the dashboard type
     * @return a BaseDashboard subclass configured for the user's role
     */
    public static BaseDashboard create(User user) {
        if (user == null) throw new IllegalArgumentException("User must not be null");

        Role role = user.getRole();
        if (role == null) return new EmployeeDashboard(user); // safe fallback

        switch (role) {
            case EMPLOYEE:   return new EmployeeDashboard(user);
            case HR:         return new HRDashboard(user);
            case FINANCE:
            case PAYROLL:    return new FinanceDashboard(user);
            case IT:         return new ITDashboard(user);
            case ADMIN:      return new AdminDashboard(user);
            case MANAGEMENT: return new ManagementDashboard(user);
            default:         return new EmployeeDashboard(user); // unknown role: least-privilege fallback
        }
    }

    private DashboardFactory() {}
}
