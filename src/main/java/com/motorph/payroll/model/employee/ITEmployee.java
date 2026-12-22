package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * IT Department employee - extends RankAndFile with IT-specific behavior.
 *
 * OOP concepts demonstrated:
 *  - Inheritance: extends RankAndFile, which extends Employee (3-level chain)
 *  - Overriding: overrides getEmployeeType(), calculateBonus(),
 *                getDepartmentCapabilities(), toString()
 *  - Encapsulation: IT-specific fields (accessLevel, primaryTech) are private
 *  - Overloading: two constructors (minimal and full)
 *  - Polymorphism: can be stored as Employee, RankAndFile, or ITEmployee reference
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class ITEmployee extends RankAndFile {

    private int    accessLevel;   // 1 = read-only, 2 = standard, 3 = admin
    private String primaryTech;   // e.g. "Java", "Python", "DevOps"

    /** Minimal constructor; access level defaults to 1. */
    public ITEmployee(String employeeId, String firstName, String lastName,
                      String position, EmployeeLevel role,
                      LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position,
              Department.IT, role, hireDate, baseSalary);
        this.accessLevel = role.isSeniorLevel() ? 3 : 2;
        this.primaryTech = "General";
    }

    /**
     * Full constructor overload with access level and primary technology.
     * Demonstrates constructor overloading.
     */
    public ITEmployee(String employeeId, String firstName, String lastName,
                      String position, EmployeeLevel role,
                      LocalDate hireDate, double baseSalary,
                      int accessLevel, String primaryTech) {
        super(employeeId, firstName, lastName, position,
              Department.IT, role, hireDate, baseSalary);
        setAccessLevel(accessLevel);
        this.primaryTech = primaryTech;
    }

    @Override
    public String getEmployeeType() {
        return "IT Employee";
    }

    /**
     * IT bonus includes a tech allowance for admin-level staff.
     * Overrides the role-based bonus from RankAndFile.
     */
    @Override
    public double calculateBonus() {
        double base = super.calculateBonus();
        return accessLevel == 3 ? base + 3_000.0 : base;
    }

    @Override
    public String getDepartmentCapabilities() {
        StringBuilder sb = new StringBuilder("IT Capabilities: ");
        if (hasAdminAccess())    sb.append("Admin Access, ");
        if (canDeployCode())     sb.append("Deploy Code, ");
        if (canManageServers())  sb.append("Manage Servers, ");
        sb.append("[Access Level: ").append(accessLevel).append("]");
        return sb.toString();
    }

    @Override
    public String toString() {
        return "ITEmployee{" + getFullName() + ", level=" + getRole() +
               ", accessLevel=" + accessLevel + ", tech=" + primaryTech + "}";
    }

    public int    getAccessLevel() { return accessLevel; }
    public String getPrimaryTech() { return primaryTech; }

    public void setAccessLevel(int accessLevel) {
        if (accessLevel < 1 || accessLevel > 3) {
            throw new IllegalArgumentException("Access level must be 1 (read), 2 (standard), or 3 (admin)");
        }
        this.accessLevel = accessLevel;
    }

    public boolean canDeployCode()    { return accessLevel >= 2; }
    public boolean canManageServers() { return accessLevel == 3; }
    public boolean canAccessProdDB()  { return accessLevel == 3 && getRole().isSeniorLevel(); }
}
