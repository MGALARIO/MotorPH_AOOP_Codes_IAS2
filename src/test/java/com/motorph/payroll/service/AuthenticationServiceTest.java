package com.motorph.payroll.service;

import com.motorph.payroll.model.auth.Role;
import com.motorph.payroll.service.impl.AuthenticationServiceImpl;
import com.motorph.payroll.testutil.RequiresDatabase;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;

public class AuthenticationServiceTest {

    // Password complexity

    @Test
    public void testMeetsComplexity_ValidPassword_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.meetsComplexity("Password123!"));
    }

    @Test
    public void testMeetsComplexity_AnotherValidPassword_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.meetsComplexity("AnotherValid2025@"));
    }

    @Test
    public void testMeetsComplexity_NoUppercase_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.meetsComplexity("password123!"));
    }

    @Test
    public void testMeetsComplexity_NoLowercase_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.meetsComplexity("PASSWORD123!"));
    }

    @Test
    public void testMeetsComplexity_NoDigit_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.meetsComplexity("Password!"));
    }

    @Test
    public void testMeetsComplexity_NoSpecialChar_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.meetsComplexity("Password123"));
    }

    @Test
    public void testMeetsComplexity_TooShort_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.meetsComplexity("Pwd1!"));
    }

    @Test
    public void testMeetsComplexity_Null_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.meetsComplexity(null));
    }

    // Username validation

    @Test
    public void testIsValidUsername_Standard_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidUsername("john"));
    }

    @Test
    public void testIsValidUsername_WithDot_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidUsername("john.doe"));
    }

    @Test
    public void testIsValidUsername_Alphanumeric_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidUsername("admin123"));
    }

    @Test
    public void testIsValidUsername_TooShort_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.getInstance().isValidUsername("j"));
    }

    @Test
    public void testIsValidUsername_Null_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.getInstance().isValidUsername(null));
    }

    // Role validation

    @Test
    public void testIsValidRole_Admin_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidRole(Role.ADMIN));
    }

    @Test
    public void testIsValidRole_HR_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidRole(Role.HR));
    }

    @Test
    public void testIsValidRole_Payroll_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidRole(Role.PAYROLL));
    }

    @Test
    public void testIsValidRole_IT_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidRole(Role.IT));
    }

    @Test
    public void testIsValidRole_Finance_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidRole(Role.FINANCE));
    }

    @Test
    public void testIsValidRole_Employee_ReturnsTrue() {
        assertTrue(AuthenticationServiceImpl.getInstance().isValidRole(Role.EMPLOYEE));
    }

    @Test
    public void testIsValidRole_Null_ReturnsFalse() {
        assertFalse(AuthenticationServiceImpl.getInstance().isValidRole(null));
    }

    // Authentication

    @Test
    @RequiresDatabase
    public void testAuthenticate_ValidCredentials_ReturnsUser() {
        var user = AuthenticationServiceImpl.getInstance().authenticate("10001", "password123");
        assertNotNull(user);
        assertEquals("10001", user.getUsername());
    }

    @Test
    @RequiresDatabase
    public void testAuthenticate_InvalidPassword_ReturnsNull() {
        var user = AuthenticationServiceImpl.getInstance().authenticate("10001", "wrongpassword");
        assertNull(user);
    }

    @Test
    @RequiresDatabase
    public void testAuthenticate_NonexistentUser_ReturnsNull() {
        var user = AuthenticationServiceImpl.getInstance().authenticate("99999", "password123");
        assertNull(user);
    }

    // Role assigned on login (requires database)

    @Test
    @RequiresDatabase
    public void testRoleAssignmentOnLogin_CEO_ReturnsAdminRole() {
        var user = AuthenticationServiceImpl.getInstance().authenticate("10001", "password123");
        assertNotNull(user);
        assertEquals(Role.ADMIN, user.getRole());
    }

    // Role mapping - tests mapPositionToRole (private) via reflection.
    // mapPositionToRole is pure logic with no database dependency, so it can
    // be tested directly for every role without needing real user credentials.

    private Role callMapPositionToRole(String position) throws Exception {
        Method method = AuthenticationServiceImpl.class
                .getDeclaredMethod("mapPositionToRole", String.class);
        method.setAccessible(true);
        return (Role) method.invoke(AuthenticationServiceImpl.getInstance(), new Object[]{position});
    }

    @Test
    public void testMapPositionToRole_ChiefExecutiveOfficer_ReturnsAdmin() throws Exception {
        assertEquals(Role.ADMIN, callMapPositionToRole("Chief Executive Officer"));
    }

    @Test
    public void testMapPositionToRole_PayrollManager_ReturnsPayroll() throws Exception {
        assertEquals(Role.PAYROLL, callMapPositionToRole("Payroll Manager"));
    }

    @Test
    public void testMapPositionToRole_PayrollSpecialist_ReturnsPayroll() throws Exception {
        assertEquals(Role.PAYROLL, callMapPositionToRole("Payroll Specialist"));
    }

    @Test
    public void testMapPositionToRole_HumanResourcesManager_ReturnsHR() throws Exception {
        assertEquals(Role.HR, callMapPositionToRole("Human Resources Manager"));
    }

    @Test
    public void testMapPositionToRole_HRSpecialist_ReturnsHR() throws Exception {
        assertEquals(Role.HR, callMapPositionToRole("HR Specialist"));
    }

    @Test
    public void testMapPositionToRole_Accountant_ReturnsFinance() throws Exception {
        assertEquals(Role.FINANCE, callMapPositionToRole("Accountant"));
    }

    @Test
    public void testMapPositionToRole_FinanceManager_ReturnsFinance() throws Exception {
        assertEquals(Role.FINANCE, callMapPositionToRole("Finance Manager"));
    }

    @Test
    public void testMapPositionToRole_ITManager_ReturnsIT() throws Exception {
        assertEquals(Role.IT, callMapPositionToRole("IT Manager"));
    }

    @Test
    public void testMapPositionToRole_SoftwareDeveloper_ReturnsIT() throws Exception {
        assertEquals(Role.IT, callMapPositionToRole("Software Developer"));
    }

    @Test
    public void testMapPositionToRole_OperationsManager_ReturnsManagement() throws Exception {
        assertEquals(Role.MANAGEMENT, callMapPositionToRole("Operations Manager"));
    }

    @Test
    public void testMapPositionToRole_SalesAssociate_ReturnsEmployee() throws Exception {
        assertEquals(Role.EMPLOYEE, callMapPositionToRole("Sales Associate"));
    }

    @Test
    public void testMapPositionToRole_NullPosition_ReturnsEmployee() throws Exception {
        assertEquals(Role.EMPLOYEE, callMapPositionToRole(null));
    }

    @Test
    public void testMapPositionToRole_EmptyPosition_ReturnsEmployee() throws Exception {
        assertEquals(Role.EMPLOYEE, callMapPositionToRole(""));
    }

    // Supervisor flag - tests isSupervisorPosition (private) via reflection.
    // Pure logic, no database dependency.

    private boolean callIsSupervisorPosition(String position) throws Exception {
        Method method = AuthenticationServiceImpl.class
                .getDeclaredMethod("isSupervisorPosition", String.class);
        method.setAccessible(true);
        return (boolean) method.invoke(AuthenticationServiceImpl.getInstance(), new Object[]{position});
    }

    @Test
    public void testIsSupervisorPosition_Manager_ReturnsTrue() throws Exception {
        assertTrue(callIsSupervisorPosition("HR Manager"));
    }

    @Test
    public void testIsSupervisorPosition_TeamLeader_ReturnsTrue() throws Exception {
        assertTrue(callIsSupervisorPosition("Team Leader"));
    }

    @Test
    public void testIsSupervisorPosition_Director_ReturnsTrue() throws Exception {
        assertTrue(callIsSupervisorPosition("Director"));
    }

    @Test
    public void testIsSupervisorPosition_ChiefOfficer_ReturnsTrue() throws Exception {
        assertTrue(callIsSupervisorPosition("Chief Executive Officer"));
    }

    @Test
    public void testIsSupervisorPosition_Supervisor_ReturnsTrue() throws Exception {
        assertTrue(callIsSupervisorPosition("Supervisor"));
    }

    @Test
    public void testIsSupervisorPosition_RankAndFileSpecialist_ReturnsFalse() throws Exception {
        assertFalse(callIsSupervisorPosition("Payroll Specialist"));
    }

    @Test
    public void testIsSupervisorPosition_Null_ReturnsFalse() throws Exception {
        assertFalse(callIsSupervisorPosition(null));
    }

    @Test
    public void testIsSupervisorPosition_Empty_ReturnsFalse() throws Exception {
        assertFalse(callIsSupervisorPosition(""));
    }
}
