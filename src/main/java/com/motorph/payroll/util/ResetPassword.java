package com.motorph.payroll.util;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;

/**
 * Dev utility: resets a user_credentials row to a BCrypt-hashed password.
 *
 * Usage:
 *   PAYROLL_DB_PASSWORD=<dbpass> mvn -q exec:java -Dexec.mainClass=com.motorph.payroll.util.ResetPassword \
 *       -Dexec.args="<empId> <newPassword>"
 *
 * Credentials are read from environment variables, never hardcoded:
 *   PAYROLL_DB_URL      (default jdbc:mysql://localhost:3306/payrollsystem_db)
 *   PAYROLL_DB_USER     (default root)
 *   PAYROLL_DB_PASSWORD (required)
 */
public class ResetPassword {
    private static final Logger log = LoggerFactory.getLogger(ResetPassword.class);

    public static void main(String[] args) {
        if (args.length < 2) {
            log.error("Usage: ResetPassword <empId> <newPassword>");
            return;
        }
        String empId = args[0];
        String password = args[1];

        String url  = System.getenv().getOrDefault("PAYROLL_DB_URL",
                        "jdbc:mysql://localhost:3306/payrollsystem_db");
        String user = System.getenv().getOrDefault("PAYROLL_DB_USER", "root");
        String pass = System.getenv("PAYROLL_DB_PASSWORD");
        if (pass == null || pass.isEmpty()) {
            log.error("Set the PAYROLL_DB_PASSWORD environment variable first.");
            return;
        }

        String hashed = BCrypt.hashpw(password, BCrypt.gensalt(12));

        try (Connection conn = DriverManager.getConnection(url, user, pass);
             PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO user_credentials (emp_id, password, account_status, created_by) " +
                "VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE password=?, created_by=?")) {
            ps.setString(1, empId);
            ps.setString(2, hashed);
            ps.setString(3, "Active");
            ps.setString(4, "System");
            ps.setString(5, hashed);
            ps.setString(6, "System");
            ps.executeUpdate();
            log.info("Password reset successfully for emp_id {}", empId);
        } catch (Exception e) {
            log.error("Password reset failed: {}", e.getMessage());
        }
    }
}
