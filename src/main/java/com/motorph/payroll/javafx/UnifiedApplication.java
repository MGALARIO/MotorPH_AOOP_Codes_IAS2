package com.motorph.payroll.javafx;

import com.motorph.payroll.javafx.dashboard.DashboardFactory;
import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.service.AuthenticationService;
import com.motorph.payroll.service.impl.AuthenticationServiceImpl;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = {"MS_EXPOSE_REP", "ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD",
             "EI_EXPOSE_REP", "EI_EXPOSE_REP2"},
    justification = "Application singleton and JavaFX Stage exposure are intentional framework patterns.")
public class UnifiedApplication extends Application {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UnifiedApplication.class);

    
    private static UnifiedApplication instance;
    private AuthenticationService authService;
    private Stage primaryStage;
    private Scene loginScene;
    private Scene dashboardScene;
    private BaseDashboard currentDashboard;
    private static final double LOGIN_WIDTH  = 620;
    private static final double LOGIN_HEIGHT = 460;
    
    @Override
    public void init() {
        this.authService = AuthenticationServiceImpl.getInstance();
    }
    
    @Override
    public void start(Stage primaryStage) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            log.error("Unhandled exception in thread " + thread.getName() + ": " + throwable.getMessage());
        });

        this.primaryStage = primaryStage;
        UnifiedApplication.instance = this;

        com.motorph.payroll.service.DashboardDataService.ensureUserCredentialsTable();

        Thread leaveBalanceSeedThread = new Thread(
            () -> com.motorph.payroll.service.DashboardDataService.seedMissingEmployeeLeaveBalances());
        leaveBalanceSeedThread.setDaemon(true);
        leaveBalanceSeedThread.setName("leave-balance-startup-seed");
        leaveBalanceSeedThread.start();

        try {
            setupPrimaryStage();
            showLoginScene();
        } catch (Exception e) {
            log.error("Failed to start application: " + e.getMessage());
            showError("Failed to start application: " + e.getMessage());
        }
    }
    
    private void setupPrimaryStage() {
        primaryStage.setTitle("MotorPH Payroll System");
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        
        try {
            primaryStage.getIcons().add(
                new javafx.scene.image.Image(
                    getClass().getResourceAsStream("/images/motorph-logo.png")
                )
            );
        } catch (Exception e) {
            // Optional resource; app continues with defaults
        }
    }
    
    public void showLoginScene() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/motorph/payroll/javafx/view/login.fxml")
            );
            Parent root = loader.load();

            loginScene = new Scene(root, LOGIN_WIDTH, LOGIN_HEIGHT);
            applySceneStyling(loginScene);

            primaryStage.setScene(loginScene);
            primaryStage.setMaximized(false);
            primaryStage.setResizable(false);
            primaryStage.sizeToScene();
            primaryStage.centerOnScreen();
            primaryStage.show();

            Platform.runLater(() -> {
                javafx.scene.control.TextField usernameField =
                    (javafx.scene.control.TextField) root.lookup("#username");
                if (usernameField != null) {
                    usernameField.requestFocus();
                }
            });

        } catch (Exception e) {
            log.error("Failed to load login scene: " + e.getMessage());
            showError("Failed to load login scene: " + e.getMessage());
        }
    }
    
    public void showDashboardScene(User user) {
        try {
            currentDashboard = DashboardFactory.create(user);
            dashboardScene = currentDashboard.createDashboardScene(primaryStage);
            applySceneStyling(dashboardScene);

            primaryStage.setScene(dashboardScene);
            primaryStage.setMaximized(false);
            primaryStage.setResizable(false);
            primaryStage.setWidth(1280);
            primaryStage.setHeight(760);
            primaryStage.centerOnScreen();
            primaryStage.show();
            primaryStage.toFront();

        } catch (Exception e) {
            log.error("Failed to load dashboard: " + e.getMessage());
            showError("Failed to load dashboard: " + e.getMessage());
            showLoginScene();
        }
    }
    
    private void applySceneStyling(Scene scene) {
        try {
            scene.getStylesheets().add(
                getClass().getResource("/com/motorph/payroll/javafx/view/loginDesign.css").toExternalForm()
            );
        } catch (Exception e) {
            // Optional resource; app continues with defaults
        }
    }
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("MotorPH Payroll System - Error");
        alert.setHeaderText("Application Error");
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    public static UnifiedApplication getInstance() {
        return instance;
    }
    
    public Stage getPrimaryStage() {
        return primaryStage;
    }
    
    public AuthenticationService getAuthService() {
        return authService;
    }
    
    @Override
    public void stop() {
        if (currentDashboard != null) {
            currentDashboard.cleanup();
        }
        Platform.exit();
        Runtime.getRuntime().halt(0);
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}
