package com.motorph.payroll.util;

import java.util.regex.Pattern;

/**
 * Validation utility for employee data
 * Provides format validation for emails and government IDs
 */
public class ValidationUtil {
    
    // Email validation pattern
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );
    
    // Government ID patterns (Philippine format)
    private static final Pattern SSS_PATTERN = Pattern.compile(
        "^\\d{2}-\\d{7}-\\d{1}$"  // XX-XXXXXXX-X
    );
    
    private static final Pattern TIN_PATTERN = Pattern.compile(
        "^\\d{3}-\\d{3}-\\d{3}-\\d{3}$"  // XXX-XXX-XXX-XXX
    );
    
    private static final Pattern PAGIBIG_PATTERN = Pattern.compile(
        "^\\d{4}-\\d{4}-\\d{4}$"  // XXXX-XXXX-XXXX
    );
    
    private static final Pattern PHILHEALTH_PATTERN = Pattern.compile(
        "^\\d{2}-\\d{9}-\\d{1}$"  // XX-XXXXXXXXX-X
    );
    
    /**
     * Validate email format
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }
    
    /**
     * Validate SSS number format (XX-XXXXXXX-X)
     */
    public static boolean isValidSSS(String sss) {
        if (sss == null || sss.trim().isEmpty()) {
            return true; // Allow empty (optional field)
        }
        return SSS_PATTERN.matcher(sss.trim()).matches();
    }
    
    /**
     * Validate TIN format (XXX-XXX-XXX-XXX)
     */
    public static boolean isValidTIN(String tin) {
        if (tin == null || tin.trim().isEmpty()) {
            return true; // Allow empty (optional field)
        }
        return TIN_PATTERN.matcher(tin.trim()).matches();
    }
    
    /**
     * Validate Pag-IBIG number format (XXXX-XXXX-XXXX)
     */
    public static boolean isValidPagIBIG(String pagibig) {
        if (pagibig == null || pagibig.trim().isEmpty()) {
            return true; // Allow empty (optional field)
        }
        return PAGIBIG_PATTERN.matcher(pagibig.trim()).matches();
    }
    
    /**
     * Validate PhilHealth number format (XX-XXXXXXXXX-X)
     */
    public static boolean isValidPhilHealth(String philhealth) {
        if (philhealth == null || philhealth.trim().isEmpty()) {
            return true; // Allow empty (optional field)
        }
        return PHILHEALTH_PATTERN.matcher(philhealth.trim()).matches();
    }
    
    /**
     * Get error message for invalid email
     */
    public static String getEmailErrorMessage() {
        return "Invalid email format. Example: user@example.com";
    }
    
    /**
     * Get error message for invalid SSS
     */
    public static String getSSSErrorMessage() {
        return "Invalid SSS format. Required: XX-XXXXXXX-X (e.g., 34-1234567-8)";
    }
    
    /**
     * Get error message for invalid TIN
     */
    public static String getTINErrorMessage() {
        return "Invalid TIN format. Required: XXX-XXX-XXX-XXX (e.g., 123-456-789-000)";
    }
    
    /**
     * Get error message for invalid Pag-IBIG
     */
    public static String getPagIBIGErrorMessage() {
        return "Invalid Pag-IBIG format. Required: XXXX-XXXX-XXXX (e.g., 1234-5678-9012)";
    }
    
    /**
     * Get error message for invalid PhilHealth
     */
    public static String getPhilHealthErrorMessage() {
        return "Invalid PhilHealth format. Required: XX-XXXXXXXXX-X (e.g., 12-345678901-2)";
    }
}
