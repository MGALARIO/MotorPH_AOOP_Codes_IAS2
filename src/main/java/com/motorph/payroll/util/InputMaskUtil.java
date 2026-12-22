package com.motorph.payroll.util;

import javafx.scene.control.TextField;

/**
 * Utility class for adding input masks to TextFields
 * Provides auto-formatting for government IDs
 */
public class InputMaskUtil {
    
    /**
     * Add SSS input mask: XX-XXXXXXX-X (10 digits)
     */
    public static void addSSS_Mask(TextField field) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (field.isDisabled()) return;
            String digits = newVal.replaceAll("[^0-9]", "");
            if (digits.length() > 10) digits = digits.substring(0, 10);
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i == 2 || i == 9) formatted.append("-");
                formatted.append(digits.charAt(i));
            }
            if (!formatted.toString().equals(newVal)) {
                field.setText(formatted.toString());
            }
        });
    }
    
    /**
     * Add TIN input mask: XXX-XXX-XXX-XXX (12 digits)
     */
    public static void addTIN_Mask(TextField field) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (field.isDisabled()) return;
            String digits = newVal.replaceAll("[^0-9]", "");
            if (digits.length() > 12) digits = digits.substring(0, 12);
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i == 3 || i == 6 || i == 9) formatted.append("-");
                formatted.append(digits.charAt(i));
            }
            if (!formatted.toString().equals(newVal)) {
                field.setText(formatted.toString());
            }
        });
    }
    
    /**
     * Add Pag-IBIG input mask: XXXX-XXXX-XXXX (12 digits)
     */
    public static void addPagIBIG_Mask(TextField field) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (field.isDisabled()) return;
            String digits = newVal.replaceAll("[^0-9]", "");
            if (digits.length() > 12) digits = digits.substring(0, 12);
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i == 4 || i == 8) formatted.append("-");
                formatted.append(digits.charAt(i));
            }
            if (!formatted.toString().equals(newVal)) {
                field.setText(formatted.toString());
            }
        });
    }
    
    /**
     * Add PhilHealth input mask: XX-XXXXXXXXX-X (12 digits)
     */
    public static void addPhilHealth_Mask(TextField field) {
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (field.isDisabled()) return;
            String digits = newVal.replaceAll("[^0-9]", "");
            if (digits.length() > 12) digits = digits.substring(0, 12);
            StringBuilder formatted = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i == 2 || i == 11) formatted.append("-");
                formatted.append(digits.charAt(i));
            }
            if (!formatted.toString().equals(newVal)) {
                field.setText(formatted.toString());
            }
        });
    }
}
