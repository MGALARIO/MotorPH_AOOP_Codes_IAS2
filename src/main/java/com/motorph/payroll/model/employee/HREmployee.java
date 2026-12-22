package com.motorph.payroll.model.employee;

import java.time.LocalDate;

/**
 * HR Department employee - extends RankAndFile with HR-specific behavior.
 *
 * OOP concepts demonstrated:
 *  - Inheritance: extends RankAndFile (which extends Employee), 3-level chain
 *  - Overriding: overrides getEmployeeType(), calculateBonus(), getMaxLeaveDays(),
 *                getDepartmentCapabilities(), toString()
 *  - Encapsulation: HR-specific fields (certificationLevel, canRecruit) are private
 *  - Overloading: two constructors (minimal and full)
 *  - Polymorphism: can be stored as Employee, RankAndFile, or HREmployee reference
 */
public class HREmployee extends RankAndFile {

    private boolean canRecruit;
    private String  certificationLevel; // "Basic" | "Intermediate" | "Advanced"

    /** Minimal constructor; recruitment rights default to false. */
    public HREmployee(String employeeId, String firstName, String lastName,
                      String position, EmployeeLevel role,
                      LocalDate hireDate, double baseSalary) {
        super(employeeId, firstName, lastName, position,
              Department.HR, role, hireDate, baseSalary);
        this.canRecruit = role.isSeniorLevel();
        this.certificationLevel = "Basic";
    }

    /**
     * Full constructor overload with certification level.
     * Demonstrates constructor overloading.
     */
    public HREmployee(String employeeId, String firstName, String lastName,
                      String position, EmployeeLevel role,
                      LocalDate hireDate, double baseSalary,
                      boolean canRecruit, String certificationLevel) {
        super(employeeId, firstName, lastName, position,
              Department.HR, role, hireDate, baseSalary);
        this.canRecruit       = canRecruit;
        this.certificationLevel = certificationLevel;
    }

    @Override
    public String getEmployeeType() {
        return "HR Employee";
    }

    /**
     * HR bonus includes a recruitment incentive for those who can hire.
     * Overrides the role-based bonus from RankAndFile.
     */
    @Override
    public double calculateBonus() {
        double base = super.calculateBonus();
        return canRecruit ? base + 2_000.0 : base;
    }

    /** HR staff get 1 extra leave day for employee-welfare responsibilities. */
    @Override
    public double getMaxLeaveDays() {
        return super.getMaxLeaveDays() + 1;
    }

    @Override
    public String getDepartmentCapabilities() {
        StringBuilder sb = new StringBuilder("HR Capabilities: ");
        if (canApproveLeave())        sb.append("Approve Leave, ");
        if (canConductInterviews())   sb.append("Conduct Interviews, ");
        if (canRecruit)               sb.append("Recruit Employees, ");
        sb.append("[Cert: ").append(certificationLevel).append("]");
        return sb.toString();
    }

    @Override
    public String toString() {
        return "HREmployee{" + getFullName() + ", level=" + getRole() +
               ", canRecruit=" + canRecruit + ", cert=" + certificationLevel + "}";
    }

    public boolean canRecruit()             { return canRecruit; }
    public String  getCertificationLevel()  { return certificationLevel; }

    public void setCertificationLevel(String level) {
        String[] valid = {"Basic", "Intermediate", "Advanced"};
        for (String v : valid) {
            if (v.equalsIgnoreCase(level)) { this.certificationLevel = v; return; }
        }
        throw new IllegalArgumentException("Certification must be Basic, Intermediate, or Advanced");
    }

    public boolean canOnboardEmployee()     { return getRole().isSeniorLevel(); }
    public boolean canConductExitInterview(){ return certificationLevel != null &&
                                                    !certificationLevel.equals("Basic"); }
}
