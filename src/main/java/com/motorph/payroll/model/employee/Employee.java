package com.motorph.payroll.model.employee;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Employee class - Abstract base for all employees
 * More intuitive name than BaseEmployee
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "CT_CONSTRUCTOR_THROW",
    justification = "Constructor validation is intentional; finalizer-attack scenario does not apply.")
public abstract class Employee {
    private String employeeId;
    private String firstName;
    private String lastName;
    private String position;
    private String department;
    private LocalDate hireDate;
    private double baseSalary;
    private String status;

    // Additional employee fields
    private String    gender;           // "Male" | "Female"
    private String    civilStatus;      // "Single" | "Married" | "Widowed" | "Separated"
    private LocalDate birthday;         // addEmployee_birthday (DatePicker)
    private String    phoneNumber;
    private String    taxStatus;        // "S" | "S1"-"S4" | "ME" | "ME1"-"ME4"
    // Government IDs (stored in government_id table)
    private String    sssNumber;        // addEmployee_sss
    private String    philhealthNumber; // addEmployee_philhealth
    private String    pagibigNumber;    // addEmployee_pagibig
    private String    tinNumber;        // addEmployee_tin
    
    // Create new employee with validation
    public Employee(String employeeId, String firstName, String lastName, 
                   String position, String department, LocalDate hireDate, double baseSalary) {
        setEmployeeId(employeeId);
        setFirstName(firstName);
        setLastName(lastName);
        setPosition(position);
        setDepartment(department);
        setHireDate(hireDate);
        setBaseSalary(baseSalary);
        setStatus("Active");
    }
    
    /**
     * Returns "FirstName LastName".
     * Base overload, used throughout the UI.
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    /**
     * Overload: controls name order.
     * {@code getFullName(true)} returns "LastName, FirstName" (formal / report style)
     * {@code getFullName(false)} returns "FirstName LastName" (same as base overload)
     * Demonstrates method overloading with a different parameter list.
     */
    public String getFullName(boolean lastNameFirst) {
        return lastNameFirst ? lastName + ", " + firstName : getFullName();
    }

    /**
     * Overload: returns a formatted name with a custom separator.
     * e.g. getFullName(" ") returns "FirstName LastName",
     *      getFullName(", ") returns "FirstName, LastName"
     * Demonstrates overloading with a different parameter type.
     */
    public String getFullName(String separator) {
        return firstName + separator + lastName;
    }
    
    public int getYearsOfService() {
        return LocalDate.now().getYear() - hireDate.getYear();
    }
    
    public boolean isActive() {
        return "Active".equalsIgnoreCase(status);
    }
    
    public abstract double calculateBonus();
    public abstract String getEmployeeType();
    public abstract double getMaxLeaveDays();
    
    protected double getBaseSalaryValue() { return baseSalary; }
    protected String getStatusValue() { return status; }
    
