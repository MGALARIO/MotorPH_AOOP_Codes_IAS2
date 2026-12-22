package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * Finance Department employee - extends RankAndFile with Finance-specific behavior.
 *
 * OOP concepts demonstrated:
 *  - Inheritance: extends RankAndFile, which extends Employee (3-level chain)
 *  - Overriding: overrides getEmployeeType(), calculateBonus(),
 *                getDepartmentCapabilities(), toString()
 *  - Encapsulation: Finance-specific fields (approvalLimit, isCPA) are private
 *  - Overloading: two constructors (minimal and full)
 *  - Polymorphism: can be stored as Employee, RankAndFile, or FinanceEmployee reference
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class FinanceEmployee extends RankAndFile {

    private double  approvalLimit; // maximum expense amount this employee can approve
    private boolean isCPA;         // Certified Public Accountant

    /** Minimal constructor; approval limit derived from level, CPA defaults to false. */
    public FinanceEmployee(String employeeId, String firstName, String lastName,
                           String position, EmployeeLevel role,
                           LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position,
              Department.FINANCE, role, hireDate, baseSalary);
        this.approvalLimit = role.isSeniorLevel() ? 50_000.0 : 10_000.0;
        this.isCPA         = false;
    }

    /**
     * Full constructor overload with approval limit and CPA flag.
     * Demonstrates constructor overloading.
     */
    public FinanceEmployee(String employeeId, String firstName, String lastName,
                           String position, EmployeeLevel role,
                           LocalDate hireDate, double baseSalary,
                           double approvalLimit, boolean isCPA) {
        super(employeeId, firstName, lastName, position,
              Department.FINANCE, role, hireDate, baseSalary);
        setApprovalLimit(approvalLimit);
        this.isCPA = isCPA;
    }

    @Override
    public String getEmployeeType() {
        return "Finance Employee";
    }

    /**
     * Finance bonus includes a CPA premium.
     * Overrides the role-based bonus from RankAndFile.
     */
    @Override
    public double calculateBonus() {
        double base = super.calculateBonus();
        return isCPA ? base + 5_000.0 : base;
    }

    @Override
    public String getDepartmentCapabilities() {
        StringBuilder sb = new StringBuilder("Finance Capabilities: ");
        if (canApproveExpenses(1))    sb.append("Approve Expenses (limit: ₱")
                                        .append(approvalLimit).append("), ");
        if (canAuditAccounts())       sb.append("Audit Accounts, ");
        if (canProcessPayments())     sb.append("Process Payments, ");
        if (isCPA)                    sb.append("[CPA Certified]");
        return sb.toString();
    }

    /**
     * Overloads canApproveExpenses from RankAndFile to check against this
     * employee's personal approval limit instead of a flat rule.
     * Demonstrates method overriding with a more specific implementation.
     */
    @Override
    public boolean canApproveExpenses(double amount) {
        return amount <= approvalLimit;
    }

    @Override
    public String toString() {
        return "FinanceEmployee{" + getFullName() + ", level=" + getRole() +
               ", approvalLimit=" + approvalLimit + ", CPA=" + isCPA + "}";
    }

    public double  getApprovalLimit() { return approvalLimit; }
    public boolean isCPA()            { return isCPA; }

    public void setApprovalLimit(double limit) {
        if (limit < 0) throw new IllegalArgumentException("Approval limit cannot be negative");
        this.approvalLimit = limit;
    }

    public boolean canAuditAccounts()   { return getRole().isSeniorLevel() || isCPA; }
    public boolean canProcessPayments() { return getRole().isSeniorLevel(); }
    public boolean canSignCheques()     { return isCPA && getRole().isManagementRole(); }
}
