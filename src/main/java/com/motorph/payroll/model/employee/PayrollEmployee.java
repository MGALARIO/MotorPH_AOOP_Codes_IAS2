package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * Payroll Department employee - extends RankAndFile with Payroll-specific behavior.
 *
 * OOP concepts demonstrated:
 *  - Inheritance: extends RankAndFile, which extends Employee (3-level chain)
 *  - Overriding: overrides getEmployeeType(), calculateBonus(),
 *                getDepartmentCapabilities(), toString()
 *  - Encapsulation: Payroll-specific fields (employeesHandled, canRunFinalPay) are private
 *  - Overloading: two constructors (minimal and full)
 *  - Polymorphism: can be stored as Employee, RankAndFile, or PayrollEmployee reference
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public class PayrollEmployee extends RankAndFile {

    private int     employeesHandled; // number of employees this person processes payroll for
    private boolean canRunFinalPay;   // whether they can process final pay / separation

    /** Minimal constructor; defaults derived from level. */
    public PayrollEmployee(String employeeId, String firstName, String lastName,
                           String position, EmployeeLevel role,
                           LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position,
              Department.PAYROLL, role, hireDate, baseSalary);
        this.employeesHandled = role.isSeniorLevel() ? 100 : 50;
        this.canRunFinalPay   = role.isSeniorLevel();
    }

    /**
     * Full constructor overload with caseload and final-pay rights.
     * Demonstrates constructor overloading.
     */
    public PayrollEmployee(String employeeId, String firstName, String lastName,
                           String position, EmployeeLevel role,
                           LocalDate hireDate, double baseSalary,
                           int employeesHandled, boolean canRunFinalPay) {
        super(employeeId, firstName, lastName, position,
              Department.PAYROLL, role, hireDate, baseSalary);
        setEmployeesHandled(employeesHandled);
        this.canRunFinalPay = canRunFinalPay;
    }

    @Override
    public String getEmployeeType() {
        return "Payroll Employee";
    }

    /**
     * Payroll bonus includes a per-head processing incentive.
     * Overrides the role-based bonus from RankAndFile.
     */
    @Override
    public double calculateBonus() {
        double base = super.calculateBonus();
        return base + (employeesHandled * 10.0); // ₱10 per employee handled
    }

    @Override
    public String getDepartmentCapabilities() {
        StringBuilder sb = new StringBuilder("Payroll Capabilities: ");
        if (canProcessPayroll())  sb.append("Process Payroll, ");
        if (canGenerateReports()) sb.append("Generate Reports, ");
        if (canRunFinalPay)       sb.append("Run Final Pay, ");
        sb.append("[Handles: ").append(employeesHandled).append(" employees]");
        return sb.toString();
    }

    @Override
    public String toString() {
        return "PayrollEmployee{" + getFullName() + ", level=" + getRole() +
               ", handles=" + employeesHandled + ", finalPay=" + canRunFinalPay + "}";
    }

    public int     getEmployeesHandled() { return employeesHandled; }
    public boolean canRunFinalPay()      { return canRunFinalPay; }

    public void setEmployeesHandled(int count) {
        if (count < 0)   throw new IllegalArgumentException("Employee count cannot be negative");
        if (count > 500) throw new IllegalArgumentException("Cannot handle more than 500 employees");
        this.employeesHandled = count;
    }

    public boolean canProcessCorrections() { return getRole().isSeniorLevel(); }
    public boolean canViewAllSalaries()    { return getRole().isSeniorLevel(); }
}
