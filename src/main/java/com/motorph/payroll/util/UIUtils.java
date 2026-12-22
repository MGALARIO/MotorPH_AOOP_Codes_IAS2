package com.motorph.payroll.util;

import javafx.scene.control.Alert;

/**
 * Utility class for common UI operations
 * Consolidates duplicate showAlert methods from multiple controllers
 */
public class UIUtils {
    
    /**
     * Show an alert dialog with the specified type, title and message
     * @param type The alert type (INFORMATION, WARNING, ERROR, etc.)
     * @param title The dialog title
     * @param message The dialog content message
     */
    public static void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Show an information alert (convenience method)
     * @param title The dialog title
     * @param message The dialog content message
     */
    public static void showInfo(String title, String message) {
        showAlert(Alert.AlertType.INFORMATION, title, message);
    }
    
    /**
     * Show a warning alert (convenience method)
     * @param title The dialog title
     * @param message The dialog content message
     */
    public static void showWarning(String title, String message) {
        showAlert(Alert.AlertType.WARNING, title, message);
    }
    
    /**
     * Show an error alert (convenience method)
     * @param title The dialog title
     * @param message The dialog content message
     */
    public static void showError(String title, String message) {
        showAlert(Alert.AlertType.ERROR, title, message);
    }
}
