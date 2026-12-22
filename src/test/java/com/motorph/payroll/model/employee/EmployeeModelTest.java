package com.motorph.payroll.model.employee;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Employee model hierarchy (Employee, RankAndFile)
 * and the Department / EmployeeLevel enums.
 * Covers constructor validation, name formatting, capability rules,
 * overtime math, and enum behavior. No database required.
 */
public class EmployeeModelTest {

    private static final LocalDate HIRE_DATE = LocalDate.now().minusYears(3);

    private static RankAndFile emp(Department dept, EmployeeLevel level) {
        return new RankAndFile("E001", "Juan", "Dela Cruz", "Staff",
                dept, level, HIRE_DATE, 30000.0);
    }

    // Employee construction and getters

    @Test
    public void testConstructor_ValidData_SetsFields() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        assertEquals("E001", e.getEmployeeId());
        assertEquals("Juan", e.getFirstName());
        assertEquals("Dela Cruz", e.getLastName());
        assertEquals("Staff", e.getPosition());
        assertEquals(30000.0, e.getBaseSalary(), 0.001);
        assertEquals("Active", e.getStatus());
        assertTrue(e.isActive());
    }

    @Test
    public void testConstructor_NullEmployeeId_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile(null, "Juan", "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, 30000.0));
    }

    @Test
    public void testConstructor_EmptyEmployeeId_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("  ", "Juan", "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, 30000.0));
    }

    @Test
    public void testConstructor_TooLongEmployeeId_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("X".repeat(21), "Juan", "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, 30000.0));
    }

    @Test
    public void testConstructor_NullFirstName_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("E001", null, "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, 30000.0));
    }

    @Test
    public void testConstructor_NegativeSalary_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("E001", "Juan", "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, -1));
    }

    @Test
    public void testConstructor_SalaryOverCap_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("E001", "Juan", "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, 1000001));
    }

    @Test
    public void testConstructor_FutureHireDate_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("E001", "Juan", "Cruz", "Staff",
                        Department.HR, EmployeeLevel.REGULAR,
                        LocalDate.now().plusDays(1), 30000.0));
    }

    @Test
    public void testConstructor_NullDepartment_Throws() {
        // department.name() is dereferenced in the super-call before setDepartment's IAE check
        assertThrows(NullPointerException.class, () ->
                new RankAndFile("E001", "Juan", "Cruz", "Staff",
                        null, EmployeeLevel.REGULAR, HIRE_DATE, 30000.0));
    }

    @Test
    public void testConstructor_NullRole_Throws() {
        assertThrows(IllegalArgumentException.class, () ->
                new RankAndFile("E001", "Juan", "Cruz", "Staff",
                        Department.HR, null, HIRE_DATE, 30000.0));
    }

    // Full-name overloads

    @Test
    public void testGetFullName_Default_ReturnsFirstLast() {
        assertEquals("Juan Dela Cruz", emp(Department.HR, EmployeeLevel.REGULAR).getFullName());
    }

    @Test
    public void testGetFullName_LastNameFirst_ReturnsLastCommaFirst() {
        assertEquals("Dela Cruz, Juan",
                emp(Department.HR, EmployeeLevel.REGULAR).getFullName(true));
    }

    @Test
    public void testGetFullName_False_ReturnsFirstLast() {
        assertEquals("Juan Dela Cruz",
                emp(Department.HR, EmployeeLevel.REGULAR).getFullName(false));
    }

    @Test
    public void testGetFullName_CustomSeparator_UsesSeparator() {
        assertEquals("Juan-Dela Cruz",
                emp(Department.HR, EmployeeLevel.REGULAR).getFullName("-"));
    }

    // Derived fields

    @Test
    public void testGetYearsOfService_HiredThreeYearsAgo_ReturnsAtLeastTwo() {
        int years = emp(Department.HR, EmployeeLevel.REGULAR).getYearsOfService();
        assertTrue(years >= 2 && years <= 4);
    }

    @Test
    public void testIsActive_InactiveStatus_ReturnsFalse() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        e.updateStatus("Inactive");
        assertFalse(e.isActive());
    }

    @Test
    public void testUpdateStatus_InvalidValue_Throws() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        assertThrows(IllegalArgumentException.class, () -> e.updateStatus("Suspended"));
    }

    @Test
    public void testUpdateOptionalFields_BlankBecomesNull() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        e.updatePhoneNumber("  ");
        assertNull(e.getPhoneNumber());
        e.updatePhoneNumber("09171234567");
        assertEquals("09171234567", e.getPhoneNumber());
    }

    @Test
    public void testToString_ContainsTypeNameAndId() {
        String s = emp(Department.HR, EmployeeLevel.REGULAR).toString();
        assertTrue(s.contains("RankAndFile"));
        assertTrue(s.contains("Juan Dela Cruz"));
    }

    @Test
    public void testEquals_SameEmployeeId_Equal() {
        RankAndFile a = emp(Department.HR, EmployeeLevel.REGULAR);
        RankAndFile b = emp(Department.IT, EmployeeLevel.SENIOR);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void testEquals_DifferentEmployeeId_NotEqual() {
        RankAndFile a = emp(Department.HR, EmployeeLevel.REGULAR);
        RankAndFile c = new RankAndFile("E002", "Ana", "Santos", "Staff",
                Department.HR, EmployeeLevel.REGULAR, HIRE_DATE, 30000.0);
        assertNotEquals(a, c);
    }

    // RankAndFile polymorphic behavior

    @Test
    public void testCalculateBonus_UsesRoleMultiplier() {
        assertEquals(30000.0 * 0.10,
                emp(Department.HR, EmployeeLevel.REGULAR).calculateBonus(), 0.001);
        assertEquals(30000.0 * 0.15,
                emp(Department.HR, EmployeeLevel.SENIOR).calculateBonus(), 0.001);
    }

    @Test
    public void testGetEmployeeType_ReturnsRankAndFile() {
        assertEquals("Rank and File",
                emp(Department.HR, EmployeeLevel.REGULAR).getEmployeeType());
    }

    @Test
    public void testGetMaxLeaveDays_DelegatesToRole() {
        assertEquals(EmployeeLevel.REGULAR.getMaxLeaveDays(),
                (int) emp(Department.HR, EmployeeLevel.REGULAR).getMaxLeaveDays());
    }

    // Capability matrix

    @Test
    public void testCanApproveLeave_HrSenior_ReturnsTrue() {
        assertTrue(emp(Department.HR, EmployeeLevel.SENIOR).canApproveLeave());
        assertFalse(emp(Department.HR, EmployeeLevel.JUNIOR).canApproveLeave());
        assertFalse(emp(Department.IT, EmployeeLevel.SENIOR).canApproveLeave());
    }

    @Test
    public void testCanConductInterviews_HrEntry_ReturnsTrue() {
        assertTrue(emp(Department.HR, EmployeeLevel.JUNIOR).canConductInterviews());
        assertFalse(emp(Department.HR, EmployeeLevel.SENIOR).canConductInterviews());
    }

    @Test
    public void testHasAdminAccess_ItSenior_ReturnsTrue() {
        assertTrue(emp(Department.IT, EmployeeLevel.SENIOR).hasAdminAccess());
        assertFalse(emp(Department.IT, EmployeeLevel.JUNIOR).hasAdminAccess());
        assertFalse(emp(Department.HR, EmployeeLevel.SENIOR).hasAdminAccess());
    }

    @Test
    public void testCanApproveExpenses_FinanceSeniorUnderLimit_ReturnsTrue() {
        assertTrue(emp(Department.FINANCE, EmployeeLevel.SENIOR).canApproveExpenses(10000));
        assertFalse(emp(Department.FINANCE, EmployeeLevel.SENIOR).canApproveExpenses(10001));
        assertFalse(emp(Department.FINANCE, EmployeeLevel.JUNIOR).canApproveExpenses(100));
        assertFalse(emp(Department.HR, EmployeeLevel.SENIOR).canApproveExpenses(100));
    }

    @Test
    public void testCanProcessPayroll_PayrollSenior_ReturnsTrue() {
        assertTrue(emp(Department.PAYROLL, EmployeeLevel.SENIOR).canProcessPayroll());
        assertTrue(emp(Department.PAYROLL, EmployeeLevel.SENIOR).canGenerateReports());
        assertFalse(emp(Department.PAYROLL, EmployeeLevel.JUNIOR).canProcessPayroll());
        assertFalse(emp(Department.HR, EmployeeLevel.SENIOR).canProcessPayroll());
    }

    @Test
    public void testGetDepartmentCapabilities_ContainsDepartmentName() {
        String caps = emp(Department.HR, EmployeeLevel.SENIOR).getDepartmentCapabilities();
        assertTrue(caps.contains("Human Resources"));
        assertTrue(caps.contains("Can approve leave requests"));
    }

    @Test
    public void testGetDepartmentCapabilities_Operations_ShowsOperations() {
        String caps = emp(Department.OPERATIONS, EmployeeLevel.REGULAR).getDepartmentCapabilities();
        assertTrue(caps.contains("manage operations"));
    }

    // Employment type and skill level

    @Test
    public void testSetEmploymentType_Invalid_Throws() {
        RankAndFile e = new RankAndFile("E001", "Juan", "Cruz", "Staff",
                Department.HR, EmployeeLevel.REGULAR, "Full-time", "Mid-level",
                HIRE_DATE, 30000.0);
        assertThrows(IllegalArgumentException.class, () -> e.setEmploymentType("Seasonal"));
        assertThrows(IllegalArgumentException.class, () -> e.setSkillLevel("Novice"));
    }

    // Overtime

    @Test
    public void testOvertimeRate_Default_IsOnePointFive() {
        assertEquals(1.5, emp(Department.HR, EmployeeLevel.REGULAR).getOvertimeRate(), 0.001);
    }

    @Test
    public void testSetOvertimeRate_OutOfRange_Throws() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        assertThrows(IllegalArgumentException.class, () -> e.setOvertimeRate(0.5));
        assertThrows(IllegalArgumentException.class, () -> e.setOvertimeRate(3.1));
    }

    @Test
    public void testCalculateOvertimePay_TenHours_ComputesHourlyTimesRate() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        double expected = (30000.0 / 160) * 10 * 1.5;
        assertEquals(expected, e.calculateOvertimePay(10), 0.001);
    }

    @Test
    public void testCalculateOvertimePay_InvalidHours_Throws() {
        RankAndFile e = emp(Department.HR, EmployeeLevel.REGULAR);
        assertThrows(IllegalArgumentException.class, () -> e.calculateOvertimePay(-1));
        assertThrows(IllegalArgumentException.class, () -> e.calculateOvertimePay(101));
    }

    // Enums

    @Test
    public void testEmployeeLevel_SeniorAndAbove_IsSeniorLevel() {
        assertTrue(EmployeeLevel.SENIOR.isSeniorLevel());
        assertTrue(EmployeeLevel.MANAGER.isSeniorLevel());
        assertTrue(EmployeeLevel.EXECUTIVE.isSeniorLevel());
        assertFalse(EmployeeLevel.JUNIOR.isSeniorLevel());
        assertFalse(EmployeeLevel.INTERN.isSeniorLevel());
    }

    @Test
    public void testEmployeeLevel_EntryLevels_IsEntryLevel() {
        assertTrue(EmployeeLevel.INTERN.isEntryLevel());
        assertTrue(EmployeeLevel.JUNIOR.isEntryLevel());
        assertFalse(EmployeeLevel.REGULAR.isEntryLevel());
    }

    @Test
    public void testEmployeeLevel_Management_IsManagementRole() {
        assertTrue(EmployeeLevel.MANAGER.isManagementRole());
        assertTrue(EmployeeLevel.EXECUTIVE.isManagementRole());
        assertFalse(EmployeeLevel.SENIOR.isManagementRole());
    }

    @Test
    public void testEmployeeLevel_MaxLeaveDays_RegularIsPositive() {
        assertTrue(EmployeeLevel.REGULAR.getMaxLeaveDays() > 0);
        assertTrue(EmployeeLevel.EXECUTIVE.getMaxLeaveDays() >= EmployeeLevel.INTERN.getMaxLeaveDays());
    }

    @Test
    public void testDepartment_DisplayNames() {
        assertEquals("Human Resources", Department.HR.getDisplayName());
        assertEquals("Payroll", Department.PAYROLL.getDisplayName());
        assertEquals("Information Technology", Department.IT.getDisplayName());
    }
}
