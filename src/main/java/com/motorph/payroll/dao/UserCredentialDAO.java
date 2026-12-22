package com.motorph.payroll.dao;

import java.util.Map;

/**
 * Data access interface for login credentials and the minimal employee
 * data needed during authentication.
 *
 * <p>Introduced so that {@code AuthenticationServiceImpl} no longer runs
 * raw JDBC directly against {@code IDatabaseConnection} for credential
 * lookups, password updates, and the employee/position/department lookup
 * used to determine a user's role at login. Role- and supervisor-mapping
 * logic (turning a position title into a {@code Role}) remains business
 * logic in the service layer; this DAO only returns the raw stored data.
 */
public interface UserCredentialDAO {

    /**
     * Returns the stored credential row for an employee ("password" and
     * "status" keys), or {@code null} if no credential row exists yet.
     */
    Map<String, String> findCredentials(String employeeId) throws Exception;

    /** Overwrites the stored password hash for an employee. */
    boolean updatePassword(String employeeId, String hashedPassword) throws Exception;

    /**
     * Returns minimal employee/position/department data needed to
     * authenticate and assign a role, with a {@code "found"} boolean key
     * indicating whether the employee ID exists.
     */
    Map<String, Object> findEmployeeLoginData(String employeeId) throws Exception;
}
