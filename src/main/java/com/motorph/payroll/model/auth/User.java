package com.motorph.payroll.model.auth;

/**
 * Represents a logged-in system user with a role and account status.
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class User {
    private String employeeId;
    private String username;
    private String password;
    private Role role;
    private String fullName;
    private boolean active;
    private boolean supervisor;
    private String positionTitle;

    public User(String username, String password, Role role, String fullName) {
        setUsername(username);
        setPassword(password);
        setRole(role);
        setFullName(fullName);
        this.active = true;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        if (employeeId == null || employeeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee ID cannot be null or empty");
        }
        if (employeeId.length() < 3) {
            throw new IllegalArgumentException("Employee ID must be at least 3 characters");
        }
        if (employeeId.length() > 50) {
            throw new IllegalArgumentException("Employee ID cannot exceed 50 characters");
        }
        this.employeeId = employeeId.trim();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be null or empty");
        }
        if (username.length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters");
        }
        if (username.length() > 50) {
            throw new IllegalArgumentException("Username cannot exceed 50 characters");
        }
        this.username = username.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        this.password = password.trim();
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role cannot be null");
        }
        this.role = role;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name cannot be null or empty");
        }
        if (fullName.length() > 100) {
            throw new IllegalArgumentException("Full name cannot exceed 100 characters");
        }
        this.fullName = fullName.trim();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isSupervisor() {
        return supervisor;
    }

    public void setSupervisor(boolean supervisor) {
        this.supervisor = supervisor;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public boolean hasRole(Role roleToCheck) {
        return this.role == roleToCheck;
    }

    public boolean canAccessAdminFeatures() {
        return role.canAccessAdminFeatures();
    }

    public boolean canAccessHRFeatures() {
        return role.canAccessHRFeatures();
    }

    public boolean canAccessFinanceFeatures() {
        return role.canAccessFinanceFeatures();
    }

    public boolean canAccessITFeatures() {
        return role.canAccessITFeatures();
    }

    public boolean canAccessPayrollFeatures() {
        return role.canAccessPayrollFeatures();
    }

    public boolean canManageEmployees() {
        return role.canManageEmployees();
    }

    public boolean canViewAllReports() {
        return role.canViewAllReports();
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public boolean isValid() {
        return username != null && !username.isEmpty() &&
               password != null && !password.isEmpty() &&
               role != null &&
               fullName != null && !fullName.isEmpty();
    }

    @Override
    public String toString() {
        return "User{" +
                "username='" + username + '\'' +
                ", role=" + role +
                ", fullName='" + fullName + '\'' +
                ", active=" + active +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return username.equals(user.username);
    }

    @Override
    public int hashCode() {
        return username.hashCode();
    }
}