    public String getEmployeeId() { return employeeId; }
    protected void setEmployeeId(String employeeId) { 
        if (employeeId == null || employeeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Employee ID cannot be null or empty");
        }
        if (employeeId.length() > 20) {
            throw new IllegalArgumentException("Employee ID cannot exceed 20 characters");
        }
        this.employeeId = employeeId.trim();
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateEmployeeId(String employeeId) {
        setEmployeeId(employeeId);
    }
    
    public String getFirstName() { return firstName; }
    protected void setFirstName(String firstName) { 
        if (firstName == null || firstName.trim().isEmpty()) {
            throw new IllegalArgumentException("First name cannot be null or empty");
        }
        if (firstName.length() > 50) {
            throw new IllegalArgumentException("First name cannot exceed 50 characters");
        }
        this.firstName = firstName.trim();
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateFirstName(String firstName) {
        setFirstName(firstName);
    }
    
    public String getLastName() { return lastName; }
    protected void setLastName(String lastName) { 
        if (lastName == null || lastName.trim().isEmpty()) {
            throw new IllegalArgumentException("Last name cannot be null or empty");
        }
        if (lastName.length() > 50) {
            throw new IllegalArgumentException("Last name cannot exceed 50 characters");
        }
        this.lastName = lastName.trim();
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateLastName(String lastName) {
        setLastName(lastName);
    }
    
    public String getPosition() { return position; }
    protected void setPosition(String position) { 
        if (position == null || position.trim().isEmpty()) {
            throw new IllegalArgumentException("Position cannot be null or empty");
        }
        this.position = position.trim();
    }
    
    // Public setter for external classes (DAO, UI)
    public void updatePosition(String position) {
        setPosition(position);
    }
    
    public String getDepartment() { return department; }
    protected void setDepartment(String department) { 
        if (department == null || department.trim().isEmpty()) {
            throw new IllegalArgumentException("Department cannot be null or empty");
        }
        this.department = department.trim();
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateDepartment(String department) {
        setDepartment(department);
    }
    
    public LocalDate getHireDate() { return hireDate; }
    protected void setHireDate(LocalDate hireDate) { 
        if (hireDate == null) {
            throw new IllegalArgumentException("Hire date cannot be null");
        }
        if (hireDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Hire date cannot be in the future");
        }
        this.hireDate = hireDate;
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateHireDate(LocalDate hireDate) {
        setHireDate(hireDate);
    }
    
    public double getBaseSalary() { return baseSalary; }
    protected void setBaseSalary(double baseSalary) { 
        if (baseSalary < 0) {
            throw new IllegalArgumentException("Base salary cannot be negative");
        }
        if (baseSalary > 1000000) {
            throw new IllegalArgumentException("Base salary cannot exceed 1,000,000");
        }
        this.baseSalary = baseSalary;
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateBaseSalary(double baseSalary) {
        setBaseSalary(baseSalary);
    }
    
    public String getStatus() { return status; }
    protected void setStatus(String status) { 
        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException("Status cannot be null or empty");
        }
        String[] validStatuses = {"Active", "Inactive", "Terminated", "On Leave"};
        boolean isValid = false;
        for (String validStatus : validStatuses) {
            if (validStatus.equalsIgnoreCase(status.trim())) {
                isValid = true;
                break;
            }
        }
        if (!isValid) {
            throw new IllegalArgumentException("Invalid status. Must be: Active, Inactive, Terminated, or On Leave");
        }
        this.status = status.trim();
    }
    
    // Public setter for external classes (DAO, UI)
    public void updateStatus(String status) {
        setStatus(status);
    }
    
    public String getGender()      { return gender; }
    public void   updateGender(String gender) {
        this.gender = (gender == null || gender.trim().isEmpty()) ? null : gender.trim();
    }

    public String getCivilStatus() { return civilStatus; }
    public void   updateCivilStatus(String civilStatus) {
        this.civilStatus = (civilStatus == null || civilStatus.trim().isEmpty()) ? null : civilStatus.trim();
    }

    public LocalDate getBirthday() { return birthday; }
    public void      updateBirthday(LocalDate birthday) { this.birthday = birthday; }

    public String getPhoneNumber() { return phoneNumber; }
    public void   updatePhoneNumber(String phoneNumber) {
        this.phoneNumber = (phoneNumber == null || phoneNumber.trim().isEmpty()) ? null : phoneNumber.trim();
    }

    public String getTaxStatus()   { return taxStatus; }
    public void   updateTaxStatus(String taxStatus) {
        this.taxStatus = (taxStatus == null || taxStatus.trim().isEmpty()) ? null : taxStatus.trim();
    }

    public String getSssNumber()        { return sssNumber; }
    public void   updateSssNumber(String v) {
        this.sssNumber = (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    public String getPhilhealthNumber() { return philhealthNumber; }
    public void   updatePhilhealthNumber(String v) {
        this.philhealthNumber = (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    public String getPagibigNumber()    { return pagibigNumber; }
    public void   updatePagibigNumber(String v) {
        this.pagibigNumber = (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    public String getTinNumber()        { return tinNumber; }
    public void   updateTinNumber(String v) {
        this.tinNumber = (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    @Override
    public String toString() {
        return getEmployeeType() + ": " + getFullName() + " (" + employeeId + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Employee employee = (Employee) o;
        return Objects.equals(employeeId, employee.employeeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId);
    }
}
