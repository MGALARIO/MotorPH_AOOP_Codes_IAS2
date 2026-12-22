package com.motorph.payroll.util;

import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;

public class ResetPassword {
    public static void main(String[] args) {
        String password = "Password@123";
        String hashed = BCrypt.hashpw(password, BCrypt.gensalt(12));
        System.out.println("Hash: " + hashed);
        System.out.println("Length: " + hashed.length());
        
        try (Connection conn = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/payrollsystemdatabase_test", 
                "root", "password123")) {
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO user_credentials (emp_id, password, account_status, created_by) " +
                "VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE password=?, created_by=?");
            ps.setString(1, "10048");
            ps.setString(2, hashed);
            ps.setString(3, "Active");
            ps.setString(4, "System");
            ps.setString(5, hashed);
            ps.setString(6, "System");
            ps.executeUpdate();
            System.out.println("Password reset successfully");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
