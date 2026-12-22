package com.motorph.payroll.service.impl;

import com.motorph.payroll.dao.UserCredentialDAO;
import com.motorph.payroll.dao.impl.UserCredentialDAOImpl;
import com.motorph.payroll.database.MySQLDatabaseConnection;
import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.model.auth.Role;
import com.motorph.payroll.service.AuthenticationService;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Implementation of AuthenticationService using MySQL database.
 *
 * <p>Persistence (credential lookups, password updates, and the
 * employee/position/department lookup used at login) is delegated to
 * {@link UserCredentialDAO} rather than running raw JDBC directly against
 * {@code IDatabaseConnection} as this class previously did. Role and
 * supervisor-flag mapping from a position title remain business logic
 * here in the service.
 */
public class AuthenticationServiceImpl implements AuthenticationService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthenticationServiceImpl.class);


    private static volatile AuthenticationServiceImpl instance;
    private final UserCredentialDAO userCredentialDAO = new UserCredentialDAOImpl(MySQLDatabaseConnection.getInstance());

    public static AuthenticationServiceImpl getInstance() {
        if (instance == null) {
            synchronized (AuthenticationServiceImpl.class) {
                if (instance == null) {
                    instance = new AuthenticationServiceImpl();
                }
            }
        }
        return instance;
    }

    private AuthenticationServiceImpl() {}

    @Override
    public User authenticate(String username, String password) {
        try {
            Map<String, Object> employeeData = getEmployeeDataFromDatabase(username);

            if (employeeData != null && (Boolean) employeeData.getOrDefault("found", false)) {
                Map<String, String> stored = getStoredCredentials(username);
                boolean authenticated = false;

                if (stored != null) {
                    if ("Disabled".equalsIgnoreCase(stored.get("status"))) {
                        return null; // Account disabled by IT
                    }
                    String storedPassword = stored.get("password");
                    if (isHashed(storedPassword)) {
                        // BCrypt hash: use checkpw
                        authenticated = BCrypt.checkpw(password, storedPassword);
                    } else {
                        // Legacy plaintext: compare directly, then lazy-upgrade
                        authenticated = password.equals(storedPassword);
                        if (authenticated) {
                            upgradePasswordHash(username, password);
                        }
                    }
                } else {
                    // No credential row exists — deny access until IT provisions the account.
                    authenticated = false;
                }

                if (authenticated) {
                    Role role = (Role) employeeData.get("role");
                    boolean isSupervisor = (Boolean) employeeData.getOrDefault("isSupervisor", false);
                    User user = new User(
                        username,
                        password,
                        role,
                        (String) employeeData.get("employeeName")
                    );
                    user.setEmployeeId(username);
                    user.setSupervisor(isSupervisor);
                    user.setPositionTitle((String) employeeData.get("employeePosition"));
                    return user;
                }
            }
        } catch (Exception e) {
            log.error("Error in authenticate: " + e.getMessage());
        }
        return null;
    }

    /** Returns true if the string looks like a BCrypt hash. */
    private static boolean isHashed(String value) {
        return value != null && (value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$"));
    }

    /** Upgrades a legacy plaintext password row to a BCrypt hash in-place. */
    private void upgradePasswordHash(String empId, String plainPassword) {
        try {
            userCredentialDAO.updatePassword(empId, BCrypt.hashpw(plainPassword, BCrypt.gensalt(12)));
        } catch (Exception e) {
            log.error("Warning: could not upgrade password hash for " + empId + ": " + e.getMessage());
        }
    }

    /**
     * Returns true if the password meets complexity requirements:
     * min 8 chars, at least one uppercase, lowercase, digit, and special character.
     */
    public static boolean meetsComplexity(String password) {
        if (password == null || password.length() < 8) return false;
        boolean upper   = password.chars().anyMatch(Character::isUpperCase);
        boolean lower   = password.chars().anyMatch(Character::isLowerCase);
        boolean digit   = password.chars().anyMatch(Character::isDigit);
        boolean special = password.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
        return upper && lower && digit && special;
    }

    /**
     * Looks up per-user credentials from the user_credentials table.
     * Returns a map with keys "password" and "status", or null if no entry exists.
     */
    private Map<String, String> getStoredCredentials(String empId) {
        try {
            return userCredentialDAO.findCredentials(empId);
        } catch (Exception e) {
            // Table may not exist yet; silently fall back to universal password
        }
        return null;
    }

    private Map<String, Object> getEmployeeDataFromDatabase(String employeeId) {
        try {
            Map<String, Object> employeeData = userCredentialDAO.findEmployeeLoginData(employeeId);

            if (employeeData != null && Boolean.TRUE.equals(employeeData.get("found"))) {
                String position = (String) employeeData.get("employeePosition");
                Role role = mapPositionToRole(position);
                boolean isSupervisor = isSupervisorPosition(position);
                employeeData.put("role", role);
                employeeData.put("isSupervisor", isSupervisor);
            }

            return employeeData;
        } catch (Exception e) {
            log.error("Error in " + getClass().getSimpleName() + ".getEmployeeDataFromDatabase: " + e.getMessage());
        }

        Map<String, Object> notFound = new java.util.HashMap<>();
        notFound.put("found", false);
        return notFound;
    }

    private Role mapPositionToRole(String position) {
        if (position == null || position.trim().isEmpty()) {
            return Role.EMPLOYEE;
        }

        String p = position.toLowerCase().trim();

        // C-suite / executive roles → ADMIN (checked first, highest priority)
        if (p.contains("chief executive") || p.contains("chief operating") ||
            p.contains("chief finance")   || p.contains("chief financial") ||
            p.contains("chief marketing") || p.contains("chief information") ||
            p.contains("chief technology")|| p.contains("chief people") ||
            p.equals("ceo") || p.equals("coo") || p.equals("cfo") ||
            p.equals("cto") || p.equals("cmo") || p.equals("cio") ||
            (p.contains("president") && !p.contains("vice president"))) {
            return Role.ADMIN;
        }

        // Payroll department (manager or rank-and-file) → PAYROLL
        // Philippine standard: Payroll Manager is still a payroll professional,
        // not a generic manager. They retain full payroll system access.
        if (p.contains("payroll")) {
            return Role.PAYROLL;
        }

        // HR department (manager or rank-and-file) → HR
        // Philippine standard: HR Manager retains full HR capabilities
        // (employee management, attendance, leave processing) plus team oversight.
        if (p.contains("human resources") || p.startsWith("hr ") ||
            p.endsWith(" hr") || p.equals("hr") || p.contains(" hr ")) {
            return Role.HR;
        }

        // Finance / Accounting department (manager or rank-and-file) → FINANCE
        // Philippine standard: Accounting Head / Finance Manager retains
        // financial reporting and budget access.
        if (p.contains("finance") || p.contains("accountant") ||
            p.contains("accounting") || p.contains("financial analyst") ||
            p.contains("budget officer")) {
            return Role.FINANCE;
        }

        // IT department (manager or rank-and-file) → IT
        // Use specific terms to avoid false matches (e.g. "audit" also contains "it").
        if (p.contains("information technology") || p.startsWith("it ") ||
            p.equals("it") || p.contains("it operations") || p.contains("it support") ||
            p.contains("it manager") || p.contains("it head") ||
            p.contains("developer") || p.contains("programmer") || p.contains("software")) {
            return Role.IT;
        }

        // Admin / System Administrator roles → ADMIN
        if (p.contains("system administrator") || p.equals("administrator")) {
            return Role.ADMIN;
        }

        // Generic cross-department management (Operations, Sales, Marketing managers
        // and supervisors who do not belong to a specific functional department above)
        if (p.contains("manager") || p.contains("team leader") || p.contains("head") ||
            p.contains("supervisor") || p.contains("director") ||
            p.contains("vice president") || p.contains("vp") ||
            p.contains("team lead") || p.contains("lead")) {
            return Role.MANAGEMENT;
        }

        return Role.EMPLOYEE;
    }

    /**
     * Returns true if the position title indicates a supervisory / managerial level.
     * Used to set the isSupervisor flag on the User regardless of department role.
     * Philippine standard: any manager, head, supervisor, team leader, or director
     * has approval authority over their team's leave, attendance, and performance.
     */
    private boolean isSupervisorPosition(String position) {
        if (position == null || position.trim().isEmpty()) return false;
        String p = position.toLowerCase().trim();
        return p.contains("manager")       || p.contains("team leader") ||
               p.contains("team lead")     || p.contains("supervisor") ||
               p.contains("head")          || p.contains("director") ||
               p.contains("vice president")|| p.contains("vp") ||
               p.contains("lead")          || p.contains("chief");
    }

    @Override
    public boolean isValidUsername(String username) {
        return username != null && username.trim().length() >= 2;
    }

    @Override
    public boolean isValidRole(Role role) {
        return role != null;
    }

    @Override
    public boolean isValidPassword(String password) {
        return meetsComplexity(password);
    }

    @Override
    public boolean userExists(String username) {
        Map<String, Object> employeeData = getEmployeeDataFromDatabase(username);
        return employeeData != null && (Boolean) employeeData.getOrDefault("found", false);
    }

    @Override
    public User getUserByUsername(String username) {
        try {
            Map<String, Object> employeeData = getEmployeeDataFromDatabase(username);

            if (employeeData != null && (Boolean) employeeData.getOrDefault("found", false)) {
                Role role = (Role) employeeData.get("role");

                User user = new User(
                    username,
                    "[secured]", // password not used outside of authentication
                    role,
                    (String) employeeData.get("employeeName")
                );
                // username IS the emp_id in this system; set it so getEmployeeId() works
                user.setEmployeeId(username);
                // Set position title and supervisor flag for proper display
                user.setPositionTitle((String) employeeData.get("employeePosition"));
                user.setSupervisor((Boolean) employeeData.get("isSupervisor"));
                return user;
            }
        } catch (Exception e) {
            log.error("Error in " + getClass().getSimpleName() + ".getUserByUsername: " + e.getMessage());
        }

        return null;
    }
}
