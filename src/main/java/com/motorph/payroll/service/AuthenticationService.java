package com.motorph.payroll.service;

import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.model.auth.Role;

/**
 * Interface for user authentication and credential validation.
 */
public interface AuthenticationService {

    User authenticate(String username, String password);

    boolean userExists(String username);

    User getUserByUsername(String username);

    boolean isValidPassword(String password);

    boolean isValidUsername(String username);

    boolean isValidRole(Role role);
}
