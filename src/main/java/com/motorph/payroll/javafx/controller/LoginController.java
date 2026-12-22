package com.motorph.payroll.javafx.controller;

import com.motorph.payroll.javafx.UnifiedApplication;
import com.motorph.payroll.javafx.WelcomeDialog;
import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.service.AuthenticationService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * JavaFX Login Controller following MVC pattern
 * Handles login logic and coordinates between view and service layers
 */
public class LoginController {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(LoginController.class);

    
    private AuthenticationService authService;
    
    @FXML
    private TextField username;
    @FXML
    private PasswordField password;
    @FXML
    private TextField passwordVisible;
    @FXML
    private Button togglePasswordBtn;
    @FXML
    private Button loginBtn;
    @FXML
    private Button close;
    
    private boolean passwordShown = false;

    public LoginController() {
        this.authService = com.motorph.payroll.service.impl.AuthenticationServiceImpl.getInstance();
    }
    
    @FXML
    public void initialize() {
        password.setOnAction(event -> loginAdmin());
        passwordVisible.setOnAction(event -> loginAdmin());
        // Bind the visible text field to the password field
        passwordVisible.textProperty().bindBidirectional(password.textProperty());
    }
    
    @FXML
    public void togglePasswordVisibility() {
        passwordShown = !passwordShown;
        if (passwordShown) {
            password.setVisible(false);
            password.setManaged(false);
            passwordVisible.setVisible(true);
            passwordVisible.setManaged(true);
            togglePasswordBtn.setText("🙈");
        } else {
            passwordVisible.setVisible(false);
            passwordVisible.setManaged(false);
            password.setVisible(true);
            password.setManaged(true);
            togglePasswordBtn.setText("👁");
        }
    }
    
    
    @FXML
    public void loginAdmin() {
        try {
            Alert alert;

            if (username.getText().isEmpty() || password.getText().isEmpty()) {
                alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText(null);
                alert.setContentText("Please fill in all fields.");
                alert.showAndWait();
                return;
            }

            String user = username.getText().trim();
            String pass = password.getText().trim();

            // Check DB-persisted lockout before attempting authentication
            if (com.motorph.payroll.service.DashboardDataService.isLockedOut(user)) {
                String expiry = com.motorph.payroll.service.DashboardDataService.getLockoutExpiry(user);
                alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Account Locked");
                alert.setHeaderText("Account Temporarily Locked");
                alert.setContentText("This account is locked until " + expiry + ".\n\n" +
                    "Please try again later or contact IT support.\n\nContact: support@motorph.com");
                alert.showAndWait();
                return;
            }

            loginBtn.setText("Signing In...");
            loginBtn.setDisable(true);

            User authenticatedUser = authService.authenticate(user, pass);

            loginBtn.setText("Sign In");
            loginBtn.setDisable(false);

            if (authenticatedUser != null) {
                com.motorph.payroll.service.DashboardDataService.resetFailedAttempts(user);
                
                // Log successful login to audit log
                com.motorph.payroll.service.DashboardDataService.logAuditEntry(
                    authenticatedUser.getEmployeeId(),
                    authenticatedUser.getFullName(),
                    "Logged in to the system"
                );

                Stage loginStage = (Stage) loginBtn.getScene().getWindow();
                loginStage.hide();

                WelcomeDialog welcomeDialog = new WelcomeDialog(authenticatedUser);
                if (welcomeDialog.showAndWait()) {
                    try {
                        UnifiedApplication.getInstance().showDashboardScene(authenticatedUser);
                    } catch (Exception e) {
                        log.error("Failed to open dashboard: " + e.getMessage());
                        Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                        errorAlert.setTitle("Dashboard Error");
                        errorAlert.setHeaderText("Failed to load dashboard");
                        errorAlert.setContentText("Error opening dashboard: " + e.getMessage());
                        errorAlert.showAndWait();
                    }
                } else {
                    username.clear();
                    password.clear();
                    username.requestFocus();
                    loginStage.show();
                }

            } else {
                com.motorph.payroll.service.DashboardDataService.recordFailedAttempt(user);

                if (com.motorph.payroll.service.DashboardDataService.isLockedOut(user)) {
                    String expiry = com.motorph.payroll.service.DashboardDataService.getLockoutExpiry(user);
                    alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Account Locked");
                    alert.setHeaderText("Too Many Failed Login Attempts");
                    alert.setContentText("Your account has been locked until " + expiry +
                        " due to too many failed login attempts.\n\n" +
                        "Please try again later or contact IT support.\n\nContact: support@motorph.com");
                    alert.showAndWait();
                } else {
                    int attempts  = com.motorph.payroll.service.DashboardDataService.getFailedAttemptCount(user);
                    int remaining = 3 - attempts;
                    alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Login Failed");
                    alert.setHeaderText("Invalid Credentials");
                    alert.setContentText("Invalid username or password.\n\n" +
                        "Attempts remaining: " + remaining + "\n" +
                        "After 3 failed attempts, your account will be locked for 30 minutes.");
                    alert.showAndWait();
                }
            }

        } catch (Exception e) {
            log.error("Login error: " + e.getMessage());
            Alert errorAlert = new Alert(Alert.AlertType.ERROR);
            errorAlert.setTitle("Login Error");
            errorAlert.setHeaderText("Authentication Error");
            errorAlert.setContentText("An error occurred during login: " + e.getMessage());
            errorAlert.showAndWait();
        }
    }
    
    @FXML
    public void handleClose() {
        javafx.application.Platform.exit();
    }


    @FXML
    public void close() {
        javafx.application.Platform.exit();
    }


    @FXML
    public void handleForgotPassword() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Forgot Password");
        alert.setHeaderText("Password Recovery");
        alert.setContentText("Please contact your system administrator to reset your password.\n\nContact: support@motorph.com");
        alert.showAndWait();
    }
}
