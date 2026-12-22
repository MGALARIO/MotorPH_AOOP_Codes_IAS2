package com.motorph.payroll.javafx;

import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.model.auth.Role;
import com.motorph.payroll.model.leave.LeaveRequest;
import com.motorph.payroll.model.leave.LeaveType;
import com.motorph.payroll.database.MySQLDatabaseConnection;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.FileChooser;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.Duration;
import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.motorph.payroll.service.PayslipService;
import com.motorph.payroll.service.impl.PayslipServiceImpl;
import com.motorph.payroll.service.LeaveManagementService;
import com.motorph.payroll.service.DashboardDataService;
import com.motorph.payroll.service.PayrollService;
import com.motorph.payroll.service.impl.PayrollServiceImpl;
import javafx.scene.control.TableCell;
import javafx.scene.control.CheckBox;
import javafx.scene.text.Text;
import javafx.application.Platform;

/**
 * Abstract base class for all role-specific dashboards.
 *
 * Responsibilities kept here:
 *  - Shared UI builders  (cards, tables, stat chips, headers)
 *  - Shared sub-views    (Leave Management, Attendance, Employee Mgmt,
 *                         Payroll Processing, Financial Reports, IT Help Desk,
 *                         IT Security, Employee Directory)
 *  - Navigation helpers  (navigateInCurrentTab, navigateTo)
 *  - Database helpers    (all getXxx() query methods)
 *
 * Each concrete role class provides:
 *  - createDashboardContent(): the role's homepage VBox
 *  - getTabTitle() / getTabIcon(): tab label/icon
 *  - Any role-exclusive sub-views not shared with other roles
 */
public abstract class BaseDashboard {

    protected final User currentUser;
    protected Stage stage;
    protected final MySQLDatabaseConnection db = MySQLDatabaseConnection.getInstance();
    private final PayrollService payrollService = new PayrollServiceImpl(db);

    // Employee dashboard navigation references (for embedded content switching)
    private StackPane employeeContentArea;
    private VBox employeeDashboardPanel;
    
    // Editable field references for profile editing
    private Map<String, TextField> editableFields = new HashMap<>();

    // Leave balance mini-stat card label (updated immediately after cancellation/approval)
    private Label leaveBalanceMiniLabel = null;
    // Leave status mini-stat card label (updated immediately after submit/cancel/HR action)
    private Label leaveStatusMiniLabel = null;
    
    // Security: Track failed password attempts for personal account access
    private int failedPasswordAttempts = 0;
    
    // Employee Management Form Fields
    private TextField addEmployee_employeeID;
    private TextField addEmployee_firstName;
    private TextField addEmployee_lastName;
    private ComboBox<String> addEmployee_gender;
    private ComboBox<String> addEmployee_civilStatus;
    private DatePicker addEmployee_birthday;
    private TextField addEmployee_department;
    private TextField addEmployee_position;
    private TextField addEmployee_salary;
    private ComboBox<String> addEmployee_taxStatus;
    private TextField addEmployee_phoneNum;
    private TextField addEmployee_sss;
    private TextField addEmployee_philhealth;
    private TextField addEmployee_pagibig;
    private TextField addEmployee_tin;
    
    private Button addEmployee_addBtn;
    private Button addEmployee_updateBtn;
    private Button addEmployee_deleteBtn;
    private Button addEmployee_clearBtn;
    private AnchorPane addEmployee_form;
    
    // Auto-refresh scheduler for dashboard statistics
    private ScheduledExecutorService dashboardScheduler;
    private LocalDate lastRefreshDate;
    
    // PayslipView reference for auto-refresh
    private PayslipView employeePayslipView;
    
    public BaseDashboard(User user) {
        this.currentUser = user;
        this.lastRefreshDate = LocalDate.now();
        ensureLeaveRequestSchema();
        // Enable auto-refresh for dashboard statistics
        initializeAutoRefresh();
    }

    // Abstract contract: every role subclass must implement these
    /**
     * Returns the role-specific dashboard homepage VBox.
     * Called polymorphically by createContentArea(); no switch statement needed.
     */
    public abstract VBox createDashboardContent();

    /** Role display name shown on the dashboard tab (overridden by subclasses). */
    public String getDashboardTabTitle() { return "Dashboard"; }

    /** Optional tab icon (overridden by subclasses; null = no icon). */
    public javafx.scene.image.ImageView getDashboardTabIcon() { return null; }

    private void ensureLeaveRequestSchema() {
        com.motorph.payroll.service.DashboardDataService.ensureLeaveRequestSchema();
    }
    
    // Auto-refresh dashboard stats every minute
    private void initializeAutoRefresh() {
        dashboardScheduler = Executors.newSingleThreadScheduledExecutor();
        
        // Schedule task to run every minute to check for date change
        dashboardScheduler.scheduleAtFixedRate(() -> {
            LocalDate currentDate = LocalDate.now();
            
            // Check if date has changed (midnight passed)
            if (!currentDate.equals(lastRefreshDate)) {
                // If the year rolled over, seed the new year's leave balances for all employees
                if (currentDate.getYear() != lastRefreshDate.getYear()) {
                    Thread yearRenewalThread = new Thread(
                        () -> com.motorph.payroll.service.DashboardDataService.seedMissingEmployeeLeaveBalances());
                    yearRenewalThread.setDaemon(true);
                    yearRenewalThread.setName("leave-balance-year-renewal");
                    yearRenewalThread.start();
                }

                lastRefreshDate = currentDate;
                
                // Update dashboard on JavaFX Application Thread
                javafx.application.Platform.runLater(() -> {
                    refreshDashboardStatistics();
                });
            }
        }, 0, 1, TimeUnit.MINUTES); // Check every minute
    }
    
    // Get employee ID from username
    private int getEmployeeIdFromUsername(String username) {
        // For now, just try to parse as number - the database queries can cause startup issues
        try {
            return (int) Long.parseLong(username);
        } catch (NumberFormatException ex) {
            System.err.println("Could not parse employee ID from username: " + username);
            return -1; // Invalid ID
        }
    }

    // Refresh dashboard stats
    private void refreshDashboardStatistics() {
        try {
            // Refresh counts using a single batched connection
            com.motorph.payroll.service.DashboardDataService.getBatchedHRStats();
            
            // Refresh payslip data if available
            if (employeePayslipView != null) {
                employeePayslipView.refreshPayslipData();
            }
            
        } catch (Exception e) {
            System.err.println("Error refreshing dashboard statistics: " + e.getMessage());
        }
    }
    
    // Stop scheduler when closing
    public void cleanup() {
        if (dashboardScheduler != null && !dashboardScheduler.isShutdown()) {
            dashboardScheduler.shutdown();
            try {
                if (!dashboardScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    dashboardScheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                dashboardScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    // Create main dashboard scene
    public Scene createDashboardScene(Stage stage) {
        this.stage = stage;
        // Main layout
        BorderPane mainLayout = new BorderPane();
        mainLayout.setStyle("-fx-background-color: #f5f7fa;");
        
        // Create header
        HBox header = createHeader();
        header.setPadding(new Insets(15, 30, 15, 20));
        header.setStyle("-fx-background-color: white; -fx-border-color: #e9ecef; -fx-border-width: 0 0 1 0;");
        
        // Create content area - scrollable for large content
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setStyle("-fx-background: #f5f7fa; -fx-border-color: transparent;");
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        
        Node contentArea = createContentArea();
        scrollPane.setContent(contentArea);
        
        // Create footer
        HBox footer = createFooter();
        footer.setPadding(new Insets(10, 30, 10, 30));
        footer.setStyle("-fx-background-color: white; -fx-border-color: #e9ecef; -fx-border-width: 1 0 0 0;");
        
        // Assemble layout
        mainLayout.setTop(header);
        mainLayout.setCenter(scrollPane);
        mainLayout.setBottom(footer);
        
        Scene scene = new Scene(mainLayout);
        try {
            scene.getStylesheets().add(
                getClass().getResource("/css/professional-dashboard.css").toExternalForm()
            );
        } catch (Exception e) {
            // CSS optional
        }
        
        return scene;
    }
    
    // Create top header bar
    private HBox createHeader() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        
        // Title on left: logo image + text
        HBox titleBox = new HBox(8);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        ImageView logoView = AppIcons.MOTORCYCLE.toImageView(24);
        Label titleLabel = new Label("MotorPH Payroll System");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.web("#008080"));
        titleBox.getChildren().addAll(logoView, titleLabel);
        
        // Spacer pushes right-side content to the right
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        // Right-side container: Employee info + Logout (positioned from RIGHT)
        HBox rightContainer = new HBox(30);
        rightContainer.setAlignment(Pos.CENTER_RIGHT);
        
        // Employee info - show position title for supervisors, department for rank-and-file
        String displayTitle = currentUser.isSupervisor() && currentUser.getPositionTitle() != null 
            ? currentUser.getPositionTitle() 
            : currentUser.getRole().getDisplayName();
        Label userLabel = new Label(currentUser.getFullName() + " | " + displayTitle);
        userLabel.setFont(Font.font("Segoe UI", 14));
        userLabel.setTextFill(Color.rgb(100, 116, 139));
        
        // Logout button - on far right
        Button logoutButton = new Button("Logout");
        logoutButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-background-radius: 5; -fx-padding: 8 25;");
        logoutButton.setOnAction(e -> {
            // Log logout to audit log
            com.motorph.payroll.service.DashboardDataService.logAuditEntry(
                currentUser.getEmployeeId(),
                currentUser.getFullName(),
                "Logged out of the system"
            );
            UnifiedApplication.getInstance().showLoginScene();
        });
        
        rightContainer.getChildren().addAll(userLabel, logoutButton);
        
        header.getChildren().addAll(titleBox, spacer, rightContainer);
        return header;
    }
    
    private Node createContentArea() {
        // For basic employees, show only self-service dashboard (no role tab)
        if (currentUser.getRole() == Role.EMPLOYEE) {
            VBox employeeDash = createEmployeeCardDashboard();
            VBox.setVgrow(employeeDash, Priority.ALWAYS);
            return employeeDash;
        }

        // For all other roles: tabbed interface (My Account + Role Dashboard)
        javafx.scene.control.TabPane tabPane = new javafx.scene.control.TabPane();
        tabPane.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-background-color: #f5f7fa;");

        // Tab 1: Self-Service (password protected)
        javafx.scene.control.Tab selfServiceTab = new javafx.scene.control.Tab("My Account");
        selfServiceTab.setGraphic(AppIcons.SECURITY.toImageView(16));
        selfServiceTab.setContent(createEmployeeSelfServicePanel());
        tabPane.getTabs().add(selfServiceTab);

        // Tab 2: Role-specific dashboard, resolved via subclass createDashboardContent().
        javafx.scene.control.Tab roleTab = new javafx.scene.control.Tab(getDashboardTabTitle());
        if (getDashboardTabIcon() != null) roleTab.setGraphic(getDashboardTabIcon());
        roleTab.setContent(this.createDashboardContent()); // polymorphic dispatch
        tabPane.getTabs().add(roleTab);
        tabPane.getSelectionModel().select(roleTab); // default to role tab

        // Password protection for Account tab
        final javafx.scene.control.Tab finalRoleTab = roleTab;
        final javafx.scene.control.Tab finalSelfServiceTab = selfServiceTab;
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == finalSelfServiceTab && oldTab != finalSelfServiceTab) {
                if (!verifyPasswordForPersonalAccess()) {
                    javafx.application.Platform.runLater(() ->
                        tabPane.getSelectionModel().select(finalRoleTab));
                } else {
                    // Always reset to the employee card dashboard so previous
                    // sub-view navigation (e.g. My Payslips) does not bleed into
                    // the next visit to My Account
                    finalSelfServiceTab.setContent(createEmployeeSelfServicePanel());
                }
            }
        });

        return tabPane;
    }
    
    /**
     * Create Employee Self-Service Panel
     * This panel is shown to ALL users regardless of role
     * Provides access to personal features: Profile, Payslips, Leave, Attendance
     */
    private VBox createEmployeeSelfServicePanel() {
        return createEmployeeCardDashboard();
    }
    
    
    
    
    // Create clickable module card — delegates to DashboardWidgetFactory
    protected VBox createHRModuleCard(String title, String description,
                                    AppIcons icon, Color accentColor,
                                    Runnable onAction) {
        return DashboardWidgetFactory.createHRModuleCard(title, description, icon, accentColor, onAction);
    }

    
    
    
    
    
    
    
    
    /**
     * Create Employee Profile content panel
     */
    private VBox createEmployeeProfileContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY PROFILE");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        VBox infoCard = new VBox(10);
        infoCard.setPadding(new Insets(20));
        infoCard.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #b2dfdb; -fx-border-width: 1;");
        
        infoCard.getChildren().addAll(
            createInfoRow("Employee ID:", currentUser.getUsername()),
            createInfoRow("Name:", currentUser.getFullName()),
            createInfoRow("Department:", "IT Department"),
            createInfoRow("Position:", "Software Developer"),
            createInfoRow("Email:", currentUser.getUsername().toLowerCase() + "@motorph.com"),
            createInfoRow("Phone:", "(02) 8123-4567")
        );
        
        Button editBtn = new Button("Edit Profile");
        editBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold;");
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, infoCard, editBtn, spacer);
        return panel;
    }
    
    /**
     * Create info row for profile
     */
    private HBox createInfoRow(String label, String value) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        
        Label labelNode = new Label(label);
        labelNode.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        labelNode.setTextFill(Color.web("#008080"));
        
        Label valueNode = new Label(value);
        valueNode.setFont(Font.font("Segoe UI", 14));
        valueNode.setTextFill(Color.web("#006666"));
        
        row.getChildren().addAll(labelNode, valueNode);
        return row;
    }
    
    /**
     * Create Employee Payslip content panel
     */
    private VBox createEmployeePayslipContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY PAYSLIPS");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        // Period selector
        HBox periodBox = new HBox(10);
        periodBox.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> monthCombo = new ComboBox<>();
        monthCombo.getItems().addAll("January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December");
        monthCombo.setValue("March");
        ComboBox<String> yearCombo = new ComboBox<>();
        yearCombo.getItems().addAll("2024", "2025");
        yearCombo.setValue("2025");
        Button viewBtn = new Button("View");
        viewBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        periodBox.getChildren().addAll(new Label("Period:"), monthCombo, yearCombo, viewBtn);
        
        // Payslip summary card
        VBox summaryCard = new VBox(10);
        summaryCard.setPadding(new Insets(20));
        summaryCard.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #b2dfdb; -fx-border-width: 1;");
        
        summaryCard.getChildren().addAll(
            createInfoRow("Basic Salary:", "₱45,000.00"),
            createInfoRow("Allowances:", "₱5,000.00"),
            createInfoRow("Gross Pay:", "₱50,000.00"),
            createInfoRow("Deductions:", "₱9,000.00"),
            createInfoRow("Net Pay:", "₱41,000.00")
        );
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, periodBox, summaryCard, spacer);
        return panel;
    }
    
    /**
     * Create Employee Leave content panel
     */
    private VBox createEmployeeLeaveContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("LEAVE MANAGEMENT");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        LeaveBalanceData lb0 = getCurrentEmployeeLeaveBalance();
        HBox balanceBox = new HBox(15);
        balanceBox.getChildren().addAll(
            createSummaryCard("Sick Leave",     String.format("%.0f days", lb0.sickLeave),      AppIcons.LEAVE, "#008080"),
            createSummaryCard("Vacation Leave", String.format("%.0f days", lb0.vacationLeave),  AppIcons.LEAVE, "#008080"),
            createSummaryCard("Emergency Leave",String.format("%.0f days", lb0.emergencyLeave), AppIcons.LEAVE, "#008080")
        );
        
        Button requestBtn = new Button("+ Request Leave");
        requestBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold;");
        requestBtn.setOnAction(e -> {
            if (employeeContentArea != null) {
                employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
            } else openLeaveRequest();
        });
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, balanceBox, requestBtn, spacer);
        return panel;
    }
    
    /**
     * Create Employee Attendance content panel
     */
    private VBox createEmployeeAttendanceContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY ATTENDANCE");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        // Clock in/out buttons
        HBox clockBox = new HBox(15);
        clockBox.setAlignment(Pos.CENTER);
        
        Button clockInBtn = new Button("Clock In");
        clockInBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 15 40;");
        
        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 15 40;");
        clockOutBtn.setDisable(true);
        
        clockBox.getChildren().addAll(clockInBtn, clockOutBtn);
        
        // Attendance table
        TableView<String> table = new TableView<>();
        table.setPrefHeight(300);
        table.setStyle("-fx-border-color: #b2dfdb; -fx-border-radius: 8;");
        
        String[] cols = {"Date", "Clock In", "Clock Out", "Hours", "Status"};
        for (String col : cols) {
            TableColumn<String, String> column = new TableColumn<>(col);
            column.setPrefWidth(130);
            table.getColumns().add(column);
        }
        
        table.getItems().addAll(
            "Mar 9, 2025 - 08:00 AM - 05:00 PM - 9.0 - Present",
            "Mar 8, 2025 - 08:05 AM - 05:00 PM - 8.9 - Present",
            "Mar 7, 2025 - 08:00 AM - 05:00 PM - 9.0 - Present"
        );
        
        panel.getChildren().addAll(titleLabel, clockBox, table);
        return panel;
    }
    
    /**
     * Combined Attendance view with two tabs: Clock In/Out and My Timecard.
     */
    private VBox createCombinedAttendanceView() {
        db.ensureAttendanceUniqueConstraint();

        VBox page = new VBox(16);
        page.setPadding(new Insets(25));
        page.setStyle("-fx-background-color: #f8fafc;");
        page.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Header
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Button backBtn = new Button("← Back");
        backBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #008080; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 6 12;");
        backBtn.setOnAction(ev -> navigateInCurrentTab(createEmployeeCardDashboard()));

        Label titleLbl = new Label("ATTENDANCE");
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLbl.setTextFill(Color.web("#008080"));

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        headerRow.getChildren().addAll(backBtn, titleLbl, hSpacer);

        // TabPane
        javafx.scene.control.TabPane tabPane = new javafx.scene.control.TabPane();
        tabPane.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-background-color: #f8fafc;");

        // Tab 1: Clock In/Out
        javafx.scene.control.Tab clockTab = new javafx.scene.control.Tab("Clock In/Out");
        clockTab.setContent(createClockInOutPanel());
        tabPane.getTabs().add(clockTab);

        // Tab 2: My Timecard
        javafx.scene.control.Tab timecardTab = new javafx.scene.control.Tab("My Timecard");
        timecardTab.setContent(createEmployeeMyAttendanceView());
        tabPane.getTabs().add(timecardTab);

        VBox.setVgrow(tabPane, Priority.ALWAYS);
        page.getChildren().addAll(headerRow, tabPane);
        return page;
    }

    /**
     * Clock In/Out panel embedded (extracted from openAttendanceView).
     */
    private VBox createClockInOutPanel() {
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setStyle("-fx-background-color: #f8fafc;");

        Label titleLabel = new Label("Clock In / Clock Out");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.web("#2c3e50"));

        Label dateTimeLabel = new Label();
        dateTimeLabel.setFont(Font.font("Segoe UI", 13));
        dateTimeLabel.setTextFill(Color.web("#008080"));

        Label statusLabel = new Label("Status: Not Clocked In");
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        statusLabel.setTextFill(Color.web("#dc3545"));

        Label durationLabel = new Label("Session: 00:00:00");
        durationLabel.setFont(Font.font("Segoe UI", 16));
        durationLabel.setTextFill(Color.web("#495057"));

        Label overbreakLabel = new Label("");
        overbreakLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        overbreakLabel.setTextFill(Color.web("#dc3545"));
        overbreakLabel.setWrapText(true);

        Label lunchTimerLabel = new Label("");
        lunchTimerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #dee2e6;");
        VBox.setMargin(separator, new Insets(8, 0, 8, 0));

        HBox buttonContainer = new HBox(20);
        buttonContainer.setAlignment(Pos.CENTER);
        buttonContainer.setPadding(new Insets(20));
        buttonContainer.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);");

        Button clockInBtn = new Button("Clock In");
        clockInBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        clockInBtn.setPrefWidth(150);
        clockInBtn.setPrefHeight(45);
        clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-background-radius: 8;");

        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        clockOutBtn.setPrefWidth(150);
        clockOutBtn.setPrefHeight(45);
        clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-background-radius: 8;");
        clockOutBtn.setDisable(true);

        Button lunchBtn = new Button("Start Lunch");
        lunchBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        lunchBtn.setPrefWidth(150);
        lunchBtn.setPrefHeight(45);
        lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
        lunchBtn.setDisable(true);

        buttonContainer.getChildren().addAll(clockInBtn, lunchBtn, clockOutBtn);

        GridPane recordBox = new GridPane();
        recordBox.setPadding(new Insets(15));
        recordBox.setHgap(15);
        recordBox.setVgap(12);
        recordBox.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8;");
        recordBox.setMaxWidth(800);

        Label recordTitle = new Label("Today's Record");
        recordTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        recordTitle.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(recordTitle, 0, 0, 4, 1);

        Label clockInLabel = new Label("Clock In:");
        clockInLabel.setFont(Font.font("Segoe UI", 13));
        clockInLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(clockInLabel, 0, 1);

        Label clockInRecord = new Label("00:00:00");
        clockInRecord.setFont(Font.font("Consolas", 13));
        clockInRecord.setTextFill(Color.web("#28a745"));
        GridPane.setConstraints(clockInRecord, 1, 1);

        Label spacerLabel = new Label("               ");
        GridPane.setConstraints(spacerLabel, 2, 1);

        Label lunchStartLabel = new Label("Lunch Start:");
        lunchStartLabel.setFont(Font.font("Segoe UI", 13));
        lunchStartLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(lunchStartLabel, 3, 1);

        Label lunchStartRecord = new Label("00:00:00");
        lunchStartRecord.setFont(Font.font("Consolas", 13));
        lunchStartRecord.setTextFill(Color.web("#ffc107"));
        GridPane.setConstraints(lunchStartRecord, 4, 1);

        Label clockOutLabel = new Label("Clock Out:");
        clockOutLabel.setFont(Font.font("Segoe UI", 13));
        clockOutLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(clockOutLabel, 0, 2);

        Label clockOutRecord = new Label("00:00:00");
        clockOutRecord.setFont(Font.font("Consolas", 13));
        clockOutRecord.setTextFill(Color.web("#dc3545"));
        GridPane.setConstraints(clockOutRecord, 1, 2);

        Label lunchEndLabel = new Label("Lunch End:");
        lunchEndLabel.setFont(Font.font("Segoe UI", 13));
        lunchEndLabel.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(lunchEndLabel, 3, 2);

        Label lunchEndRecord = new Label("00:00:00");
        lunchEndRecord.setFont(Font.font("Consolas", 13));
        lunchEndRecord.setTextFill(Color.web("#17a2b8"));
        GridPane.setConstraints(lunchEndRecord, 4, 2);

        Label overbreakLabelRow = new Label("Overbreak:");
        overbreakLabelRow.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        overbreakLabelRow.setTextFill(Color.web("#495057"));
        GridPane.setConstraints(overbreakLabelRow, 0, 3);

        Label overbreakRecord = new Label("00:00:00");
        overbreakRecord.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        overbreakRecord.setTextFill(Color.web("#dc3545"));
        GridPane.setConstraints(overbreakRecord, 1, 3);

        recordBox.getChildren().addAll(recordTitle,
            clockInLabel, clockInRecord, spacerLabel, lunchStartLabel, lunchStartRecord,
            clockOutLabel, clockOutRecord, lunchEndLabel, lunchEndRecord,
            overbreakLabelRow, overbreakRecord);

        // Attendance History table
        Label historyTitle = new Label("Attendance History  (double-click Late / Overtime rows to add a note)");
        historyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        historyTitle.setTextFill(Color.web("#495057"));
        VBox.setMargin(historyTitle, new Insets(10, 0, 4, 0));

        TableView<String[]> historyTable = new TableView<>();
        historyTable.setPrefHeight(220);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        historyTable.setStyle(
            "-fx-border-color: #dee2e6; -fx-border-radius: 5; " +
            "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");

        TableColumn<String[], String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        dateCol.setPrefWidth(95);

        TableColumn<String[], String> inCol = new TableColumn<>("In");
        inCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        inCol.setPrefWidth(88);

        TableColumn<String[], String> lunchCol = new TableColumn<>("Lunch");
        lunchCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        lunchCol.setPrefWidth(50);

        TableColumn<String[], String> outCol = new TableColumn<>("Out");
        outCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        outCol.setPrefWidth(88);

        TableColumn<String[], String> hoursCol = new TableColumn<>("Net Hrs");
        hoursCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        hoursCol.setPrefWidth(55);

        TableColumn<String[], String> otCol = new TableColumn<>("OT Hrs");
        otCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        otCol.setPrefWidth(55);

        TableColumn<String[], String> lateCol = new TableColumn<>("Late");
        lateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        lateCol.setPrefWidth(62);
        lateCol.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || "--".equals(item)) { setText(null); setStyle(""); }
                else { setText(item); setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;"); }
            }
        });

        TableColumn<String[], String> overbreakCol = new TableColumn<>("Overbreak");
        overbreakCol.setCellValueFactory(d -> {
            String[] r = d.getValue();
            if (r.length <= 7) return new javafx.beans.property.SimpleStringProperty("");
            return new javafx.beans.property.SimpleStringProperty(r[7]);
        });
        overbreakCol.setPrefWidth(68);

        TableColumn<String[], String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));
        statusCol.setPrefWidth(105);
        statusCol.setCellFactory(col -> new TableCell<String[], String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.contains("Late") && (item.contains("Overtime") || item.contains("OT"))) {
                        setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;");
                    } else if (item.contains("Late")) {
                        setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;");
                    } else if (item.contains("Overtime") || item.contains("OT")) {
                        setStyle("-fx-text-fill: #0ea5e9; -fx-font-weight: bold;");
                    } else if (item.contains("Complete")) {
                        setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #6c757d;");
                    }
                }
            }
        });

        historyTable.getColumns().addAll(dateCol, inCol, lunchCol, outCol, hoursCol, otCol, lateCol, overbreakCol, statusCol);

        String empId = currentUser.getEmployeeId();
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> dbHistory = db.getAttendanceHistory(empId, 30);
        for (Map<String, Object> row : dbHistory) {
            try {
                historyTable.getItems().add(attendanceDbRowToDisplay(row));
            } catch (Exception rowEx) {
                System.err.println("attendanceDbRowToDisplay error (row skipped): " + rowEx.getMessage());
            }
        }
        if (historyTable.getItems().isEmpty()) {
            historyTable.getItems().add(new String[]{
                today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                "--", "--", "--", "--", "--", "--", "--", "No entries yet", today.toString()
            });
        }

        final LocalTime[] clockInTime    = new LocalTime[1];
        final LocalTime[] clockOutTime   = new LocalTime[1];
        final LocalTime[] lunchStartTime = new LocalTime[1];
        final LocalTime[] lunchEndTime   = new LocalTime[1];
        final boolean[]   isOnLunch      = {false};
        final boolean[]   isClockedIn    = {false};
        final Duration[]  overbreakDuration = {Duration.ZERO};

        final long      STD_LUNCH_MIN = 60L;
        final LocalTime STD_START     = LocalTime.of(8, 0, 0);

        for (Map<String, Object> row : dbHistory) {
            java.sql.Date rowSqlDate = (java.sql.Date) row.get("date");
            if (rowSqlDate == null || !rowSqlDate.toLocalDate().equals(today)) continue;

            java.sql.Time dbIn         = (java.sql.Time) row.get("time_in");
            java.sql.Time dbOut        = (java.sql.Time) row.get("time_out");
            java.sql.Time dbLunchStart = (java.sql.Time) row.get("break_out");
            java.sql.Time dbLunchEnd   = (java.sql.Time) row.get("break_in");
            java.sql.Time dbOverbreak  = (java.sql.Time) row.get("over_break");

            final DateTimeFormatter R12H = DateTimeFormatter.ofPattern("hh:mm:ss a");
            if (dbIn != null) {
                clockInTime[0] = dbIn.toLocalTime();
                isClockedIn[0] = true;
                clockInRecord.setText(clockInTime[0].format(R12H));
                clockInBtn.setDisable(true);
                clockOutBtn.setDisable(false);
                lunchBtn.setDisable(false);
                boolean isLate = clockInTime[0].isAfter(STD_START);
                statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
                statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));
            }
            if (dbLunchStart != null) {
                lunchStartTime[0] = dbLunchStart.toLocalTime();
                lunchStartRecord.setText(lunchStartTime[0].format(R12H));
            }
            if (dbLunchEnd != null) {
                lunchEndTime[0] = dbLunchEnd.toLocalTime();
                lunchEndRecord.setText(lunchEndTime[0].format(R12H));
                if (dbOverbreak != null) {
                    Duration ob = Duration.between(LocalTime.MIDNIGHT, dbOverbreak.toLocalTime());
                    overbreakDuration[0] = ob;
                    if (ob.toMinutes() > 0) {
                        overbreakRecord.setText(String.format("%02d:%02d:%02d",
                            ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
                    }
                }
            }
            if (dbOut != null) {
                clockOutTime[0] = dbOut.toLocalTime();
                clockOutRecord.setText(clockOutTime[0].format(R12H));
                clockOutBtn.setDisable(true);
                lunchBtn.setDisable(true);
                statusLabel.setText("Status: Clocked Out");
                statusLabel.setTextFill(Color.web("#6c757d"));
            }
            break;
        }

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                dateTimeLabel.setText(java.time.LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy - hh:mm:ss a")));

                if (isClockedIn[0] && clockOutTime[0] == null) {
                    LocalTime nowTime = LocalTime.now();
                    Duration session  = Duration.between(clockInTime[0], nowTime);

                    long completedLunchMin = 0L;
                    if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                        long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                        completedLunchMin = Math.max(actual, STD_LUNCH_MIN);
                    }
                    Duration net = session.minusMinutes(completedLunchMin);
                    if (net.isNegative()) net = Duration.ZERO;

                    if (isOnLunch[0]) {
                        Duration liveL = Duration.between(lunchStartTime[0], nowTime);
                        long lunchMin  = liveL.toMinutes();
                        long remaining = STD_LUNCH_MIN - lunchMin;
                        if (remaining > 0) {
                            lunchTimerLabel.setText(String.format(
                                "🍽 LUNCH: %02d:%02d:%02d (%d min remaining)",
                                liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), remaining));
                            lunchTimerLabel.setTextFill(Color.web("#17a2b8"));
                        } else {
                            lunchTimerLabel.setText(String.format(
                                "⚠ OVERBREAK: %02d:%02d:%02d (%d min over limit)",
                                liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), -remaining));
                            lunchTimerLabel.setTextFill(Color.web("#dc3545"));
                        }
                    } else {
                        lunchTimerLabel.setText("");
                    }

                    if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                        long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                        if (actual > STD_LUNCH_MIN) {
                            overbreakLabel.setText(String.format(
                                "⚠ OVERBREAK DEDUCTED: %d min from working hours", actual - STD_LUNCH_MIN));
                            overbreakLabel.setTextFill(Color.web("#dc3545"));
                        } else {
                            overbreakLabel.setText("");
                        }
                    }

                    durationLabel.setText(String.format("Session: %02d:%02d:%02d",
                        net.toHours(), net.toMinutesPart(), net.toSecondsPart()));
                }
            })
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();

        clockInBtn.setOnAction(e -> {
            clockInTime[0] = LocalTime.now();
            isClockedIn[0] = true;
            final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
            String timeStr = clockInTime[0].format(FMT12);
            clockInRecord.setText(timeStr);

            boolean isLate = clockInTime[0].isAfter(STD_START);
            statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
            statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));

            String lateStr = "--";
            if (isLate) {
                Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                lateStr = String.format("%02d:%02d:%02d",
                    lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
            }

            clockInBtn.setDisable(true);
            clockOutBtn.setDisable(false);
            lunchBtn.setDisable(false);

            db.saveAttendanceRecord(empId, today, clockInTime[0], null, null, null, null);

            boolean updated = false;
            for (int i = 0; i < historyTable.getItems().size(); i++) {
                String[] r = historyTable.getItems().get(i);
                if (r.length >= 10 && today.toString().equals(r[9])) {
                    r[1] = timeStr;
                    r[6] = lateStr;
                    r[8] = isLate ? "Late (In Progress)" : "In Progress";
                    historyTable.getItems().set(i, r);
                    updated = true;
                    break;
                }
            }
            if (!updated) {
                historyTable.getItems().removeIf(r -> r.length >= 9 && "No entries yet".equals(r[8]));
                String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                historyTable.getItems().add(0, new String[]{
                    todayDisp, timeStr, "--", "--", "--", "--", lateStr, "--",
                    isLate ? "Late (In Progress)" : "In Progress", today.toString()
                });
            }
            historyTable.refresh();
            addTransactionToHistory("Clocked In");
            showAlert("Clock In", "You have successfully clocked in at " + timeStr);
        });

        lunchBtn.setOnAction(e -> {
            if (!isOnLunch[0]) {
                lunchStartTime[0] = LocalTime.now();
                isOnLunch[0] = true;
                String timeStr = lunchStartTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                lunchStartRecord.setText(timeStr);

                lunchBtn.setText("End Lunch Break");
                lunchBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-background-radius: 8;");
                statusLabel.setText("Status: On Lunch Break");
                statusLabel.setTextFill(Color.web("#ffc107"));
                clockOutBtn.setDisable(true);
                lunchTimerLabel.setText("🍽 LUNCH STARTED — 60:00 remaining");
                lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

                db.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], null, null);
                showAlert("Lunch Break", "Lunch break started at " + timeStr +
                    "\n\nNote: 1 hour limit. Excess will be tagged as overbreak.");
            } else {
                lunchEndTime[0] = LocalTime.now();
                isOnLunch[0] = false;
                String timeStr = lunchEndTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                lunchEndRecord.setText(timeStr);

                long actualLunchMin = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                Duration ob = Duration.ZERO;
                if (actualLunchMin > STD_LUNCH_MIN) {
                    ob = Duration.ofMinutes(actualLunchMin - STD_LUNCH_MIN);
                    long overH = ob.toHours();
                    long overM = ob.toMinutesPart();
                    overbreakRecord.setText(String.format("%02d:%02d:00", overH, overM));
                    overbreakDuration[0] = ob;

                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Overbreak Warning");
                    alert.setHeaderText("Lunch Break Exceeded 1 Hour Limit");
                    alert.setContentText(String.format(
                        "Lunch Duration: %02d:%02d\nAllowed: 1:00\nOverbreak: %02d:%02d\n\n" +
                        "The overbreak time will be deducted from your working hours.",
                        actualLunchMin / 60, actualLunchMin % 60, overH, overM));
                    alert.showAndWait();
                } else {
                    overbreakDuration[0] = Duration.ZERO;
                    overbreakRecord.setText("00:00:00");
                }

                lunchTimerLabel.setText("");
                lunchBtn.setText("Start Lunch Break");
                lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
                statusLabel.setText("Status: Clocked In");
                statusLabel.setTextFill(Color.web("#28a745"));
                clockOutBtn.setDisable(false);

                LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
                db.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], lunchEndTime[0], obTime);

                String lunchStr = String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60);
                for (int i = 0; i < historyTable.getItems().size(); i++) {
                    String[] r = historyTable.getItems().get(i);
                    if (r.length >= 10 && today.toString().equals(r[9])) {
                        r[2] = lunchStr;
                        historyTable.getItems().set(i, r);
                        break;
                    }
                }
                historyTable.refresh();
            }
        });

        clockOutBtn.setOnAction(e -> {
            clockOutTime[0] = LocalTime.now();
            final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
            String timeStr = clockOutTime[0].format(FMT12);
            clockOutRecord.setText(timeStr);

            Duration gross = Duration.between(clockInTime[0], clockOutTime[0]);
            long actualLunchMin = (lunchStartTime[0] != null && lunchEndTime[0] != null)
                ? Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes() : 0L;
            long effectiveLunchMin = Math.max(actualLunchMin, STD_LUNCH_MIN);
            Duration net = gross.minusMinutes(effectiveLunchMin);
            if (net.isNegative()) net = Duration.ZERO;

            long   netH     = net.toHours();
            long   netM     = net.toMinutesPart();
            double netHours = netH + netM / 60.0;
            double otHours  = Math.max(0.0, netHours - 8.0);

            boolean isLate = clockInTime[0].isAfter(STD_START);
            boolean isOT   = otHours > 0.001;
            String lateStr = "--";
            if (isLate) {
                Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                lateStr = String.format("%02d:%02d:%02d",
                    lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
            }

            String status;
            if      (isLate && isOT) status = "Late + Overtime";
            else if (isLate)         status = "Late";
            else if (isOT)           status = "Overtime";
            else                     status = "Complete";

            statusLabel.setText("Status: " + status);
            statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : isOT ? "#0ea5e9" : "#16a34a"));

            clockOutBtn.setDisable(true);
            lunchBtn.setDisable(true);
            timeline.stop();

            Duration ob      = overbreakDuration[0];
            LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
            db.saveAttendanceRecord(empId, today,
                clockInTime[0], clockOutTime[0], lunchStartTime[0], lunchEndTime[0], obTime);

            addTransactionToHistory("Clocked Out");

            for (int i = 0; i < historyTable.getItems().size(); i++) {
                String[] r = historyTable.getItems().get(i);
                if (r.length >= 10 && today.toString().equals(r[9])) {
                    String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                    String inTime    = clockInTime[0].format(FMT12);
                    String outTime   = clockOutTime[0].format(FMT12);
                    String lunchStr  = actualLunchMin > 0
                        ? String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60) : "--";
                    String netStr    = String.format("%02d:%02d", netH, netM);
                    String otStr     = otHours > 0.001 ? String.format("%.2f", otHours) : "--";
                    String obStr     = ob.toMinutes() > 0
                        ? String.format("%02d:%02d:%02d", ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()) : "--";
                    historyTable.getItems().set(i, new String[]{
                        todayDisp, inTime, lunchStr, outTime, netStr, otStr, lateStr, obStr, status, today.toString()
                    });
                    break;
                }
            }
            historyTable.refresh();

            StringBuilder msg = new StringBuilder();
            msg.append("Clocked out at ").append(timeStr).append("\n\n");
            msg.append("Net Working Hours: ").append(String.format("%02d:%02d", netH, netM)).append("\n");
            msg.append("Status: ").append(status).append("\n");
            if (otHours > 0.001) msg.append(String.format("Overtime: %.2f hrs\n", otHours));
            if (ob.toMinutes() > 0)
                msg.append(String.format("Overbreak Deducted: %02d:%02d:%02d",
                    ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
            showAlert("Clock Out", msg.toString());
        });

        historyTable.setOnMouseClicked(mouseEvent -> {
            if (mouseEvent.getClickCount() != 2) return;
            String[] sel = historyTable.getSelectionModel().getSelectedItem();
            if (sel == null || sel.length < 10) return;
            String rowStatus = sel[8];
            boolean needsNote = rowStatus.contains("Late")
                || rowStatus.contains("Overtime") || rowStatus.contains("OT")
                || rowStatus.contains("Overbreak");
            if (!needsNote) return;
            try {
                LocalDate noteDate = LocalDate.parse(sel[9]);
                showAttendanceNoteDialog(empId, noteDate, rowStatus, sel[0]);
            } catch (Exception ex) { }
        });

        layout.getChildren().addAll(
            titleLabel, dateTimeLabel, separator,
            statusLabel, durationLabel, lunchTimerLabel, overbreakLabel,
            buttonContainer, recordBox,
            historyTitle, historyTable);

        return layout;
    }

    /**
     * My Attendance view — full timecard with real DB data, date range filter, and Export PDF.
     * Embedded in tab, so no back button needed.
     */
    private VBox createEmployeeMyAttendanceView() {
        String empId = String.valueOf(currentUser.getEmployeeId());

        VBox page = new VBox(16);
        page.setPadding(new Insets(25));
        page.setStyle("-fx-background-color: #f8fafc;");
        page.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // ── Header ──────────────────────────────────────────────
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label titleLbl = new Label("MY TIMECARD");
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLbl.setTextFill(Color.web("#008080"));

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        headerRow.getChildren().addAll(titleLbl, hSpacer);

        // ── Filter row ────────────────────────────────────────
        HBox filterRow = new HBox(12);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(12));
        filterRow.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 8;");

        Label fromLbl = new Label("From:");
        fromLbl.setFont(Font.font("Segoe UI", 12));
        javafx.scene.control.DatePicker fromPicker = new javafx.scene.control.DatePicker(LocalDate.now().withDayOfMonth(1));
        fromPicker.setPrefWidth(140);

        Label toLbl = new Label("To:");
        toLbl.setFont(Font.font("Segoe UI", 12));
        javafx.scene.control.DatePicker toPicker = new javafx.scene.control.DatePicker(LocalDate.now());
        toPicker.setPrefWidth(140);

        Button loadBtn = new Button("Load");
        loadBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 7 18;");

        Button exportBtn = new Button("Export PDF");
        exportBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 7 18;");
        exportBtn.setDisable(true);

        filterRow.getChildren().addAll(fromLbl, fromPicker, toLbl, toPicker, loadBtn, exportBtn);

        // ── Table ───────────────────────────────────────────────
        @SuppressWarnings("unchecked")
        TableView<String[]> tbl = new TableView<>();
        tbl.setStyle("-fx-border-color: #e2e8f0; -fx-border-radius: 8;");
        VBox.setVgrow(tbl, Priority.ALWAYS);
        tbl.setPlaceholder(new Label("Select a date range and click Load."));

        String[] colNames  = {"Date","Day","Time In","Break Out","Break In","Time Out","Total Hours","Remarks"};
        int[]    colWidths = {70,  60,  80,  80,  80,  80,  90,  90};
        int[]    colIdx    = {5,   6,   7,   8,   9,   10,  11,  12};
        for (int i = 0; i < colNames.length; i++) {
            final int fi = colIdx[i];
            TableColumn<String[], String> col = new TableColumn<>(colNames[i]);
            col.setPrefWidth(colWidths[i]);
            col.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(
                data.getValue().length > fi ? data.getValue()[fi] : ""));
            tbl.getColumns().add(col);
        }

        java.util.List<String[]> tableData = new java.util.ArrayList<>();

        loadBtn.setOnAction(ev -> {
            LocalDate s = fromPicker.getValue();
            LocalDate en = toPicker.getValue();
            if (s == null || en == null || s.isAfter(en)) {
                showAlert("Validation", "Select a valid date range.");
                return;
            }
            loadBtn.setDisable(true);
            loadBtn.setText("Loading…");
            new Thread(() -> {
                java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                    .getEmployeeTimecard(empId, s, en);
                javafx.application.Platform.runLater(() -> {
                    tableData.clear();
                    tableData.addAll(rows);
                    tbl.getItems().setAll(rows);
                    exportBtn.setDisable(rows.isEmpty());
                    loadBtn.setDisable(false);
                    loadBtn.setText("Load");
                    if (rows.isEmpty())
                        showAlert("No Data", "No attendance records found for the selected period.");
                });
            }).start();
        });

        exportBtn.setOnAction(ev -> {
            if (tableData.isEmpty()) { showAlert("No Data", "Load attendance records first."); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Save My Timecard");
            fc.setInitialFileName("MyTimecard_" + empId + "_" + LocalDate.now() + ".pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            java.io.File pdfFile = fc.showSaveDialog(stage);
            if (pdfFile == null) return;

            java.util.List<java.util.Map<String, Object>> pdfRows = new java.util.ArrayList<>();
            for (String[] r : tableData) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("empId",        r.length > 0  ? r[0]  : "");
                map.put("employeeName", r.length > 1  ? r[1]  : "");
                map.put("position",     r.length > 2  ? r[2]  : "");
                map.put("department",   r.length > 3  ? r[3]  : "");
                map.put("periodEndDate",r.length > 4  ? r[4]  : "");
                map.put("date",         r.length > 5  ? r[5]  : "");
                map.put("day",          r.length > 6  ? r[6]  : "");
                map.put("timeIn",       r.length > 7  ? r[7]  : "");
                map.put("breakOut",     r.length > 8  ? r[8]  : "");
                map.put("breakIn",      r.length > 9  ? r[9]  : "");
                map.put("timeOut",      r.length > 10 ? r[10] : "");
                map.put("totalHours",   r.length > 11 ? r[11] : "");
                map.put("remarks",      r.length > 12 ? r[12] : "");
                pdfRows.add(map);
            }
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generateAttendanceTimecardPdf(pdfRows, currentUser.getFullName(), pdfFile)) {
                showAlert("PDF Exported", "Timecard saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                showAlert("Export Failed", "Could not generate the timecard PDF.");
            }
        });

        page.getChildren().addAll(headerRow, filterRow, tbl);
        return page;
    }

    /**
     * Create Employee Benefits content panel
     */
    private VBox createEmployeeBenefitsContent() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color: #f0f4f4;");
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        panel.setFillWidth(true);
        
        Label titleLabel = new Label("MY BENEFITS");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        VBox benefitsCard = new VBox(10);
        benefitsCard.setPadding(new Insets(20));
        benefitsCard.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #b2dfdb; -fx-border-width: 1;");
        
        benefitsCard.getChildren().addAll(
            createInfoRow("Health Insurance:", "Active - Maxicare"),
            createInfoRow("Life Insurance:", "Active - ₱500,000 coverage"),
            createInfoRow("HDMF (Pag-IBIG):", "Active - Employee contribution"),
            createInfoRow("SSS:", "Active - Employee contribution"),
            createInfoRow("PhilHealth:", "Active - Employee contribution")
        );
        
        // Spacer to fill remaining space
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        
        panel.getChildren().addAll(titleLabel, benefitsCard, spacer);
        return panel;
    }
    
    /**
     * Get employee-specific modules
     */
    private List<ModuleCard> getEmployeeModules() {
        List<ModuleCard> modules = new ArrayList<>();
        modules.add(new ModuleCard(AppIcons.PROFILE,    "My Profile",  "View personal info", "View and manage your personal information and contact details", Color.rgb(52, 152, 219)));
        modules.add(new ModuleCard(AppIcons.DOCUMENT,   "My Payslips", "View payslips",      "Access your salary payslips and payment history",             Color.rgb(46, 204, 113)));
        modules.add(new ModuleCard(AppIcons.LEAVE,      "Leave",       "Request leave",      "Submit leave requests and view leave balance",                 Color.rgb(241, 196, 15)));
        modules.add(new ModuleCard(AppIcons.ATTENDANCE, "Attendance",  "Clock In/Out & Timecard", "Clock in/out and view attendance history with export", Color.rgb(155, 89, 182)));
        modules.add(new ModuleCard(AppIcons.SECURITY,   "Password Management", "Change password",  "Manage your account password and security settings",              Color.rgb(231, 76, 60)));
        modules.add(new ModuleCard(AppIcons.HELP,       "Help & Support", "IT tickets & HR concerns", "Submit IT support tickets or report a grievance, concern, or recognition", Color.rgb(149, 165, 166)));
        return modules;
    }
    
    /**
     * Create modern module card for employee dashboard
     */
    private VBox createModernModuleCard(ModuleCard module) {
        // Larger card size proportional to frame
        VBox card = new VBox(10);
        card.setPadding(new Insets(22));
        card.setSpacing(10);
        card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10;");
        card.setPrefSize(240, 155);
        card.setMaxSize(240, 155);
        card.setAlignment(Pos.CENTER);
        
        // Icon loaded from resource file
        ImageView iconView = module.getIcon().toImageView(32);

        // Title - larger font
        Label titleLabel = new Label(module.getTitle());
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLabel.setTextFill(Color.rgb(30, 41, 59));
        titleLabel.setAlignment(Pos.CENTER);

        // Description - larger font
        Label descLabel = new Label(module.getDescription());
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.rgb(100, 116, 139));
        descLabel.setWrapText(false);
        descLabel.setMaxWidth(180);
        descLabel.setAlignment(Pos.CENTER);

        card.getChildren().addAll(iconView, titleLabel, descLabel);
        
        // Hover effect - teal theme
        card.setOnMouseEntered(e -> {
            card.setStyle("-fx-background-color: #e0f2f1; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-color: #008080; -fx-border-width: 1; -fx-border-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,128,128,0.25), 12, 0, 0, 4);");
        });
        
        card.setOnMouseExited(e -> {
            card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-cursor: hand; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10;");
        });
        
        // Click handler - implement business logic
        card.setOnMouseClicked(e -> {
            handleModuleClick(module.getTitle());
        });
        
        return card;
    }
    
    // Recent history storage
    private List<String[]> recentHistory = new ArrayList<>();
    private VBox currentHistoryPanel = null; // Reference to current history panel

    /**
     * Add transaction to recent history
     */
    protected void addTransactionToHistory(String moduleTitle) {
        LocalDateTime now = LocalDateTime.now();
        String time = now.format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"));
        String description = getTransactionDescription(moduleTitle);
        String color = getTransactionColor(moduleTitle);

        // Add to in-memory history (keep only last 10 items)
        recentHistory.add(0, new String[]{time, description, color});
        if (recentHistory.size() > 10) {
            recentHistory.remove(recentHistory.size() - 1);
        }

        // Persist to system_audit_log in background (non-blocking)
        String empId   = currentUser.getUsername();
        String empName = currentUser.getFullName();
        new Thread(() ->
            com.motorph.payroll.service.DashboardDataService.logAuditEntry(empId, empName, description),
        "audit-log-writer").start();

        // Refresh the recent history panel immediately
        refreshRecentHistoryPanel();
    }

    /**
     * Get transaction description based on module
     */
    private String getTransactionDescription(String moduleTitle) {
        switch (moduleTitle) {
            case "My Profile":
                return "Viewed personal profile";
            case "My Payslips":
                return "Accessed payslips";
            case "Payslip History Accessed":
                return "Accessed payslip history";
            case "Latest Payslip Viewed":
                return "Viewed latest payslip";
            case "Leave":
                return "Viewed leave management";
            case "Leave Request Submitted":
                return "Submitted leave request";
            case "Attendance":
                return "Checked attendance records";
            case "Clocked In":
                return "Clocked in for work";
            case "Clocked Out":
                return "Clocked out from work";
            case "Profile Edit Started":
                return "Started editing profile";
            case "Profile Changes Saved":
                return "Saved profile changes";
            case "Profile Edit Cancelled":
                return "Cancelled profile editing";
            case "Password Settings Accessed":
                return "Accessed password settings";
            case "Password Changed":
                return "Changed password";
            case "Password Change Cancelled":
                return "Cancelled password change";
            case "Help Resources Viewed":
                return "Viewed help resources";
            case "Help":
                return "Opened help section";
            case "Leave Balance Details Viewed":
                return "Viewed leave balance details";
            case "Leave Status Viewed":
                return "Viewed leave status";
            default:
                return "Accessed " + moduleTitle;
        }
    }

    /**
     * Get transaction color based on module
     */
    protected String getTransactionColor(String moduleTitle) {
        switch (moduleTitle) {
            case "My Profile":
                return "#3b82f6"; // Blue
            case "My Payslips":
                return "#22c55e"; // Green
            case "Payslip History Accessed":
                return "#22c55e"; // Green
            case "Latest Payslip Viewed":
                return "#22c55e"; // Green
            case "Leave":
                return "#f59e0b"; // Amber
            case "Leave Request Submitted":
                return "#ef4444"; // Red
            case "Attendance":
                return "#8b5cf6"; // Purple
            case "Clocked In":
                return "#22c55e"; // Green
            case "Clocked Out":
                return "#ef4444"; // Red
            case "Profile Edit Started":
                return "#f59e0b"; // Amber
            case "Profile Changes Saved":
                return "#22c55e"; // Green
            case "Profile Edit Cancelled":
                return "#64748b"; // Gray
            case "Password Settings Accessed":
                return "#ef4444"; // Red
            case "Password Changed":
                return "#22c55e"; // Green
            case "Password Change Cancelled":
                return "#64748b"; // Gray
            case "Help Resources Viewed":
                return "#64748b"; // Gray
            case "Help":
                return "#64748b"; // Gray
            case "Leave Balance Details Viewed":
                return "#22c55e"; // Green
            case "Leave Status Viewed":
                return "#d97706"; // Amber
            default:
                return "#64748b"; // Gray
        }
    }

    /**
     * Refresh recent history panel - reloads from database for current employee
     */
    private void refreshRecentHistoryPanel() {
        if (currentHistoryPanel != null) {
            javafx.scene.Node historyItemsNode = currentHistoryPanel.lookup("#historyItemsContainer");
            if (historyItemsNode instanceof VBox) {
                VBox historyItems = (VBox) historyItemsNode;
                loadHistoryFromDatabase(historyItems);
            }
        }
    }

    /**
     * Handle module card click - implement business logic
     */
    private void handleModuleClick(String moduleTitle) {
        // Add to recent history
        addTransactionToHistory(moduleTitle);

        switch (moduleTitle) {
            // Employee modules
            case "My Profile":
                showProfilePopup();
                break;
            case "My Payslips":
                // Track payslip access
                addTransactionToHistory("Payslip History Accessed");
                openPayslipView();
                break;
            case "Leave":
                // Show leave history with option to request new leave
                showLeaveStatusHistory();
                break;
            case "Attendance":
                navigateInCurrentTab(createCombinedAttendanceView());
                break;
            case "Password Management":
                // Track password management access
                addTransactionToHistory("Password Settings Accessed");
                showPasswordManagementDialog();
                break;
            case "Help & Support":
                addTransactionToHistory("Help Resources Viewed");
                navigateInCurrentTab(createEmployeeHelpView());
                break;
            default:
                showAlert("Module", "Opening " + moduleTitle + " module...");
                break;
        }
    }
    
    // Embedded content creators

    private Node createEmbeddedProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/motorph/payroll/javafx/view/EmployeeProfile.fxml"));
            Parent root = loader.load();
            EmployeeProfileController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            if (root instanceof Region) ((Region) root).setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            return root;
        } catch (Exception e) {
            showAlert("Error", "Could not load Profile: " + e.getMessage());
            return new Label("Profile unavailable");
        }
    }

    private Node createEmbeddedPayslip() {
        try {
            employeePayslipView = new PayslipView();
            employeePayslipView.setEmployeeId(currentUser.getUsername());
            
            // Refresh payslip data to ensure latest is shown
            employeePayslipView.refreshPayslipData();
            
            Node content = employeePayslipView.createContent();
            if (content instanceof Region) ((Region) content).setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            return content;
        } catch (Exception e) {
            showAlert("Error", "Could not load Payslips: " + e.getMessage());
            return new Label("Payslips unavailable");
        }
    }

    // Employee Leave Management page
    /**
     * Main leave page shown when the "Leave" sidebar button is clicked.
     * Shows leave balance stats, leave history with attachment + cancel, and Apply button.
     */
    private Node createEmployeeLeaveManagementPage() {
        
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        

        // Header
        Label pageTitle = new Label("My Leave Management");
        pageTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pageTitle.setTextFill(Color.web("#1e293b"));
        Button applyLeaveBtn = new Button("+ Apply for Leave");
        applyLeaveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 22; -fx-background-radius: 6;");
        applyLeaveBtn.setOnMouseEntered(e -> applyLeaveBtn.setStyle("-fx-background-color: #15803d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 22; -fx-background-radius: 6;"));
        applyLeaveBtn.setOnMouseExited(e -> applyLeaveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 22; -fx-background-radius: 6;"));
        applyLeaveBtn.setOnAction(e -> {
            employeeContentArea.getChildren().setAll(createEmbeddedLeave());
        });
        Region titleSpacer = new Region();
        HBox.setHgrow(titleSpacer, Priority.ALWAYS);
        HBox headerRow = new HBox(15, pageTitle, titleSpacer, applyLeaveBtn);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        // Balance stats - get real data from database
        double[] leaveBalances = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveBalance(currentUser.getEmployeeId());
        HBox statsRow = new HBox(15);
        statsRow.getChildren().addAll(
            createSummaryCard("Sick Leave",      String.format("%.0f days", leaveBalances[0]), AppIcons.LEAVE, "#008080"),
            createSummaryCard("Vacation Leave",  String.format("%.0f days", leaveBalances[1]), AppIcons.LEAVE, "#008080"),
            createSummaryCard("Emergency Leave", String.format("%.0f days", leaveBalances[2]), AppIcons.LEAVE, "#008080")
        );

        // History table
        Label histTitle = new Label("Leave Request History");
        histTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        histTitle.setTextFill(Color.web("#374151"));

        TableView<String[]> tbl = new TableView<>();
        tbl.setPrefHeight(360);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setPlaceholder(new Label("No leave requests yet. Click '+ Apply for Leave' to submit one."));
        VBox.setVgrow(tbl, Priority.ALWAYS);

        // row: [0]request_id [1]type [2]start [3]end [4]days [5]reason [6]attachment [7]status [8]submitted
        String[][] empColDefs = {{"Type","1"},{"Start","2"},{"End","3"},{"Days","4"},{"Attachment","6"},{"Status","7"},{"Submitted","8"}};
        int[] empColW = {115, 90, 90, 50, 130, 100, 145};
        for (int i = 0; i < empColDefs.length; i++) {
            final int idx2 = Integer.parseInt(empColDefs[i][1]);
            TableColumn<String[], String> c2 = new TableColumn<>(empColDefs[i][0]);
            c2.setPrefWidth(empColW[i]);
            c2.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[idx2]));
            if ("Status".equals(empColDefs[i][0])) {
                c2.setCellFactory(col2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item);
                        if (!empty && item != null) {
                            String bg = item.equals("Approved") ? "#dcfce7" : item.equals("Rejected") ? "#fee2e2"
                                      : item.equals("Received") ? "#dbeafe" : item.equals("Cancelled") ? "#f3f4f6" : "#f1f5f9";
                            String fg = item.equals("Approved") ? "#16a34a" : item.equals("Rejected") ? "#dc2626"
                                      : item.equals("Received") ? "#2563eb" : item.equals("Cancelled") ? "#6b7280" : "#475569";
                            setStyle("-fx-background-color:" + bg + ";-fx-text-fill:" + fg + ";-fx-font-weight:bold;-fx-alignment:CENTER;");
                        } else setStyle("");
                    }
                });
            }
            if ("Attachment".equals(empColDefs[i][0])) {
                c2.setCellFactory(col2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : (item.equals("\u2014") || item.equals("—") ? "—" : "\uD83D\uDCCE " + item));
                        setStyle(empty || item == null || item.equals("—") || item.equals("\u2014") ? "-fx-text-fill:#94a3b8;" : "-fx-text-fill:#0ea5e9;");
                    }
                });
            }
            tbl.getColumns().add(c2);
        }

        // Cancel-Leave action column
        TableColumn<String[], Void> actionCol = new TableColumn<>("Action");
        actionCol.setPrefWidth(115);
        actionCol.setCellFactory(col2 -> new javafx.scene.control.TableCell<String[], Void>() {
            private final Button cancelLeaveBtn = new Button("Cancel Leave");
            {
                cancelLeaveBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 4 10; -fx-background-radius: 4; -fx-cursor: hand;");
                cancelLeaveBtn.setOnAction(ev2 -> {
                    if (getIndex() < 0 || getIndex() >= getTableView().getItems().size()) return;
                    String[] row = getTableView().getItems().get(getIndex());
                    String st2 = row[7];
                    LocalDate sd2;
                    try { sd2 = LocalDate.parse(row[2]); } catch (Exception ex2) { sd2 = LocalDate.now().plusDays(100); }
                    boolean allowed = st2.equals("Sent") || st2.equals("Received")
                        || (st2.equals("Approved") && LocalDate.now().isBefore(sd2.minusDays(3)));
                    if (!allowed) {
                        String errMsg = st2.equals("Approved")
                            ? "Approved leave can only be cancelled more than 3 days before the start date (" + row[2] + ")."
                            : "This leave cannot be cancelled (status: " + st2 + ").";
                        showAlert("Cannot Cancel", errMsg);
                        return;
                    }
                    Alert ca = new Alert(Alert.AlertType.CONFIRMATION);
                    ca.setTitle("Cancel Leave Request");
                    ca.setHeaderText("Cancel this leave request?");
                    ca.setContentText("Type: " + row[1] + "\nDate: " + row[2] + " to " + row[3] + "\n\nThis action cannot be undone.");
                    ca.showAndWait().ifPresent(resp2 -> {
                        if (resp2 == ButtonType.OK) {
                            try {
                                com.motorph.payroll.model.ApprovalResult result =
                                    LeaveManagementService.getInstance().cancelLeave(
                                        Long.parseLong(row[0]), currentUser.getFullName());
                                if (result.isSuccess()) {
                                    refreshLeaveBalanceDisplay();
                                    refreshLeaveStatusDisplay();
                                    showAlert("Cancelled", "Your leave request has been cancelled.");
                                    employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
                                } else {
                                    showAlert("Error", "Cancellation failed: " + result.getMessage());
                                }
                            } catch (Exception ex3) {
                                showAlert("Error", "Cancellation failed: " + ex3.getMessage());
                            }
                        }
                    });
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null); return;
                }
                String[] row = getTableView().getItems().get(getIndex());
                String st2 = row[7];
                LocalDate sd2;
                try { sd2 = LocalDate.parse(row[2]); } catch (Exception ex2) { sd2 = LocalDate.now().plusDays(100); }
                boolean canCancel = st2.equals("Sent") || st2.equals("Received")
                    || (st2.equals("Approved") && LocalDate.now().isBefore(sd2.minusDays(3)));
                cancelLeaveBtn.setDisable(!canCancel);
                cancelLeaveBtn.setOpacity(canCancel ? 1.0 : 0.35);
                setGraphic(cancelLeaveBtn);
            }
        });
        tbl.getColumns().add(actionCol);

        // Load history
        try {
            java.util.List<String[]> rows =
                com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveHistory(currentUser.getUsername());
            tbl.getItems().addAll(rows);
            if (rows.isEmpty()) {
                tbl.setPlaceholder(new Label("No leave requests found. Click '+ Apply for Leave' to submit one."));
            }
        } catch (Exception ex2) {
            System.err.println("Error loading leave history: " + ex2.getMessage());
            tbl.setPlaceholder(new Label("Error loading history: " + ex2.getMessage()));
        }

        layout.getChildren().addAll(headerRow, statsRow, new Separator(), histTitle, tbl);
        
        ScrollPane spLeave = new ScrollPane(layout);
        spLeave.setFitToWidth(true);
        spLeave.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        spLeave.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        
        return spLeave;
    }

    /**
     * Leave application form. Cancel/submit both return to the Leave Management page.
     */
    private Node createEmbeddedLeave() {
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Button backToLeave = new Button("← Back to Leave Management");
        backToLeave.setStyle("-fx-background-color: transparent; -fx-text-fill: #008080; -fx-font-weight: bold; -fx-padding: 0; -fx-cursor: hand;");
        backToLeave.setOnAction(ev -> {
            employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
        });

        Label titleLabel = new Label("Submit Leave Request");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        Label employeeInfo = new Label("Employee: " + currentUser.getFullName() + " (ID: " + currentUser.getUsername() + ")");
        employeeInfo.setFont(Font.font("Segoe UI", 13));
        employeeInfo.setTextFill(Color.web("#6c757d"));

        Label typeLabel = new Label("Leave Type:");
        typeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        ComboBox<String> leaveTypeCombo = new ComboBox<>();
        leaveTypeCombo.getItems().addAll("Sick Leave", "Vacation Leave", "Emergency Leave", "Maternity Leave", "Paternity Leave", "Personal Leave");
        leaveTypeCombo.setPromptText("Select leave type");
        leaveTypeCombo.setPrefWidth(300);
        final LeaveBalanceData leaveBalance1 = getCurrentEmployeeLeaveBalance();
        leaveTypeCombo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if ("Emergency Leave".equals(newVal) || "Maternity Leave".equals(newVal)
                    || "Paternity Leave".equals(newVal) || "Personal Leave".equals(newVal)) {
                showAlert("Not Available", "Additional leave not implemented yet. This is for AOOP.");
                leaveTypeCombo.getSelectionModel().clearSelection();
            } else if ("Sick Leave".equals(newVal) && leaveBalance1.sickLeave <= 0) {
                showAlert("No Balance", "You have zero remaining sick leave balance.");
                leaveTypeCombo.getSelectionModel().clearSelection();
            } else if ("Vacation Leave".equals(newVal) && leaveBalance1.vacationLeave <= 0) {
                showAlert("No Balance", "You have zero remaining vacation leave balance.");
                leaveTypeCombo.getSelectionModel().clearSelection();
            }
        });

        Label startDateLabel = new Label("Start Date:");
        startDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        TextField startDatePicker = new TextField();
        startDatePicker.setEditable(false);
        startDatePicker.setPromptText("MM/DD/YYYY");
        startDatePicker.setPrefWidth(255);
        Button startCalBtn1 = new Button("", AppIcons.CALENDAR.toImageView(16));
        startCalBtn1.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        startCalBtn1.setOnAction(e -> showCustomDatePicker(startDatePicker, startCalBtn1.getScene().getWindow()));
        HBox startDateBox = new HBox(5, startDatePicker, startCalBtn1);

        Label endDateLabel = new Label("End Date:");
        endDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        TextField endDatePicker = new TextField();
        endDatePicker.setEditable(false);
        endDatePicker.setPromptText("MM/DD/YYYY");
        endDatePicker.setPrefWidth(255);
        Button endCalBtn1 = new Button("", AppIcons.CALENDAR.toImageView(16));
        endCalBtn1.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        endCalBtn1.setOnAction(e -> showCustomDatePicker(endDatePicker, endCalBtn1.getScene().getWindow()));
        HBox endDateBox = new HBox(5, endDatePicker, endCalBtn1);

        Label reasonLabel = new Label("Reason for Leave:");
        reasonLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        TextArea reasonTextArea = new TextArea();
        reasonTextArea.setPromptText("Please provide details about your leave request...");
        reasonTextArea.setPrefRowCount(4);
        reasonTextArea.setPrefWidth(300);
        reasonTextArea.setWrapText(true);

        Label uploadLabel = new Label("Supporting Documents (Optional):");
        uploadLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        Label selectedFileLabel = new Label("No file selected");
        selectedFileLabel.setFont(Font.font("Segoe UI", 12));
        selectedFileLabel.setTextFill(Color.web("#6c757d"));
        selectedFileLabel.setWrapText(true);
        selectedFileLabel.setMaxWidth(300);
        final File[] selectedFile = new File[1];
        Button uploadBtn = new Button("Attach File", AppIcons.PAPERCLIP.toImageView(16));
        uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;");
        uploadBtn.setOnMouseEntered(ev -> uploadBtn.setStyle("-fx-background-color: #138496; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
        uploadBtn.setOnMouseExited(ev -> uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
        uploadBtn.setOnAction(ev -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Supporting Document");
            fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
            );
            File file = fc.showOpenDialog(stage);
            if (file != null) { selectedFile[0] = file; selectedFileLabel.setText(file.getName()); selectedFileLabel.setTextFill(Color.web("#28a745")); }
        });
        HBox uploadBox = new HBox(10);
        uploadBox.setAlignment(Pos.CENTER_LEFT);
        uploadBox.getChildren().addAll(uploadBtn, selectedFileLabel);

        Button submitBtn = new Button("Submit Request");
        submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
        submitBtn.setOnMouseEntered(ev -> submitBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
        submitBtn.setOnMouseExited(ev -> submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
        cancelBtn.setOnMouseEntered(ev -> cancelBtn.setStyle("-fx-background-color: #5a6268; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
        cancelBtn.setOnMouseExited(ev -> cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

        submitBtn.setOnAction(ev -> {
            String leaveType = leaveTypeCombo.getSelectionModel().getSelectedItem();
            LocalDate startDate = parseDateField(startDatePicker);
            LocalDate endDate = parseDateField(endDatePicker);
            String reason = reasonTextArea.getText().trim();
            if (leaveType == null) { showAlert("Validation Error", "Please select a leave type."); return; }
            if (startDate == null || endDate == null) { showAlert("Validation Error", "Please select both start and end dates."); return; }
            if (endDate.isBefore(startDate)) { showAlert("Validation Error", "End date cannot be before start date."); return; }
            if (reason.isEmpty()) { showAlert("Validation Error", "Please provide a reason for your leave request."); return; }
            long daysRequested = calculateBusinessDays(startDate, endDate);
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Leave Request");
            confirm.setHeaderText("Submit Leave Request?");
            String fileAttachment = selectedFile[0] != null ? "\nAttached: " + selectedFile[0].getName() : "";
            confirm.setContentText(String.format("Leave Type: %s\nDuration: %d day(s)\nFrom: %s\nTo: %s%s\n\nProceed with submission?",
                leaveType, daysRequested, startDate, endDate, fileAttachment));
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    LeaveType leaveTypeEnum =
                        LeaveType.fromDisplayName(leaveType);
                    com.motorph.payroll.model.LeaveRequestResult result =
                        com.motorph.payroll.service.LeaveManagementService.getInstance().applyForLeave(
                            currentUser.getUsername(), currentUser.getFullName(),
                            leaveTypeEnum, startDate, endDate,
                            (double) daysRequested, reason,
                            selectedFile[0] != null ? selectedFile[0].getName() : null
                        );
                    if (!result.isSuccess()) {
                        showAlert("Error", result.getMessage());
                        return;
                    }
                    showAlert("Success", String.format("Leave request submitted!\n\nType: %s\nDays: %d\nFrom: %s\nTo: %s\n\nStatus: Sent — awaiting HR review.",
                        leaveType, daysRequested, startDate, endDate));
                    
                    // Immediately update the Leave Status stats card to "Sent"
                    refreshLeaveStatusDisplay();

                    this.employeeDashboardPanel = createEmployeeCardDashboard();
                    this.employeeDashboardPanel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                    employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
                }
            });
        });
        cancelBtn.setOnAction(ev -> {
            employeeContentArea.getChildren().setAll(createEmployeeLeaveManagementPage());
        });
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setPadding(new Insets(10, 0, 0, 0));
        buttonBox.getChildren().addAll(cancelBtn, submitBtn);
        layout.getChildren().addAll(backToLeave, titleLabel, employeeInfo, new Separator(),
            typeLabel, leaveTypeCombo, startDateLabel, startDateBox,
            endDateLabel, endDateBox, reasonLabel, reasonTextArea,
            uploadLabel, uploadBox, buttonBox);
        ScrollPane sp = new ScrollPane(layout);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return sp;
    }

    private Node createEmbeddedAttendance() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Label titleLabel = new Label("Attendance Management");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#2c3e50"));

        Label employeeLabel = new Label("Employee: " + currentUser.getFullName() + " (ID: " + currentUser.getUsername() + ")");
        employeeLabel.setFont(Font.font("Segoe UI", 14));
        employeeLabel.setTextFill(Color.web("#6c757d"));

        Label dateTimeLabel = new Label();
        dateTimeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        dateTimeLabel.setTextFill(Color.web("#008080"));

        Label statusLabel = new Label("Status: Not Clocked In");
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        statusLabel.setTextFill(Color.web("#dc3545"));

        Button clockInBtn = new Button("Clock In");
        clockInBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;");
        clockInBtn.setOnMouseEntered(ev -> clockInBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));
        clockInBtn.setOnMouseExited(ev -> clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));

        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;");
        clockOutBtn.setOnMouseEntered(ev -> clockOutBtn.setStyle("-fx-background-color: #c82333; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));
        clockOutBtn.setOnMouseExited(ev -> clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 15 40; -fx-border-radius: 8; -fx-background-radius: 8;"));
        clockOutBtn.setDisable(true);

        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20));
        buttonBox.getChildren().addAll(clockInBtn, clockOutBtn);

        Label clockInRecord = new Label("Clock In: --");
        clockInRecord.setFont(Font.font("Segoe UI", 14));
        clockInRecord.setTextFill(Color.web("#28a745"));

        Label clockOutRecord = new Label("Clock Out: --");
        clockOutRecord.setFont(Font.font("Segoe UI", 14));
        clockOutRecord.setTextFill(Color.web("#dc3545"));

        Label durationRecord = new Label("Duration: --");
        durationRecord.setFont(Font.font("Segoe UI", 14));
        durationRecord.setTextFill(Color.web("#007bff"));

        VBox recordBox = new VBox(10);
        recordBox.setPadding(new Insets(15));
        recordBox.setStyle("-fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
        recordBox.setMaxWidth(500);
        Label recordTitle = new Label("Today's Attendance Record");
        recordTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        recordTitle.setTextFill(Color.web("#2c3e50"));
        recordBox.getChildren().addAll(recordTitle, clockInRecord, clockOutRecord, durationRecord);

        final LocalDateTime[] clockInTime = new LocalDateTime[1];
        final LocalDateTime[] clockOutTime = new LocalDateTime[1];

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), ev -> {
                dateTimeLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy - hh:mm:ss a")));
                if (clockInTime[0] != null && clockOutTime[0] == null) {
                    long h = ChronoUnit.HOURS.between(clockInTime[0], LocalDateTime.now());
                    long m = ChronoUnit.MINUTES.between(clockInTime[0], LocalDateTime.now()) % 60;
                    long s = ChronoUnit.SECONDS.between(clockInTime[0], LocalDateTime.now()) % 60;
                    durationRecord.setText(String.format("Duration: %02d:%02d:%02d", h, m, s));
                }
            })
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();

        clockInBtn.setOnAction(ev -> {
            clockInTime[0] = LocalDateTime.now();
            String timeStr = clockInTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
            clockInRecord.setText("Clock In: " + timeStr);
            statusLabel.setText("Status: Clocked In");
            statusLabel.setTextFill(Color.web("#28a745"));
            clockInBtn.setDisable(true);
            clockOutBtn.setDisable(false);
            showAlert("Clock In", "You have successfully clocked in at " + timeStr);
            timeline.stop();
            showFloatingClock(clockInTime);
        });

        clockOutBtn.setOnAction(ev -> {
            clockOutTime[0] = LocalDateTime.now();
            String timeStr = clockOutTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
            clockOutRecord.setText("Clock Out: " + timeStr);
            statusLabel.setText("Status: Clocked Out");
            statusLabel.setTextFill(Color.web("#dc3545"));
            clockOutBtn.setDisable(true);
            long h = ChronoUnit.HOURS.between(clockInTime[0], clockOutTime[0]);
            long m = ChronoUnit.MINUTES.between(clockInTime[0], clockOutTime[0]) % 60;
            durationRecord.setText(String.format("Duration: %02d:%02d", h, m));
            showAlert("Clock Out", "Clocked out at " + timeStr + "\nTotal Duration: " + String.format("%02d:%02d", h, m));
        });

        layout.getChildren().addAll(titleLabel, employeeLabel, new Separator(),
            dateTimeLabel, statusLabel, buttonBox, recordBox);
        return layout;
    }

    private Node createEmbeddedBenefits() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Label titleLabel = new Label("My Benefits");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));

        VBox benefitsCard = new VBox(12);
        benefitsCard.setPadding(new Insets(20));
        benefitsCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #b2dfdb; -fx-border-width: 1; -fx-border-radius: 8;");
        benefitsCard.setMaxWidth(600);

        String[][] benefits = {
            {"Rice Subsidy", "₱1,500 / month"},
            {"Clothing Allowance", "₱1,000 / month"},
            {"Phone Allowance", "₱1,000 / month"},
            {"Health Insurance", "Active"},
            {"Pag-IBIG (HDMF)", "Active"},
            {"PhilHealth", "Active"},
            {"SSS", "Active"}
        };

        for (String[] b : benefits) {
            HBox row = new HBox();
            row.setAlignment(Pos.CENTER_LEFT);
            Label nameLabel = new Label(b[0]);
            nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            nameLabel.setTextFill(Color.web("#374151"));
            nameLabel.setPrefWidth(200);
            Label valueLabel = new Label(b[1]);
            valueLabel.setFont(Font.font("Segoe UI", 14));
            valueLabel.setTextFill(Color.web("#008080"));
            row.getChildren().addAll(nameLabel, valueLabel);
            benefitsCard.getChildren().add(row);
        }

        layout.getChildren().addAll(titleLabel, benefitsCard);
        return layout;
    }

    // Legacy stage-based openers (kept as fallback)

    /**
     * Open Employee Profile module
     */
    private void openEmployeeProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/motorph/payroll/javafx/view/EmployeeProfile.fxml"));
            Parent root = loader.load();
            
            EmployeeProfileController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            
            Stage profileStage = new Stage();
            profileStage.setTitle("My Profile - MotorPH");
            profileStage.setScene(new Scene(root, 1000, 700));
            profileStage.setResizable(false);
            profileStage.centerOnScreen();
            profileStage.show();
        } catch (Exception e) {
            showAlert("Error", "Could not open Profile: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Get Latest Payslip Information using PayslipService
     */
    private String[] getLatestPayslipInfo() {
        try {
            PayslipService payslipService = new PayslipServiceImpl();
            List<Map<String, Object>> payslips = payslipService.getEmployeePayslips(currentUser.getUsername());
            
            if (payslips != null && !payslips.isEmpty()) {
                // Get the latest payslip (first in list)
                Map<String, Object> latestPayslip = payslips.get(0);
                
                // Format the display using period dates - maintain original format
                Object startDateObj = latestPayslip.get("periodStartDate");
                
                if (startDateObj instanceof java.sql.Date) {
                    java.sql.Date startDate = (java.sql.Date) startDateObj;
                    
                    // Format like original hardcoded version: "Jan 2025"
                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
                    String display = startDate.toLocalDate().format(fmt);
                    String status = "Available";
                    
                    return new String[]{display, status};
                } else {
                    return new String[]{"Invalid Date", "Error"};
                }
            } else {
                return new String[]{"No Payslip", "Not Generated"};
            }
            
        } catch (Exception e) {
            System.err.println("Error fetching latest payslip info: " + e.getMessage());
            return new String[]{"Error", "N/A"};
        }
    }

    /**
     * Returns [statusText, colorHex] for the current employee's latest leave request.
     * Status flow: Sent → Received → Approved / Rejected
     */
    private String[] getLatestLeaveStatusInfo() {
        return com.motorph.payroll.service.DashboardDataService.getLatestLeaveStatus(currentUser.getUsername());
    }

    /**
     * Show employee's full leave request history as a full-page view with back button.
     * Includes cancel functionality for leaves 3+ days before start date.
     */
    private void showLeaveStatusHistory() {

        VBox layout = new VBox(20);
        layout.setPadding(new Insets(30, 40, 30, 40));
        layout.setStyle("-fx-background-color: #f8fafc;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Header with back button and title
        HBox headerRow = new HBox(20);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        
        final javafx.animation.Timeline[] timerHolder = {null};
        Button backBtn = createStandardBackButton("← Back to Dashboard");
        backBtn.setOnAction(e -> {
            if (timerHolder[0] != null) timerHolder[0].stop();
            navigateBackToEmployeeSelfService();
        });
        
        Region leftSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);
        
        Button requestLeaveBtn = new Button("+ Request Leave");
        requestLeaveBtn.setStyle(
            "-fx-background-color: #16a34a; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 24; " +
            "-fx-background-radius: 6; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(22, 163, 74, 0.3), 4, 0, 0, 2);"
        );
        requestLeaveBtn.setOnMouseEntered(e -> requestLeaveBtn.setStyle(
            "-fx-background-color: #15803d; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 24; " +
            "-fx-background-radius: 6; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(22, 163, 74, 0.4), 6, 0, 0, 2);"
        ));
        requestLeaveBtn.setOnMouseExited(e -> requestLeaveBtn.setStyle(
            "-fx-background-color: #16a34a; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-font-size: 14px; " +
            "-fx-padding: 10 24; " +
            "-fx-background-radius: 6; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(22, 163, 74, 0.3), 4, 0, 0, 2);"
        ));
        requestLeaveBtn.setOnAction(e -> {
            openLeaveRequest();
            // Refresh the page after leave request
            Platform.runLater(() -> showLeaveStatusHistory());
        });
        
        Region rightSpacer = new Region();
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);
        
        Label title = new Label("My Leave Request History");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        title.setTextFill(Color.web("#0f172a"));
        
        headerRow.getChildren().addAll(backBtn, leftSpacer, requestLeaveBtn, rightSpacer, title);

        // Professional table container
        VBox tableContainer = new VBox(10);
        tableContainer.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 10; " +
            "-fx-background-radius: 10; " +
            "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.08), 10, 0, 0, 4);"
        );
        tableContainer.setPadding(new Insets(20));
        
        TableView<String[]> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 8; " +
            "-fx-background-radius: 8; " +
            "-fx-table-cell-border-color: #e2e8f0; " +
            "-fx-focus-color: transparent; " +
            "-fx-faint-focus-color: transparent;"
        );
        tbl.setMinHeight(400);
        tbl.setFixedCellSize(40);
        
        String[][] cols = {
            {"Type", "leave_type"},
            {"Start Date", "start_date"},
            {"End Date", "end_date"},
            {"Days", "days_requested"},
            {"Status", "status"},
            {"Attachment", "attachment"},
            {"Submitted", "submitted_at"},
            {"Actions", "actions"}
        };
        int[] widths = {110, 100, 100, 60, 100, 110, 180, 100};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<String[], String> c = new TableColumn<>(cols[i][0]);
            c.setPrefWidth(widths[i]);
            c.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[idx]));
            
            // Add professional styling to all columns with center alignment for specific columns
            if (cols[i][0].equals("Days") || cols[i][0].equals("Start Date") || 
                cols[i][0].equals("End Date") || cols[i][0].equals("Actions")) {
                c.setStyle("-fx-alignment: CENTER; -fx-padding: 8px;");
            } else {
                c.setStyle("-fx-padding: 8px;");
            }
            
            // Style the Status column with color-coded text only (no background)
            if (cols[i][0].equals("Status")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setStyle("");
                            return;
                        }
                        
                        setText(item);
                        
                        // Color-code the text based on status
                        String textColor = item.equals("Approved") ? "#16a34a" : item.equals("Rejected") ? "#dc2626"
                                         : item.equals("Received") ? "#2563eb" : item.equals("Cancelled") ? "#6b7280" : "#475569";
                        
                        setStyle("-fx-alignment: CENTER; -fx-text-fill: " + textColor + "; -fx-font-weight: bold; -fx-font-size: 12px;");
                    }
                });
            }
            // Style the Attachment column with clickable links or icons
            else if (cols[i][0].equals("Attachment")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setText(null);
                            setGraphic(null);
                            setStyle("");
                            return;
                        }
                        
                        if (item == null || item.equals("None") || item.isEmpty()) {
                            setText("—");
                            setGraphic(null);
                            setStyle("-fx-alignment: CENTER; -fx-text-fill: #cbd5e1; -fx-font-size: 12px;");
                        } else {
                            Label fileLabel = new Label(" " + item, AppIcons.PAPERCLIP.toImageView(12));
                            fileLabel.setFont(Font.font("Segoe UI", 12));
                            fileLabel.setStyle("-fx-text-fill: #3b82f6; -fx-underline: true; -fx-cursor: hand;");
                            fileLabel.setOnMouseClicked(e -> {
                                if (e.getClickCount() == 1) {
                                    showAlert("Attachment", "Attachment: " + item + "\n\nNote: File viewing functionality to be implemented.");
                                }
                            });
                            setText(null);
                            setGraphic(fileLabel);
                            setStyle("-fx-alignment: CENTER;");
                        }
                    }
                });
            }
            // Format Submitted column to show full date and time
            else if (cols[i][0].equals("Submitted")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setStyle("");
                        } else {
                            try {
                                // Parse the timestamp and format it nicely
                                java.sql.Timestamp ts = java.sql.Timestamp.valueOf(item);
                                java.time.format.DateTimeFormatter formatter = 
                                    java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
                                String formatted = ts.toLocalDateTime().format(formatter);
                                setText(formatted);
                                setStyle("-fx-alignment: CENTER; -fx-font-size: 12px;");
                            } catch (Exception e) {
                                setText(item);
                                setStyle("-fx-alignment: CENTER; -fx-font-size: 12px;");
                            }
                        }
                    }
                });
            }
            // Center-align Days column
            else if (cols[i][0].equals("Days")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item);
                        setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-font-size: 12px;");
                    }
                });
            }
            // Center-align Start Date and End Date columns
            else if (cols[i][0].equals("Start Date") || cols[i][0].equals("End Date")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                        } else {
                            try {
                                // Format date nicely
                                LocalDate date = LocalDate.parse(item);
                                java.time.format.DateTimeFormatter formatter = 
                                    java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy");
                                setText(date.format(formatter));
                            } catch (Exception e) {
                                setText(item);
                            }
                        }
                        setStyle("-fx-alignment: CENTER; -fx-font-size: 12px;");
                    }
                });
            }
            // Actions column with Cancel button - centered
            else if (cols[i][0].equals("Actions")) {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    private final Button cancelBtn = new Button("Cancel");
                    
                    {
                        cancelBtn.setStyle(
                            "-fx-background-color: #dc2626; " +
                            "-fx-text-fill: white; " +
                            "-fx-font-size: 11px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-padding: 5 14; " +
                            "-fx-background-radius: 4; " +
                            "-fx-cursor: hand;"
                        );
                        cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle(
                            "-fx-background-color: #b91c1c; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 5 14; -fx-background-radius: 4; -fx-cursor: hand;"
                        ));
                        cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle(
                            "-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 5 14; -fx-background-radius: 4; -fx-cursor: hand;"
                        ));
                    }
                    
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(null);
                        setStyle("-fx-alignment: CENTER;");
                        
                        if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                            setGraphic(null);
                            return;
                        }
                        
                        String[] rowData = getTableRow().getItem();
                        String status = rowData[4]; // Status column
                        String startDateStr = rowData[1]; // Start date column
                        
                        // Show cancel button if status is Sent, Received, or Approved
                        if ((status.equals("Sent") || status.equals("Received") || status.equals("Approved"))) {
                            try {
                                LocalDate startDate = LocalDate.parse(startDateStr);
                                LocalDate today = LocalDate.now();
                                long daysUntilStart = ChronoUnit.DAYS.between(today, startDate);

                                // Enable cancel only if 3 or more days before start date
                                if (daysUntilStart >= 3) {
                                    cancelBtn.setDisable(false);
                                    cancelBtn.setOnAction(e -> {
                                        cancelLeaveRequest(rowData);
                                    });
                                    setGraphic(cancelBtn);
                                } else {
                                    Label disabledLabel = new Label("Non-cancellable");
                                    disabledLabel.setFont(Font.font("Segoe UI", 10));
                                    disabledLabel.setStyle("-fx-text-fill: #94a3b8;");
                                    setGraphic(disabledLabel);
                                }
                            } catch (Exception ex) {
                                setGraphic(null);
                            }
                        } else {
                            // Show appropriate label based on leave request status
                            if (status.equals("Approved")) {
                                Label availedLabel = new Label("Availed");
                                availedLabel.setFont(Font.font("Segoe UI", 11));
                                availedLabel.setStyle("-fx-text-fill: #16a34a; -fx-font-style: italic;");
                                setGraphic(availedLabel);
                            } else if (status.equals("Rejected")) {
                                Label rejectedLabel = new Label("Rejected");
                                rejectedLabel.setFont(Font.font("Segoe UI", 11));
                                rejectedLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                                setGraphic(rejectedLabel);
                            } else if (status.equals("Cancelled")) {
                                Label cancelledLabel = new Label("Self-Cancelled");
                                cancelledLabel.setFont(Font.font("Segoe UI", 11));
                                cancelledLabel.setStyle("-fx-text-fill: #6b7280; -fx-font-style: italic;");
                                setGraphic(cancelledLabel);
                            } else {
                                Label noAction = new Label("—");
                                noAction.setFont(Font.font("Segoe UI", 12));
                                noAction.setStyle("-fx-text-fill: #cbd5e1;");
                                setGraphic(noAction);
                            }
                        }
                    }
                });
            }
            
            tbl.getColumns().add(c);
        }
        // Reloadable data loader (used by initial load + auto-refresh Timeline)
        int empIdResolved;
        try {
            empIdResolved = (int) Long.parseLong(currentUser.getUsername());
        } catch (NumberFormatException ex) {
            Label errorLabel = new Label("Error: Invalid employee ID format.");
            errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 14px;");
            tbl.setPlaceholder(errorLabel);
            empIdResolved = -1;
        }
        final int empId = empIdResolved;

        Runnable loadData = () -> {
            if (empId < 0) return;
            tbl.getItems().clear();
            try {
                // Route through service layer instead of direct SQL
                List<LeaveRequest> leaveHistory =
                    LeaveManagementService.getInstance().getEmployeeLeaveHistory(
                        String.valueOf(empId));
                for (LeaveRequest lr : leaveHistory) {
                    String attachDisplay = (lr.getAttachmentPath() != null && !lr.getAttachmentPath().isEmpty())
                        ? new java.io.File(lr.getAttachmentPath()).getName()
                        : "None";
                    tbl.getItems().add(new String[]{
                        lr.getLeaveType() != null ? lr.getLeaveType().getDisplayName() : "",
                        lr.getStartDate() != null ? lr.getStartDate().toString() : "",
                        lr.getEndDate() != null ? lr.getEndDate().toString() : "",
                        String.valueOf((int) lr.getDaysRequested()),
                        lr.getStatus() != null ? lr.getStatus().getDisplayName() : "",
                        attachDisplay,
                        lr.getSubmittedAt() != null ? lr.getSubmittedAt().toString().replace("T", " ") : "",
                        lr.getRequestId() != null ? String.valueOf(lr.getRequestId()) : ""
                    });
                }
                if (tbl.getItems().isEmpty()) {
                    VBox emptyState = new VBox(12);
                    emptyState.setAlignment(Pos.CENTER);
                    emptyState.setPadding(new Insets(40));
                    ImageView emptyIcon = AppIcons.CLIPBOARD.toImageView(48);
                    Label emptyTitle = new Label("No Leave Requests Yet");
                    emptyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
                    emptyTitle.setStyle("-fx-text-fill: #475569;");
                    Label emptyMessage = new Label("Click the 'Request Leave' button above to submit your first leave request.");
                    emptyMessage.setFont(Font.font("Segoe UI", 13));
                    emptyMessage.setStyle("-fx-text-fill: #94a3b8;");
                    emptyMessage.setWrapText(true);
                    emptyMessage.setMaxWidth(300);
                    emptyMessage.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
                    emptyState.getChildren().addAll(emptyIcon, emptyTitle, emptyMessage);
                    tbl.setPlaceholder(emptyState);
                }
            } catch (Exception ex) {
                System.err.println("ERROR loading leave history: " + ex.getMessage());
                Label errorLabel = new Label("Unable to load leave history.\nPlease try again later.");
                errorLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 14px;");
                tbl.setPlaceholder(errorLabel);
            }
        };
        loadData.run();

        tableContainer.getChildren().add(tbl);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        layout.getChildren().addAll(headerRow, tableContainer);
        VBox.setVgrow(tableContainer, Priority.ALWAYS);

        // Auto-refresh every 10 s so employee sees HR approval/rejection without manual refresh
        timerHolder[0] = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(10),
                ae -> Platform.runLater(loadData)));
        timerHolder[0].setCycleCount(javafx.animation.Animation.INDEFINITE);
        timerHolder[0].play();

        navigateInCurrentTab(layout);
    }
    
    /**
     * Cancel a leave request if it's 3+ days before the start date
     */
    private void cancelLeaveRequest(String[] rowData) {
        String requestId = rowData[7]; // request_id is now at index 7
        String leaveType = rowData[0];
        String startDateStr = rowData[1];
        String status = rowData[4];
        
        // Validate cancellation before proceeding
        try {
            LocalDate startDate = LocalDate.parse(startDateStr);
            com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult validation = 
                com.motorph.payroll.validation.LeaveRequestValidator.validateCancellation(startDate, status);
            
            if (!validation.isValid()) {
                showAlert("Cannot Cancel", validation.getErrorMessage());
                return;
            }
        } catch (Exception ex) {
            showAlert("Error", "Invalid date format. Cannot process cancellation.");
            return;
        }
        
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Cancel Leave Request");
        confirmAlert.setHeaderText("Are you sure you want to cancel this leave request?");
        confirmAlert.setContentText(
            "Leave Type: " + leaveType + "\n" +
            "Start Date: " + startDateStr + "\n\n" +
            "This action cannot be undone."
        );
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Route cancellation through the service layer so both leave_balance tables
                    // and the audit log are updated consistently.
                    com.motorph.payroll.model.ApprovalResult result =
                        LeaveManagementService.getInstance().cancelLeave(
                            Long.parseLong(requestId), currentUser.getFullName());

                    if (result.isSuccess()) {
                        // Write audit log entry (best-effort; service layer does not own this table)
                        try {
                            com.motorph.payroll.service.DashboardDataService.logLeaveAuditEntry(
                                Integer.parseInt(requestId), currentUser.getFullName(), status, "Cancelled");
                        } catch (Exception auditEx) {
                            System.err.println("WARNING: Failed to log cancellation in audit trail: " + auditEx.getMessage());
                        }

                        refreshLeaveBalanceDisplay();
                        showAlert("Success", "Leave request cancelled successfully.");
                        addTransactionToHistory("Leave Request Cancelled");
                        refreshLeaveStatusDisplay();
                        Platform.runLater(() -> showLeaveStatusHistory());
                    } else {
                        showAlert("Error", "Failed to cancel leave request: " + result.getMessage());
                    }
                } catch (Exception ex) {
                    System.err.println("ERROR cancelling leave: " + ex.getMessage());
                    System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                    showAlert("Error", "An unexpected error occurred: " + ex.getMessage());
                }
            }
        });
    }

    // Standardized Professional Back Button
    
    /**
     * Creates a standardized professional back button for HR modules
     * @param buttonText The text to display on the button
     * @return A professionally styled back button
     */
    protected Button createStandardBackButton(String buttonText) {
        return DashboardWidgetFactory.createStandardBackButton(buttonText);
    }
    
    /**
     * Creates a standardized header with back button for HR modules
     * @param backButtonText The text for the back button
     * @param titleText The title text for the header
     * @param titleColor The color for the title (optional, defaults to professional blue)
     * @return A professionally styled HBox header
     */
    protected HBox createStandardHeader(String backButtonText, String titleText, String titleColor) {
        return DashboardWidgetFactory.createStandardHeader(backButtonText, titleText, titleColor);
    }
    
    /**
     * Universal helper: navigate to content within the currently selected tab.
     * Handles both tab mode (ScrollPane / TabPane / Tab) and single mode (ScrollPane / content).
     * Use this for ANY navigation that originates from within a tab (e.g. My Account, HR Dashboard).
     */
    protected void navigateInCurrentTab(javafx.scene.Node content) {
        try {
            BorderPane mainLayout = (BorderPane) stage.getScene().getRoot();
            javafx.scene.Node centerNode = mainLayout.getCenter();
            if (centerNode instanceof ScrollPane) {
                ScrollPane outerScroll = (ScrollPane) centerNode;
                javafx.scene.Node inner = outerScroll.getContent();
                if (inner instanceof javafx.scene.control.TabPane) {
                    // Tab mode: update selected tab content only; TabPane stays intact
                    javafx.scene.control.TabPane tabPane = (javafx.scene.control.TabPane) inner;
                    javafx.scene.control.Tab selected = tabPane.getSelectionModel().getSelectedItem();
                    if (selected != null) {
                        ScrollPane tabScroll = new ScrollPane(content);
                        tabScroll.setFitToWidth(true);
                        tabScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                        selected.setContent(tabScroll);
                        return;
                    }
                }
                // Single-dashboard mode: just replace the outer scroll content
                outerScroll.setContent(content);
            }
        } catch (Exception ex) {
            System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }
    
    /**
     * Unified role navigator. Replaces navigateAdminTo(), navigateMgmtView(),
     * navigateToHRModule(). Patches the view's back button to return to THIS
     * role's dashboard polymorphically via createDashboardContent(), then
     * navigates into the current tab.
     *
     * Every role subclass inherits this; no duplicate navigation helpers needed.
     */
    protected void navigateTo(VBox view) {
        try {
            HBox header = (HBox) view.getChildren().get(0);
            Button backBtn = (Button) header.getChildren().get(0);
            backBtn.setOnAction(e -> navigateBackToCurrentHome());
        } catch (Exception ignored) {
            System.err.println("navigateTo: could not patch back button — " + ignored.getMessage());
        }
        navigateInCurrentTab(view);
    }

    /**
     * Returns true if the currently selected tab is the My Account (self-service) tab (index 0).
     */
    private boolean isInSelfServiceTab() {
        try {
            BorderPane mainLayout = (BorderPane) stage.getScene().getRoot();
            javafx.scene.Node center = mainLayout.getCenter();
            if (center instanceof ScrollPane) {
                javafx.scene.Node inner = ((ScrollPane) center).getContent();
                if (inner instanceof javafx.scene.control.TabPane) {
                    return ((javafx.scene.control.TabPane) inner).getSelectionModel().getSelectedIndex() == 0;
                }
            }
        } catch (Exception ignored) { System.err.println("Ignored exception: " + ignored.getMessage()); }
        return false;
    }

    /**
     * Navigate back to whichever home screen belongs to the currently active tab:
     * - My Account tab  → employee self-service panel
     * - Role tab        → role dashboard (polymorphic)
     */
    private void navigateBackToCurrentHome() {
        if (isInSelfServiceTab()) {
            navigateInCurrentTab(createEmployeeSelfServicePanel());
        } else {
            navigateInCurrentTab(createDashboardContent());
        }
    }

    /**
     * Navigate back to employee self-service dashboard within current tab.
     */
    private void navigateBackToEmployeeSelfService() {
        navigateInCurrentTab(createEmployeeSelfServicePanel());
    }
    
    /**
     * Navigate to an HR module while preserving tab structure.
     * CRITICAL: The TabPane lives INSIDE the center ScrollPane, so we must unwrap it.
     * Layout: BorderPane.center / ScrollPane / TabPane / Tab / content
     */
    /** @deprecated Use navigateTo(VBox) instead. */
    protected void navigateToHRModule(javafx.scene.Node moduleContent) {
        navigateInCurrentTab(moduleContent);
    }
    
    /**
     * Navigate back to whichever role's dashboard is active.
     * Delegates to navigateTo() which calls createDashboardContent() polymorphically.
     * Replaces the old hardcoded navigateBackToDashboard() / navigateAdminTo() etc.
     */
    private void navigateBackToDashboard() {
        navigateBackToCurrentHome();
    }

    // HR Leave Management View

    /**
     * Full HR leave management panel with Approve / Reject / Mark Received actions.
     * Called from the HR dashboard "Leave Management" module card.
     *
     * Row data layout (String[14]):
     *   [0]  emp_id          : "Emp ID" column
     *   [1]  emp_name        : "Employee" column
     *   [2]  leave_type      : "Type" column
     *   [3]  start_date      : "Start" column
     *   [4]  end_date        : "End" column
     *   [5]  days_requested  : "Days" column
     *   [6]  reason          : "Reason" column
     *   [7]  request_notif   : "Request" column  (derived: "Received" | "Cancelled")
     *   [8]  sub_date        : "Sub. Date" column (DATE_FORMAT yyyy-MM-dd)
     *   [9]  sub_time        : "Sub. Time" column (DATE_FORMAT HH:mm:ss)
     *   [10] attachment      : "Attachment" column (file path or "None")
     *   [11] action_taken    : "Action Taken" column (derived from status)
     *   [12] raw_status      : hidden, used for cell colouring
     *   [13] request_id      : hidden, used for DB UPDATE
     */
    protected VBox createHRLeaveManagementView() {
        VBox container = new VBox(18);
        container.setPadding(new Insets(28, 36, 28, 36));
        container.setStyle("-fx-background-color: #f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Leave Management — All Employee Requests", "#008080");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateBackToDashboard());

        // Filter row
        javafx.scene.control.ComboBox<String> filterCombo = new javafx.scene.control.ComboBox<>();
        filterCombo.getItems().addAll("All", "Sent", "Received", "Approved", "Rejected", "Cancelled");
        filterCombo.setValue("All");
        filterCombo.setStyle("-fx-pref-width: 150;");
        Label filterLbl = new Label("Filter by status:");
        filterLbl.setFont(Font.font("Segoe UI", 13));
        HBox filterRow = new HBox(10, filterLbl, filterCombo);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> tbl = new TableView<>();
        tbl.setPrefHeight(400);
        tbl.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        // Remove blue focus ring and weird selection highlights
        tbl.setStyle("-fx-focus-color: transparent; -fx-faint-focus-color: transparent; -fx-border-color: #e2e8f0; -fx-border-radius: 6;");

        // {label, arrayIndex, prefWidth, minWidth}
        Object[][] cols = {
            {"Emp ID",      0,  68,  55},
            {"Employee",    1, 140, 100},
            {"Type",        2, 105,  85},
            {"Start",       3,  88,  80},
            {"End",         4,  88,  80},
            {"Days",        5,  45,  38},
            {"Reason",      6, 110,  70},
            {"Request",     7,  92,  80},
            {"Sub. Date",   8,  98,  92},
            {"Sub. Time",   9,  82,  78},
            {"Attachment", 10, 120, 100},
            {"Action Taken",11, 108,  92}
        };

        for (Object[] cd : cols) {
            final String label = (String) cd[0];
            final int    idx   = (int)    cd[1];
            final double pref  = (int)    cd[2];
            final double min   = (int)    cd[3];

            TableColumn<String[], String> col = new TableColumn<>(label);
            col.setPrefWidth(pref);
            col.setMinWidth(min);
            col.setResizable(true);
            col.setCellValueFactory(d ->
                new javafx.beans.property.SimpleStringProperty(
                    d.getValue().length > idx ? d.getValue()[idx] : ""));

            if ("Request".equals(label)) {
                col.setCellFactory(c2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        boolean cancelled = "Cancelled".equals(v);
                        setStyle(cancelled
                            ? "-fx-text-fill:#6b7280;-fx-font-weight:bold;-fx-alignment:CENTER;"
                            : "-fx-text-fill:#1d4ed8;-fx-font-weight:bold;-fx-alignment:CENTER;");
                    }
                });
            }

            if ("Action Taken".equals(label)) {
                col.setCellFactory(c2 -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        String fg;
                        switch (v) {
                            case "Approved":  fg = "#16a34a"; break;
                            case "Rejected":  fg = "#dc2626"; break;
                            case "Received":  fg = "#1d4ed8"; break;
                            case "Cancelled": fg = "#6b7280"; break;
                            default:          fg = "#b45309"; break; // Pending
                        }
                        setStyle("-fx-text-fill:" + fg + ";-fx-font-weight:bold;-fx-alignment:CENTER;");
                    }
                });
            }

            tbl.getColumns().add(col);
        }

        Runnable loadTable = () -> {
            tbl.getItems().clear();
            String filter = filterCombo.getValue();
            for (String[] raw : com.motorph.payroll.service.DashboardDataService.getAllLeaveRequests(filter)) {
                String status = raw[7];
                String requestNotif = "Cancelled".equals(status) ? "Cancelled" : "Received";
                String actionTaken;
                switch (status) {
                    case "Approved":  actionTaken = "Approved";  break;
                    case "Rejected":  actionTaken = "Rejected";  break;
                    case "Received":  actionTaken = "Received";  break;
                    case "Cancelled": actionTaken = "Cancelled"; break;
                    default:          actionTaken = "Pending";   break;
                }
                tbl.getItems().add(new String[]{
                    raw[0], raw[1], raw[2], raw[3], raw[4], raw[5], raw[6],
                    requestNotif, raw[8], raw[9], raw[10], actionTaken, status, raw[11]
                });
            }
        };
        loadTable.run();
        filterCombo.setOnAction(e -> loadTable.run());
        
        // Auto-refresh HR leave management table every 15 seconds
        javafx.animation.Timeline hrLeaveTableRefreshTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(15), event -> {
                loadTable.run();
            })
        );
        hrLeaveTableRefreshTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        hrLeaveTableRefreshTimer.play();

        String btnStyle = "-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:5;-fx-text-fill:white;-fx-min-width:140;";
        Button receiveBtn = new Button("✉ Mark Received");
        receiveBtn.setStyle("-fx-background-color:#3b82f6;" + btnStyle);
        receiveBtn.setDisable(true);
        Button approveBtn = new Button("✔ Approve");
        approveBtn.setStyle("-fx-background-color:#16a34a;" + btnStyle);
        approveBtn.setDisable(true);
        Button rejectBtn  = new Button("✖ Reject");
        rejectBtn.setStyle("-fx-background-color:#dc2626;" + btnStyle);
        rejectBtn.setDisable(true);

        tbl.getSelectionModel().getSelectedItems().addListener(
            (javafx.collections.ListChangeListener<String[]>) ch -> {
                boolean any = !tbl.getSelectionModel().getSelectedItems().isEmpty();
                receiveBtn.setDisable(!any);
                approveBtn.setDisable(!any);
                rejectBtn.setDisable(!any);
            });

        // Update status: request_id is at row[13], raw status at row[12]
        java.util.function.Consumer<String> updateStatus = newStatus -> {
            java.util.List<String[]> sel = new java.util.ArrayList<>(tbl.getSelectionModel().getSelectedItems());
            if (sel.isEmpty()) return;

            // Block action on cancelled requests
            java.util.List<String[]> cancelled = new java.util.ArrayList<>();
            java.util.List<String[]> actionable = new java.util.ArrayList<>();
            for (String[] row : sel) {
                if ("Cancelled".equals(row[12])) {
                    cancelled.add(row);
                } else {
                    actionable.add(row);
                }
            }
            if (!cancelled.isEmpty() && actionable.isEmpty()) {
                showAlert("Cannot Update", "The selected request(s) have been cancelled by the employee and cannot be modified. The employee must submit a new leave request.");
                return;
            }
            if (!cancelled.isEmpty()) {
                showAlert("Partial Update", cancelled.size() + " cancelled request(s) were skipped. Only active requests will be updated.");
            }

            if (!com.motorph.payroll.service.DashboardDataService.updateLeaveStatuses(
                    actionable, newStatus, currentUser.getFullName())) {
                showAlert("Error", "Update failed"); return;
            }
            loadTable.run();
            showAlert("Done", actionable.size() + " request(s) marked as " + newStatus + ".");
        };

        receiveBtn.setOnAction(e -> updateStatus.accept("Received"));
        approveBtn.setOnAction(e -> updateStatus.accept("Approved"));
        rejectBtn.setOnAction(e -> updateStatus.accept("Rejected"));

        // Export CSV button
        Button exportBtn = new Button("⬇ Export CSV");
        exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;" +
                           "-fx-padding:9 22;-fx-background-radius:5;-fx-min-width:130;");
        exportBtn.setOnAction(e -> {
            java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                stage, "Save Leave Report",
                "leave_report_" + java.time.LocalDate.now().toString().replace("-", "") + ".csv");
            if (file == null) return;
            try {
                StringBuilder csv = new StringBuilder();
                csv.append("Emp ID,Employee,Type,Start,End,Days,Reason,Request,Sub. Date,Sub. Time,Action Taken\n");
                for (String[] row : tbl.getItems()) {
                    for (int i = 0; i <= 10; i++) {   // cols 0-10 only (skip hidden 11,12)
                        String cell = row.length > i ? row[i] : "";
                        if (cell.contains(",") || cell.contains("\"") || cell.contains("\n"))
                            cell = "\"" + cell.replace("\"", "\"\"") + "\"";
                        csv.append(cell);
                        if (i < 10) csv.append(",");
                    }
                    csv.append("\n");
                }
                com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                showAlert("Export Successful", "Leave report saved to:\n" + file.getAbsolutePath() +
                          "\n\nRecords exported: " + tbl.getItems().size());
            } catch (Exception ex) {
                showAlert("Export Failed", "Could not save file: " + ex.getMessage());
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actionRow = new HBox(12, receiveBtn, approveBtn, rejectBtn, exportBtn, spacer);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        container.getChildren().addAll(header, filterRow, actionRow, tbl);
        return container;
    }

    // HR Attendance Tracking View

    /**
     * Full HR attendance tracking panel showing all employees' attendance records.
     * Called from the HR dashboard "Attendance Tracking" module card.
     */
    protected VBox createHRAttendanceTrackingView() {
        VBox container = new VBox(18);
        container.setPadding(new Insets(18, 18, 18, 18));
        container.setStyle("-fx-background-color: #f5f5f5;");

        // Use standardized header
        HBox header = createStandardHeader("Back to Dashboard", "Time & Attendance Tracking", "#008080");
        
        // Set up back button action
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateBackToDashboard());

        // Summary Cards - Present, Absent, Late, On Leave
        HBox cardsRow = new HBox(15);
        cardsRow.setAlignment(Pos.CENTER_LEFT);
        
        // Present Card
        VBox presentCard = new VBox(8);
        presentCard.setStyle("-fx-background-color: #256b51; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        ImageView presentIcon = AppIcons.PEOPLE.toImageView(20);
        Label presentTitle = new Label("Present Today");
        presentTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        presentTitle.setStyle("-fx-text-fill: white;");
        Label presentCount = new Label("0");
        presentCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        presentCount.setStyle("-fx-text-fill: white;");
        presentCard.getChildren().addAll(presentIcon, presentTitle, presentCount);
        
        // Absent Card
        VBox absentCard = new VBox(8);
        absentCard.setStyle("-fx-background-color: #dc2626; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        ImageView absentIcon = AppIcons.CROSS.toImageView(20);
        Label absentTitle = new Label("Absent Today");
        absentTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        absentTitle.setStyle("-fx-text-fill: white;");
        Label absentCount = new Label("0");
        absentCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        absentCount.setStyle("-fx-text-fill: white;");
        absentCard.getChildren().addAll(absentIcon, absentTitle, absentCount);
        
        // Late Card
        VBox lateCard = new VBox(8);
        lateCard.setStyle("-fx-background-color: #f59e0b; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        Label lateIcon = new Label("⏰");
        lateIcon.setFont(Font.font("Arial", 20));
        lateIcon.setStyle("-fx-text-fill: white;");
        Label lateTitle = new Label("Late Today");
        lateTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        lateTitle.setStyle("-fx-text-fill: white;");
        Label lateCount = new Label("0");
        lateCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        lateCount.setStyle("-fx-text-fill: white;");
        lateCard.getChildren().addAll(lateIcon, lateTitle, lateCount);
        
        // On Leave Card
        VBox leaveCard = new VBox(8);
        leaveCard.setStyle("-fx-background-color: #6366f1; -fx-background-radius: 10px; -fx-padding: 15 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        ImageView leaveIcon = AppIcons.CLIPBOARD.toImageView(20);
        Label leaveTitle = new Label("On Leave Today");
        leaveTitle.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        leaveTitle.setStyle("-fx-text-fill: white;");
        Label leaveCount = new Label("0");
        leaveCount.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        leaveCount.setStyle("-fx-text-fill: white;");
        leaveCard.getChildren().addAll(leaveIcon, leaveTitle, leaveCount);
        
        for (javafx.scene.layout.VBox _c : new javafx.scene.layout.VBox[]{presentCard, absentCard, lateCard, leaveCard}) {
            _c.setCursor(javafx.scene.Cursor.HAND);
        }
        javafx.scene.control.Tooltip.install(presentCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees present today"));
        javafx.scene.control.Tooltip.install(absentCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees absent today"));
        javafx.scene.control.Tooltip.install(lateCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees late today"));
        javafx.scene.control.Tooltip.install(leaveCard,
            new javafx.scene.control.Tooltip("Click to filter table: employees on leave today"));

        cardsRow.getChildren().addAll(presentCard, absentCard, lateCard, leaveCard);
        
        // Filter Bar with improved spacing
        VBox filterPanel = new VBox(15);
        filterPanel.setPadding(new Insets(15));
        filterPanel.setStyle("-fx-background-color: white; -fx-background-radius: 6px; -fx-border-color: #e8e8e8; -fx-border-width: 1px; -fx-border-radius: 6px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 8, 0, 0, 2);");
        
        // Main filter row with three logical groups
        HBox filterRow = new HBox(25);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        
        // First column - Employee & Department
        VBox employeeDeptColumn = new VBox(8);
        employeeDeptColumn.setAlignment(Pos.CENTER_LEFT);
        
        HBox employeeRow = new HBox(10);
        employeeRow.setAlignment(Pos.CENTER_LEFT);
        Label empLabel = new Label("Employee:");
        empLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        empLabel.setStyle("-fx-text-fill: #374151;");
        empLabel.setPrefWidth(75);
        TextField searchField = new TextField();
        searchField.setPromptText("Search by ID or name...");
        searchField.setPrefWidth(180);
        searchField.setStyle(
            "-fx-background-color: #f8fafc; " +
            "-fx-border-color: #d1d5db; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 8px; " +
            "-fx-font-size: 14px; " +
            "-fx-font-family: 'Segoe UI'; " +
            "-fx-padding: 8px 12px; " +
            "-fx-cursor: text;"
        );
        // Add focus effects for professional appearance
        searchField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                searchField.setStyle(
                    "-fx-background-color: #ffffff; " +
                    "-fx-border-color: #3b82f6; " +
                    "-fx-border-width: 2px; " +
                    "-fx-border-radius: 8px; " +
                    "-fx-font-size: 14px; " +
                    "-fx-font-family: 'Segoe UI'; " +
                    "-fx-padding: 7px 11px; " +
                    "-fx-cursor: text; " +
                    "-fx-effect: dropshadow(gaussian, rgba(59, 130, 246, 0.15), 2, 0, 0, 1);"
                );
            } else {
                searchField.setStyle(
                    "-fx-background-color: #f8fafc; " +
                    "-fx-border-color: #d1d5db; " +
                    "-fx-border-width: 1px; " +
                    "-fx-border-radius: 8px; " +
                    "-fx-font-size: 14px; " +
                    "-fx-font-family: 'Segoe UI'; " +
                    "-fx-padding: 8px 12px; " +
                    "-fx-cursor: text;"
                );
            }
        });
        employeeRow.getChildren().addAll(empLabel, searchField);
        
        HBox deptRow = new HBox(10);
        deptRow.setAlignment(Pos.CENTER_LEFT);
        Label deptLabel = new Label("Department:");
        deptLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        deptLabel.setStyle("-fx-text-fill: #374151;");
        deptLabel.setPrefWidth(75);
        ComboBox<String> departmentFilter = new ComboBox<>();
        departmentFilter.setPrefWidth(180);
        departmentFilter.setStyle(
            "-fx-background-color: #f8fafc; " +
            "-fx-border-color: #d1d5db; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 8px; " +
            "-fx-font-size: 14px; " +
            "-fx-font-family: 'Segoe UI'; " +
            "-fx-padding: 6px 12px;"
        );
        
        // Load departments for dropdown
        departmentFilter.getItems().add("All Departments");
        java.util.List<String> depts = com.motorph.payroll.service.DashboardDataService.getDepartmentList();
        if (depts.isEmpty()) {
            departmentFilter.getItems().addAll("HR", "IT", "Finance", "Operations");
        } else {
            departmentFilter.getItems().addAll(depts);
        }
        departmentFilter.setValue("All Departments");
        deptRow.getChildren().addAll(deptLabel, departmentFilter);
        
        employeeDeptColumn.getChildren().addAll(employeeRow, deptRow);
        
        // Second column - Date Range
        VBox dateColumn = new VBox(8);
        dateColumn.setAlignment(Pos.CENTER_LEFT);
        dateColumn.setStyle("-fx-padding: 0 0 0 30px;");
        
        HBox fromRow = new HBox(10);
        fromRow.setAlignment(Pos.CENTER_LEFT);
        Label fromLabel = new Label("Date From:");
        fromLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        fromLabel.setStyle("-fx-text-fill: #374151;");
        fromLabel.setPrefWidth(75);
        TextField startDatePicker = new TextField(LocalDate.now().minusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        startDatePicker.setEditable(false);
        startDatePicker.setPrefWidth(110);
        startDatePicker.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #d1d5db; -fx-border-width: 1px; -fx-font-family: 'Segoe UI';");
        Button startCalBtn2 = new Button("", AppIcons.CALENDAR.toImageView(16));
        startCalBtn2.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
        startCalBtn2.setOnAction(e -> showCustomDatePicker(startDatePicker, startCalBtn2.getScene().getWindow()));
        HBox startPickerBox = new HBox(4, startDatePicker, startCalBtn2);
        startPickerBox.setAlignment(Pos.CENTER_LEFT);
        fromRow.getChildren().addAll(fromLabel, startPickerBox);
        
        HBox toRow = new HBox(10);
        toRow.setAlignment(Pos.CENTER_LEFT);
        Label toLabel = new Label("Date To:");
        toLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
        toLabel.setStyle("-fx-text-fill: #374151;");
        toLabel.setPrefWidth(75);
        TextField endDatePicker = new TextField(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        endDatePicker.setEditable(false);
        endDatePicker.setPrefWidth(110);
        endDatePicker.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #d1d5db; -fx-border-width: 1px; -fx-font-family: 'Segoe UI';");
        Button endCalBtn2 = new Button("", AppIcons.CALENDAR.toImageView(16));
        endCalBtn2.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
        endCalBtn2.setOnAction(e -> showCustomDatePicker(endDatePicker, endCalBtn2.getScene().getWindow()));
        HBox endPickerBox = new HBox(4, endDatePicker, endCalBtn2);
        endPickerBox.setAlignment(Pos.CENTER_LEFT);
        toRow.getChildren().addAll(toLabel, endPickerBox);
        
        dateColumn.getChildren().addAll(fromRow, toRow);
        
        // Third column - Action Buttons
        VBox actionColumn = new VBox(8);
        actionColumn.setAlignment(Pos.CENTER_RIGHT);
        actionColumn.setStyle("-fx-padding: 8px 0 0 40px;");
        actionColumn.setMinWidth(280); // Ensure minimum width for buttons
        
        HBox buttonBox = new HBox(12);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        buttonBox.setStyle("-fx-spacing: 8px;");
        
        Button filterBtn = new Button("🔍 Filter");
        filterBtn.setPrefWidth(95);
        filterBtn.setMinWidth(80);
        filterBtn.setStyle("-fx-background-color: #256b51; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 4px; -fx-cursor: hand;");
        
        Button clearBtn = new Button("🔄 Clear");
        clearBtn.setPrefWidth(85);
        clearBtn.setMinWidth(75);
        clearBtn.setStyle("-fx-background-color: #f59e0b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 4px; -fx-cursor: hand;");

        Button exportPdfBtn = new Button("Export PDF");
        exportPdfBtn.setPrefWidth(100);
        exportPdfBtn.setMinWidth(85);
        exportPdfBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 4px; -fx-cursor: hand;");

        buttonBox.getChildren().addAll(filterBtn, clearBtn, exportPdfBtn);
        actionColumn.getChildren().addAll(buttonBox);
        
        // Add all columns to main row
        filterRow.getChildren().addAll(employeeDeptColumn, dateColumn, new Region(), actionColumn);
        HBox.setHgrow(filterRow.getChildren().get(2), Priority.ALWAYS);
        
        filterPanel.getChildren().add(filterRow);

        // Table Panel
        VBox tablePanel = new VBox(0);
        tablePanel.setPadding(new Insets(10));
        tablePanel.setStyle("-fx-background-color: white; -fx-background-radius: 6px; -fx-border-color: #e8e8e8; -fx-border-width: 1px; -fx-border-radius: 6px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 8, 0, 0, 2);");
        
// Table with column structure
TableView<String[]> tbl = new TableView<>();
tbl.setPrefHeight(442);
tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
tbl.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        
String[][] cols = {{"Emp. ID","0"},{"Employee Name","1"},{"Department","2"},{"Date","3"},{"Log In","4"},{"Log Out","5"},{"Total Hours","6"},{"Supervisor","7"},{"Status","8"}};
int[] widths = {90, 150, 120, 95, 90, 90, 100, 120, 79};
for (int i = 0; i < cols.length; i++) {
    final int idx = Integer.parseInt(cols[i][1]);
    TableColumn<String[], String> c = new TableColumn<>(cols[i][0]);
    c.setPrefWidth(widths[i]);
    c.setStyle("-fx-border-color: #dee2e6; -fx-border-width: 1px 1px 1px 1px; -fx-padding: 8px; -fx-font-weight: bold; -fx-background-color: #f8f9fa;");
    c.setCellValueFactory(d -> { String[] r = d.getValue(); if (r.length <= idx) { System.err.println("SHORT ROW[attnd col=" + idx + "] len=" + r.length + " row=" + java.util.Arrays.toString(r)); return new javafx.beans.property.SimpleStringProperty(""); } return new javafx.beans.property.SimpleStringProperty(r[idx]); });
    if (cols[i][0].equals("Status")) {
        c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty); setText(empty || item == null ? null : item);
                if (!empty && item != null) {
                    boolean present = item.contains("Present") || item.contains("On Time");
                    boolean late = item.contains("Late");
                    String bg = present && !late ? "#dcfce7" : late ? "#fef3c7" : "#fee2e2";
                    String fg = present && !late ? "#16a34a" : late ? "#d97706" : "#dc2626";
                    setStyle("-fx-background-color:" + bg + ";-fx-text-fill:" + fg + ";-fx-font-weight:bold;-fx-alignment:CENTER;-fx-border-color: #dee2e6;-fx-border-width: 1px 1px 1px 1px;");
                } else setStyle("-fx-border-color: #dee2e6;-fx-border-width: 1px 1px 1px 1px;");
                    }
                });
            } else {
                c.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty); setText(empty || item == null ? null : item);
                        setStyle("-fx-border-color: #dee2e6;-fx-border-width: 1px 1px 1px 1px;-fx-padding: 6px;");
                    }
                });
            }
            tbl.getColumns().add(c);
        }
        
        tablePanel.getChildren().add(tbl);

        // Load attendance data with Department and Supervisor
        java.util.List<String[]> allRecords = com.motorph.payroll.service.DashboardDataService.getAttendanceRecords();
        if (allRecords.isEmpty()) {
            tbl.setPlaceholder(new Label("No attendance records found."));
        }
        tbl.getItems().addAll(allRecords);

        // Wire drill-down click handlers for summary cards (now that tbl and allRecords are in scope)
        presentCard.setOnMouseClicked(_ev -> {
            LocalDate today = LocalDate.now();
            tbl.getItems().setAll(allRecords.stream()
                .filter(r -> r[3].equals(today.toString()) && r[8].contains("Present"))
                .collect(java.util.stream.Collectors.toList()));
            tbl.setPlaceholder(new Label("No employees with 'Present' status today."));
        });
        absentCard.setOnMouseClicked(_ev -> {
            LocalDate today = LocalDate.now();
            tbl.getItems().setAll(allRecords.stream()
                .filter(r -> r[3].equals(today.toString()) && r[8].contains("Absent"))
                .collect(java.util.stream.Collectors.toList()));
            tbl.setPlaceholder(new Label("No employees with 'Absent' status today."));
        });
        lateCard.setOnMouseClicked(_ev -> {
            LocalDate today = LocalDate.now();
            tbl.getItems().setAll(allRecords.stream()
                .filter(r -> r[3].equals(today.toString()) && r[8].contains("Late"))
                .collect(java.util.stream.Collectors.toList()));
            tbl.setPlaceholder(new Label("No employees with 'Late' status today."));
        });
        leaveCard.setOnMouseClicked(_ev -> {
            java.util.List<String[]> leaveRows = com.motorph.payroll.service.DashboardDataService.getAllLeaveRequests("Approved");
            LocalDate today = LocalDate.now();
            java.util.List<String[]> onLeaveToday = leaveRows.stream()
                .filter(r -> {
                    try {
                        LocalDate start = LocalDate.parse(r[3]);
                        LocalDate end = LocalDate.parse(r[4]);
                        return !today.isBefore(start) && !today.isAfter(end);
                    } catch (Exception ex) { return false; }
                })
                .map(r -> new String[]{r[0], r[1], "", r[3], r[4], "", r[2], "", "On Leave"})
                .collect(java.util.stream.Collectors.toList());
            tbl.getItems().setAll(onLeaveToday);
            tbl.setPlaceholder(new Label("No employees on leave today."));
        });

        // Update summary cards with today's data
        Runnable updateCards = () -> {
            LocalDate today = LocalDate.now();
            int present = 0, absent = 0, late = 0, onLeave = 0;
            
            for (String[] record : allRecords) {
                try {
                    LocalDate recordDate = LocalDate.parse(record[3]);
                    if (recordDate.equals(today)) {
                        String status = record[8];
                        if (status.contains("Present")) present++;
                        else if (status.contains("Late")) late++;
                        else if (status.contains("Absent")) absent++;
                    }
                } catch (Exception ignored) { System.err.println("Ignored exception: " + ignored.getMessage()); }
            }
            
            // Count today's leave requests
            onLeave = com.motorph.payroll.service.DashboardDataService.getLeaveCountToday();
            
            presentCount.setText(String.valueOf(present));
            absentCount.setText(String.valueOf(absent));
            lateCount.setText(String.valueOf(late));
            leaveCount.setText(String.valueOf(onLeave));
        };
        
        updateCards.run();

        // Filter logic with department filtering
        filterBtn.setOnAction(e -> {
            String searchTerm = searchField.getText().toLowerCase().trim();
            LocalDate startDate = parseDateField(startDatePicker);
            LocalDate endDate = parseDateField(endDatePicker);
            String selectedDepartment = departmentFilter.getValue();
            
            tbl.getItems().clear();
            for (String[] record : allRecords) {
                // Search filter
                if (!searchTerm.isEmpty() && 
                    !record[0].contains(searchTerm) && 
                    !record[1].toLowerCase().contains(searchTerm)) continue;
                
                // Department filter
                if (!"All Departments".equals(selectedDepartment) && 
                    !record[2].equals(selectedDepartment)) continue;
                
                // Date filter
                try {
                    LocalDate recordDate = LocalDate.parse(record[3]);
                    if (startDate != null && recordDate.isBefore(startDate)) continue;
                    if (endDate != null && recordDate.isAfter(endDate)) continue;
                } catch (Exception ignored) { System.err.println("Ignored exception: " + ignored.getMessage()); }
                
                tbl.getItems().add(record);
            }
        });
        
        // Clear button functionality
        clearBtn.setOnAction(e -> {
            searchField.clear();
            departmentFilter.setValue("All Departments");
            startDatePicker.setText(LocalDate.now().minusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
            endDatePicker.setText(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
            tbl.getItems().clear();
            tbl.getItems().addAll(allRecords);
        });
        
        searchField.setOnKeyPressed(ke -> {
            if (ke.getCode() == javafx.scene.input.KeyCode.ENTER) filterBtn.fire();
        });

        // Export CSV button
        Button exportBtn = new Button("⬇ Export CSV");
        exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;" +
                           "-fx-padding:9 22;-fx-background-radius:5;-fx-min-width:130;");
        exportBtn.setOnAction(e -> {
            try {
                // Debug: Check if table has data
                if (tbl.getItems().isEmpty()) {
                    showAlert("No Data", "No attendance data available to export.");
                    return;
                }
                
                java.time.format.DateTimeFormatter dateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd");
                StringBuilder csv = new StringBuilder();
                csv.append("Emp ID,Employee,Department,Date,Log In,Log Out,Total Hours,Supervisor,Status\n");
                
                // Debug: Count records
                int recordCount = 0;
                
                for (String[] record : tbl.getItems()) {
                    recordCount++;
                    csv.append(String.join(",", record)).append("\n");
                }

                // Let the user choose where to save, then delegate the actual
                // file write to the dedicated CSV export service.
                String defaultFileName = "attendance_export_" + java.time.LocalDate.now().format(dateFormatter) + ".csv";
                java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                    stage, "Save Attendance Report", defaultFileName);

                if (file != null) {
                    com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                    showAlert("Export Successful", "Attendance data exported to: " + file.getAbsolutePath() + "\n\nRecords exported: " + recordCount);
                } else {
                    // User cancelled the save dialog
                    return;
                }
            } catch (Exception ex) {
                System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                showAlert("Export Failed", "Could not export data: " + ex.getMessage());
            }
        });

        HBox buttonRow = new HBox(10, filterBtn, clearBtn, exportBtn);
        buttonRow.setAlignment(Pos.CENTER_LEFT);

        // Export PDF functionality — exports what is currently visible in the table
        exportPdfBtn.setOnAction(e -> {
            java.util.List<String[]> visibleRows = new java.util.ArrayList<>(tbl.getItems());
            if (visibleRows.isEmpty()) {
                showAlert("No Data", "No attendance records to export. Apply filters or load data first.");
                return;
            }
            javafx.stage.FileChooser pdfChooser = new javafx.stage.FileChooser();
            pdfChooser.setTitle("Save Attendance Report (PDF)");
            pdfChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            pdfChooser.setInitialFileName("attendance_report_" + LocalDate.now() + ".pdf");
            java.io.File pdfFile = pdfChooser.showSaveDialog(stage);
            if (pdfFile == null) return;

            String period = startDatePicker.getText() + " - " + endDatePicker.getText();
            String selectedDept = departmentFilter.getValue() != null ? departmentFilter.getValue() : "All Departments";
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generateAttendanceReportPdf(visibleRows, period, selectedDept, currentUser.getFullName(), pdfFile)) {
                showAlert("PDF Exported", "Attendance report saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                showAlert("Export Failed", "Could not generate the attendance PDF.");
            }
        });

        container.getChildren().addAll(header, cardsRow, filterPanel, tablePanel);
        return container;
    }

    /**
     * Calculate business days between two dates (excluding weekends)
     */
    protected int calculateBusinessDays(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            return 0;
        }
        
        int businessDays = 0;
        LocalDate current = startDate;
        
        while (!current.isAfter(endDate)) {
            // Exclude weekends (Saturday = 6, Sunday = 7)
            if (current.getDayOfWeek().getValue() <= 5) {
                businessDays++;
            }
            current = current.plusDays(1);
        }
        
        return businessDays;
    }


    /**
     * Refresh leave balance display in all UI components
     */
    private void refreshLeaveBalanceDisplay() {
        try {
            LeaveBalanceData newBalance = getCurrentEmployeeLeaveBalance();
            if (leaveBalanceMiniLabel != null) {
                Platform.runLater(() ->
                    leaveBalanceMiniLabel.setText(String.format("%.0f days", newBalance.getTotalBalance()))
                );
            }
        } catch (Exception e) {
            System.err.println("Error refreshing leave balance display: " + e.getMessage());
        }
    }

    private void refreshLeaveStatusDisplay() {
        try {
            String[] info = getLatestLeaveStatusInfo();
            if (leaveStatusMiniLabel != null) {
                Platform.runLater(() -> {
                    leaveStatusMiniLabel.setText(info[0]);
                    leaveStatusMiniLabel.setTextFill(Color.web(info[1]));
                });
            }
        } catch (Exception e) {
            System.err.println("Error refreshing leave status display: " + e.getMessage());
        }
    }

    /**
     * Get current employee's leave balance from the authoritative employee_leave_balances table.
     * Sums available days (total_allocated - days_used) per leave type for the current year.
     */
    private LeaveBalanceData getCurrentEmployeeLeaveBalance() {
        double[] bal = com.motorph.payroll.service.DashboardDataService
            .getEmployeeLeaveBalance(currentUser.getEmployeeId());
        return new LeaveBalanceData(bal[0], bal[1], bal[2]);
    }
    
    /**
     * Data class to hold leave balance information
     */
    protected static class LeaveBalanceData {
        final double sickLeave;
        final double vacationLeave;
        final double emergencyLeave;
        
        LeaveBalanceData(double sickLeave, double vacationLeave, double emergencyLeave) {
            this.sickLeave = sickLeave;
            this.vacationLeave = vacationLeave;
            this.emergencyLeave = emergencyLeave;
        }
        
        double getTotalBalance() {
            return sickLeave + vacationLeave;
        }
    }

    /**
     * Show Leave Balance Details
     */
    private void showLeaveBalanceDetails() {
        Stage leaveStage = new Stage();
        leaveStage.setTitle("Leave Balance Details - MotorPH");
        leaveStage.initStyle(StageStyle.DECORATED); // no modality: enables OS minimize button
        leaveStage.setResizable(false);

        VBox mainContainer = new VBox(12);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #f8fafc;");

        // Header
        Label headerLabel = new Label("Leave Balance Details");
        headerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        headerLabel.setTextFill(Color.web("#0f172a"));

        // Employee info
        Label employeeLabel = new Label("Employee: " + currentUser.getFullName());
        employeeLabel.setFont(Font.font("Segoe UI", 14));
        employeeLabel.setTextFill(Color.web("#64748b"));

        // Add spacing before leave cards
        VBox.setMargin(employeeLabel, new Insets(0, 0, 25, 0)); // 25px bottom margin

        // Get actual leave balance from database
        LeaveBalanceData balance = getCurrentEmployeeLeaveBalance();

        // Leave balance cards
        HBox leaveCardsContainer = new HBox(20);
        leaveCardsContainer.setAlignment(Pos.CENTER);

        // Sick Leave Card
        VBox sickLeaveCard = createLeaveBalanceCard("Sick Leave", String.format("%.0f days", balance.sickLeave), "#ef4444", AppIcons.PROFILE);
        if (balance.sickLeave > 0) {
            Label sickHint = new Label("Quick Apply \u2192");
            sickHint.setFont(Font.font("Segoe UI", 11));
            sickHint.setTextFill(Color.web("#ef4444"));
            sickLeaveCard.getChildren().add(sickHint);
            sickLeaveCard.setCursor(javafx.scene.Cursor.HAND);
            sickLeaveCard.setOnMouseEntered(e -> sickLeaveCard.setStyle(
                "-fx-background-color: #fff5f5; -fx-background-radius: 10; " +
                "-fx-border-color: #ef4444; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(239,68,68,0.3), 12, 0, 0, 4);"));
            sickLeaveCard.setOnMouseExited(e -> sickLeaveCard.setStyle(
                "-fx-background-color: white; -fx-background-radius: 10; " +
                "-fx-border-color: #ef444420; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"));
            sickLeaveCard.setOnMouseClicked(e -> {
                leaveStage.close();
                openLeaveRequest("Sick Leave");
            });
        } else {
            Label noBalanceHint = new Label("No balance available");
            noBalanceHint.setFont(Font.font("Segoe UI", 11));
            noBalanceHint.setTextFill(Color.web("#94a3b8"));
            sickLeaveCard.getChildren().add(noBalanceHint);
            sickLeaveCard.setOpacity(0.5);
            sickLeaveCard.setCursor(javafx.scene.Cursor.DEFAULT);
        }

        // Vacation Leave Card
        VBox vacationLeaveCard = createLeaveBalanceCard("Vacation Leave", String.format("%.0f days", balance.vacationLeave), "#3b82f6", AppIcons.LEAVE);
        if (balance.vacationLeave > 0) {
            Label vacHint = new Label("Quick Apply \u2192");
            vacHint.setFont(Font.font("Segoe UI", 11));
            vacHint.setTextFill(Color.web("#3b82f6"));
            vacationLeaveCard.getChildren().add(vacHint);
            vacationLeaveCard.setCursor(javafx.scene.Cursor.HAND);
            vacationLeaveCard.setOnMouseEntered(e -> vacationLeaveCard.setStyle(
                "-fx-background-color: #eff6ff; -fx-background-radius: 10; " +
                "-fx-border-color: #3b82f6; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(59,130,246,0.3), 12, 0, 0, 4);"));
            vacationLeaveCard.setOnMouseExited(e -> vacationLeaveCard.setStyle(
                "-fx-background-color: white; -fx-background-radius: 10; " +
                "-fx-border-color: #3b82f620; -fx-border-width: 2; -fx-border-radius: 10; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"));
            vacationLeaveCard.setOnMouseClicked(e -> {
                leaveStage.close();
                openLeaveRequest("Vacation Leave");
            });
        } else {
            Label noBalanceHint = new Label("No balance available");
            noBalanceHint.setFont(Font.font("Segoe UI", 11));
            noBalanceHint.setTextFill(Color.web("#94a3b8"));
            vacationLeaveCard.getChildren().add(noBalanceHint);
            vacationLeaveCard.setOpacity(0.5);
            vacationLeaveCard.setCursor(javafx.scene.Cursor.DEFAULT);
        }

        leaveCardsContainer.getChildren().addAll(sickLeaveCard, vacationLeaveCard);

        // Add spacing after leave cards
        VBox.setMargin(leaveCardsContainer, new Insets(0, 0, 30, 0)); // 30px bottom margin

        // Summary section
        VBox summarySection = new VBox(15);
        summarySection.setPadding(new Insets(20));
        summarySection.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-width: 1;");

        Label summaryLabel = new Label("Leave Summary");
        summaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        summaryLabel.setTextFill(Color.web("#0f172a"));

        Label totalLeaveLabel = new Label(String.format("Total Leave Balance: %.0f days", balance.getTotalBalance()));
        totalLeaveLabel.setFont(Font.font("Segoe UI", 14));
        totalLeaveLabel.setTextFill(Color.web("#64748b"));

        Label yearLabel = new Label("Year: 2026");
        yearLabel.setFont(Font.font("Segoe UI", 12));
        yearLabel.setTextFill(Color.web("#94a3b8"));

        summarySection.getChildren().addAll(summaryLabel, totalLeaveLabel, yearLabel);

        // Close button
        Button closeButton = new Button("Close");
        closeButton.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 10 20;");
        closeButton.setOnAction(e -> leaveStage.close());

        mainContainer.getChildren().addAll(headerLabel, employeeLabel, leaveCardsContainer, summarySection, closeButton);

        Scene scene = new Scene(mainContainer, 500, 520);
        leaveStage.setScene(scene);
        leaveStage.centerOnScreen();
        leaveStage.show();
    }

    /**
     * Create Leave Balance Card
     */
    private VBox createLeaveBalanceCard(String leaveType, String balance, String color, AppIcons icon) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(12));
        card.setPrefSize(170, 100);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: " + color + "20; -fx-border-width: 2; -fx-border-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");
        card.setAlignment(Pos.CENTER);

        // Icon
        ImageView iconView = icon.toImageView(32);

        // Leave type
        Label typeLabel = new Label(leaveType);
        typeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        typeLabel.setTextFill(Color.web("#0f172a"));

        // Balance
        Label balanceLabel = new Label(balance);
        balanceLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        balanceLabel.setTextFill(Color.web(color));

        card.getChildren().addAll(iconView, typeLabel, balanceLabel);
        return card;
    }

    /**
     * Open Latest Payslip directly
     */
    private void openLatestPayslip() {
        try {
            PayslipView payslipView = new PayslipView();
            payslipView.setEmployeeId(currentUser.getUsername());
            
            // Refresh payslip data to ensure latest is shown
            payslipView.refreshPayslipData();
            
            // Create a stage for the latest payslip
            Stage payslipStage = new Stage();
            payslipStage.setTitle("Latest Payslip - MotorPH");
            payslipStage.setScene(new Scene(payslipView.createContent(), 900, 700));
            payslipStage.show();
        } catch (Exception e) {
            showAlert("Error", "Could not open Latest Payslip: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /**
     * Open Payslip View module
     */
    private void openPayslipView() {
        try {
            PayslipView payslipView = new PayslipView();
            payslipView.setEmployeeId(currentUser.getUsername());
            
            Stage payslipStage = new Stage();
            payslipStage.setTitle("My Payslips - MotorPH");
            payslipStage.setScene(new Scene(payslipView.createContent(), 800, 600));
            payslipStage.show();
        } catch (Exception e) {
            showAlert("Error", "Could not open Payslips: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Open Leave Request module: full form with leave type selectable by the user.
     * Called from the main Leave module card on the dashboard.
     */
    private void openLeaveRequest() {
        openLeaveRequest(null); // null: ComboBox is visible and selectable
    }

    /**
     * Open Leave Request form (overloaded).
     *
     * @param preselectedType  When non-null (e.g. "Sick Leave" / "Vacation Leave") the
     *                         leave type is pre-filled and locked (the user cannot change it).
     *                         Pass null to show the standard selectable ComboBox.
     *
     * This is the "Quick Apply" path triggered by clicking a leave-balance card.
     * Java method overloading: same name, different parameter list.
     */
    private void openLeaveRequest(String preselectedType) {
        try {
            boolean isQuickApply = preselectedType != null;

            // Accent colour: red for Sick, blue for Vacation, teal otherwise
            String accentColor = "Sick Leave".equals(preselectedType)     ? "#ef4444"
                               : "Vacation Leave".equals(preselectedType) ? "#3b82f6"
                               : "#008080";

            Stage leaveStage = new Stage();
            leaveStage.initOwner(stage);              // ensures the window appears in front on Windows
            leaveStage.initStyle(StageStyle.DECORATED); // no modality: enables OS minimize button
            leaveStage.setTitle(isQuickApply
                ? "Quick Apply – " + preselectedType + " - MotorPH"
                : "Leave Request - MotorPH");
            leaveStage.setWidth(500);
            leaveStage.setHeight(isQuickApply ? 570 : 610);
            leaveStage.setResizable(false);

            VBox layout = new VBox(10);
            layout.setPadding(new Insets(18));
            layout.setStyle("-fx-background-color: #f8f9fa;");

            Label titleLabel = new Label(isQuickApply
                ? "Quick Apply – " + preselectedType
                : "Submit Leave Request");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            Label employeeInfo = new Label(
                "Employee: " + currentUser.getFullName() +
                " (ID: " + currentUser.getUsername() + ")");
            employeeInfo.setFont(Font.font("Segoe UI", 13));
            employeeInfo.setTextFill(Color.web("#6c757d"));

            Label typeLabel = new Label("Leave Type:");
            typeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

            // When preselectedType is non-null: show locked badge; otherwise show selectable ComboBox
            final ComboBox<String>[] comboRef = new ComboBox[1]; // used in submit handler
            javafx.scene.Node leaveTypeControl;

            if (isQuickApply) {
                // Locked, read-only badge for quick-apply path
                Label badge = new Label(preselectedType);
                badge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
                badge.setTextFill(Color.web("white"));
                badge.setPadding(new Insets(7, 16, 7, 16));
                badge.setStyle(
                    "-fx-background-color: " + accentColor + "; " +
                    "-fx-background-radius: 6;");

                Label lockNote = new Label("Leave type is locked to the selected category");
                lockNote.setFont(Font.font("Segoe UI", 11));
                lockNote.setTextFill(Color.web("#94a3b8"));

                VBox badgeBox = new VBox(4, badge, lockNote);
                leaveTypeControl = badgeBox;
            } else {
                // Standard path: selectable ComboBox
                ComboBox<String> combo = new ComboBox<>();
                combo.getItems().addAll(
                    "Sick Leave", "Vacation Leave",
                    "Emergency Leave", "Maternity Leave", "Paternity Leave", "Personal Leave");
                combo.setPromptText("Select leave type");
                combo.setPrefWidth(300);
                final LeaveBalanceData leaveBalance2 = getCurrentEmployeeLeaveBalance();
                combo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                    if ("Emergency Leave".equals(newVal) || "Maternity Leave".equals(newVal)
                            || "Paternity Leave".equals(newVal) || "Personal Leave".equals(newVal)) {
                        showAlert("Not Available", "Additional leave not implemented yet. This is for AOOP.");
                        combo.getSelectionModel().clearSelection();
                    } else if ("Sick Leave".equals(newVal) && leaveBalance2.sickLeave <= 0) {
                        showAlert("No Balance", "You have zero remaining sick leave balance.");
                        combo.getSelectionModel().clearSelection();
                    } else if ("Vacation Leave".equals(newVal) && leaveBalance2.vacationLeave <= 0) {
                        showAlert("No Balance", "You have zero remaining vacation leave balance.");
                        combo.getSelectionModel().clearSelection();
                    }
                });
                comboRef[0] = combo;
                leaveTypeControl = combo;
            }

            Label startDateLabel = new Label("Start Date:");
            startDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            TextField startDatePicker = new TextField();
            startDatePicker.setEditable(false);
            startDatePicker.setPromptText("MM/DD/YYYY");
            startDatePicker.setPrefWidth(255);
            Button startCalBtn3 = new Button("", AppIcons.CALENDAR.toImageView(16));
            startCalBtn3.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
            startCalBtn3.setOnAction(e -> showCustomDatePicker(startDatePicker, startCalBtn3.getScene().getWindow()));
            HBox startDateBox = new HBox(5, startDatePicker, startCalBtn3);

            Label endDateLabel = new Label("End Date:");
            endDateLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            TextField endDatePicker = new TextField();
            endDatePicker.setEditable(false);
            endDatePicker.setPromptText("MM/DD/YYYY");
            endDatePicker.setPrefWidth(255);
            Button endCalBtn3 = new Button("", AppIcons.CALENDAR.toImageView(16));
            endCalBtn3.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
            endCalBtn3.setOnAction(e -> showCustomDatePicker(endDatePicker, endCalBtn3.getScene().getWindow()));
            HBox endDateBox = new HBox(5, endDatePicker, endCalBtn3);

            Label reasonLabel = new Label("Reason for Leave:");
            reasonLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            TextArea reasonTextArea = new TextArea();
            reasonTextArea.setPromptText("Please provide details about your leave request...");
            reasonTextArea.setPrefRowCount(3);
            reasonTextArea.setPrefWidth(300);
            reasonTextArea.setWrapText(true);

            Label uploadLabel = new Label("Supporting Documents:");
            uploadLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

            Label selectedFileLabel = new Label("No file selected");
            selectedFileLabel.setFont(Font.font("Segoe UI", 12));
            selectedFileLabel.setTextFill(Color.web("#6c757d"));
            selectedFileLabel.setWrapText(true);
            selectedFileLabel.setMaxWidth(300);

            final File[] selectedFile = new File[1];

            Button uploadBtn = new Button("Attach File");
            uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;");
            uploadBtn.setOnMouseEntered(e -> uploadBtn.setStyle("-fx-background-color: #138496; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
            uploadBtn.setOnMouseExited(e -> uploadBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 15; -fx-border-radius: 5; -fx-background-radius: 5;"));
            uploadBtn.setOnAction(e -> {
                FileChooser fileChooser = new FileChooser();
                fileChooser.setTitle("Select Supporting Document");
                fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
                    new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"),
                    new FileChooser.ExtensionFilter("All Files", "*.*")
                );
                File file = fileChooser.showOpenDialog(leaveStage);
                if (file != null) {
                    selectedFile[0] = file;
                    selectedFileLabel.setText(file.getName());
                    selectedFileLabel.setTextFill(Color.web("#28a745"));
                }
            });

            HBox uploadBox = new HBox(10);
            uploadBox.setAlignment(Pos.CENTER_LEFT);
            uploadBox.getChildren().addAll(uploadBtn, selectedFileLabel);

            Button submitBtn = new Button("Submit Request");
            submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            submitBtn.setOnMouseEntered(e -> submitBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            submitBtn.setOnMouseExited(e -> submitBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            Button cancelBtn = new Button("Cancel");
            cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle("-fx-background-color: #5a6268; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            submitBtn.setOnAction(e -> {
                // Resolve leave type: pre-filled (locked) OR from ComboBox
                String leaveType = isQuickApply
                    ? preselectedType
                    : (comboRef[0] != null ? comboRef[0].getSelectionModel().getSelectedItem() : null);

                LocalDate startDate = parseDateField(startDatePicker);
                LocalDate endDate   = parseDateField(endDatePicker);
                String reason       = reasonTextArea.getText().trim();

                // Validate the leave request fields
                com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult validation = 
                    com.motorph.payroll.validation.LeaveRequestValidator.validateLeaveRequest(
                        leaveType, startDate, endDate, reason
                    );
                
                if (!validation.isValid()) {
                    showAlert("Validation Error", validation.getErrorMessage());
                    return;
                }
                
                // Show warnings if any
                if (!validation.getWarnings().isEmpty()) {
                    Alert warningAlert = new Alert(Alert.AlertType.WARNING);
                    warningAlert.setTitle("Please Review");
                    warningAlert.setHeaderText("Please note the following:");
                    warningAlert.setContentText(validation.getWarningMessage() + "\n\nDo you want to continue?");
                    warningAlert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
                    
                    if (warningAlert.showAndWait().orElse(ButtonType.NO) == ButtonType.NO) {
                        return;
                    }
                }
                
                // Validate attachment if provided
                if (selectedFile[0] != null) {
                    com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult attachmentValidation = 
                        com.motorph.payroll.validation.LeaveRequestValidator.validateAttachment(selectedFile[0].getName());
                    
                    if (!attachmentValidation.isValid()) {
                        showAlert("Attachment Error", attachmentValidation.getErrorMessage());
                        return;
                    }
                }

                long daysRequested = calculateBusinessDays(startDate, endDate);

                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirm Leave Request");
                confirm.setHeaderText("Submit Leave Request?");
                String fileAttachment = selectedFile[0] != null
                    ? "\nAttached: " + selectedFile[0].getName() : "";
                confirm.setContentText(String.format(
                    "Leave Type: %s\nDuration: %d day(s)\nFrom: %s\nTo: %s%s\n\nProceed with submission?",
                    leaveType, daysRequested, startDate, endDate, fileAttachment));

                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        LeaveType leaveTypeEnum =
                            LeaveType.fromDisplayName(leaveType);
                        com.motorph.payroll.model.LeaveRequestResult result =
                            com.motorph.payroll.service.LeaveManagementService.getInstance().applyForLeave(
                                currentUser.getUsername(), currentUser.getFullName(),
                                leaveTypeEnum, startDate, endDate,
                                (double) daysRequested, reason,
                                selectedFile[0] != null ? selectedFile[0].getName() : null
                            );
                        if (!result.isSuccess()) {
                            showAlert("Error", result.getMessage());
                            return;
                        }
                        addTransactionToHistory("Leave Request Submitted");
                        showAlert("Success", String.format(
                            "Leave request submitted!\n\nType: %s\nDays: %d\nFrom: %s\nTo: %s\n\nStatus: Sent — awaiting HR review.",
                            leaveType, daysRequested, startDate, endDate));
                        leaveStage.close();
                        
                        // Auto-refresh leave history to show the new request immediately
                        Platform.runLater(() -> {
                            try {
                                showLeaveStatusHistory();
                            } catch (Exception refreshEx) {
                                System.err.println("WARNING: Failed to auto-refresh leave history: " + refreshEx.getMessage());
                            }
                        });
                    }
                });
            });

            cancelBtn.setOnAction(e -> leaveStage.close());

            HBox buttonBox = new HBox(15);
            buttonBox.setAlignment(Pos.CENTER_RIGHT);
            buttonBox.setPadding(new Insets(10, 0, 0, 0));
            buttonBox.getChildren().addAll(cancelBtn, submitBtn);

            layout.getChildren().addAll(
                titleLabel,
                employeeInfo,
                new Separator(),
                typeLabel, leaveTypeControl,
                startDateLabel, startDateBox,
                endDateLabel, endDateBox,
                reasonLabel, reasonTextArea,
                uploadLabel, uploadBox,
                buttonBox);

            Scene scene = new Scene(layout);
            leaveStage.setScene(scene);
            leaveStage.show();

        } catch (Exception e) {
            showAlert("Error", "Could not open Leave Request form: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Open Attendance View module with Clock In/Clock Out, Lunch Break, Overbreak Tracking,
     * DB persistence, overtime column, coloured status text, and minimize-button support.
     */
    private void openAttendanceView() {
        try {
            // Ensure the DB table has the unique key and extra columns
            db.ensureAttendanceUniqueConstraint();

            // No owner / modality: required so Windows enables the minimize button
            Stage attendanceStage = new Stage();
            attendanceStage.initStyle(javafx.stage.StageStyle.DECORATED);
            attendanceStage.setTitle("Attendance - MotorPH");
            attendanceStage.setWidth(900);
            attendanceStage.setHeight(840);
            attendanceStage.setResizable(false);

            VBox layout = new VBox(15);
            layout.setPadding(new Insets(25));
            layout.setAlignment(Pos.TOP_CENTER);
            layout.setStyle("-fx-background-color: linear-gradient(to bottom, #f8f9fa, #e9ecef);");

            Label titleLabel = new Label("Attendance Tracking");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            Label dateTimeLabel = new Label();
            dateTimeLabel.setFont(Font.font("Segoe UI", 13));
            dateTimeLabel.setTextFill(Color.web("#008080"));

            Label statusLabel = new Label("Status: Not Clocked In");
            statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
            statusLabel.setTextFill(Color.web("#dc3545"));

            Label durationLabel = new Label("Session: 00:00:00");
            durationLabel.setFont(Font.font("Segoe UI", 16));
            durationLabel.setTextFill(Color.web("#495057"));

            Label overbreakLabel = new Label("");
            overbreakLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            overbreakLabel.setTextFill(Color.web("#dc3545"));
            overbreakLabel.setWrapText(true);

            Label lunchTimerLabel = new Label("");
            lunchTimerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

            Separator separator = new Separator();
            separator.setStyle("-fx-background-color: #dee2e6;");
            VBox.setMargin(separator, new Insets(8, 0, 8, 0));

            HBox buttonContainer = new HBox(20);
            buttonContainer.setAlignment(Pos.CENTER);
            buttonContainer.setPadding(new Insets(20));
            buttonContainer.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);");

            Button clockInBtn = new Button("Clock In");
            clockInBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            clockInBtn.setPrefWidth(150);
            clockInBtn.setPrefHeight(45);
            clockInBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-background-radius: 8;");

            Button clockOutBtn = new Button("Clock Out");
            clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            clockOutBtn.setPrefWidth(150);
            clockOutBtn.setPrefHeight(45);
            clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-background-radius: 8;");
            clockOutBtn.setDisable(true);

            Button lunchBtn = new Button("Start Lunch");
            lunchBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            lunchBtn.setPrefWidth(150);
            lunchBtn.setPrefHeight(45);
            lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
            lunchBtn.setDisable(true);

            buttonContainer.getChildren().addAll(clockInBtn, lunchBtn, clockOutBtn);

            GridPane recordBox = new GridPane();
            recordBox.setPadding(new Insets(15));
            recordBox.setHgap(15);
            recordBox.setVgap(12);
            recordBox.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #dee2e6; -fx-border-radius: 8;");
            recordBox.setMaxWidth(800);

            Label recordTitle = new Label("Today's Record");
            recordTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            recordTitle.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(recordTitle, 0, 0, 4, 1);

            Label clockInLabel = new Label("Clock In:");
            clockInLabel.setFont(Font.font("Segoe UI", 13));
            clockInLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(clockInLabel, 0, 1);

            Label clockInRecord = new Label("00:00:00");
            clockInRecord.setFont(Font.font("Consolas", 13));
            clockInRecord.setTextFill(Color.web("#28a745"));
            GridPane.setConstraints(clockInRecord, 1, 1);

            Label spacerLabel = new Label("               ");
            GridPane.setConstraints(spacerLabel, 2, 1);

            Label lunchStartLabel = new Label("Lunch Start:");
            lunchStartLabel.setFont(Font.font("Segoe UI", 13));
            lunchStartLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(lunchStartLabel, 3, 1);

            Label lunchStartRecord = new Label("00:00:00");
            lunchStartRecord.setFont(Font.font("Consolas", 13));
            lunchStartRecord.setTextFill(Color.web("#ffc107"));
            GridPane.setConstraints(lunchStartRecord, 4, 1);

            Label clockOutLabel = new Label("Clock Out:");
            clockOutLabel.setFont(Font.font("Segoe UI", 13));
            clockOutLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(clockOutLabel, 0, 2);

            Label clockOutRecord = new Label("00:00:00");
            clockOutRecord.setFont(Font.font("Consolas", 13));
            clockOutRecord.setTextFill(Color.web("#dc3545"));
            GridPane.setConstraints(clockOutRecord, 1, 2);

            Label lunchEndLabel = new Label("Lunch End:");
            lunchEndLabel.setFont(Font.font("Segoe UI", 13));
            lunchEndLabel.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(lunchEndLabel, 3, 2);

            Label lunchEndRecord = new Label("00:00:00");
            lunchEndRecord.setFont(Font.font("Consolas", 13));
            lunchEndRecord.setTextFill(Color.web("#17a2b8"));
            GridPane.setConstraints(lunchEndRecord, 4, 2);

            Label overbreakLabelRow = new Label("Overbreak:");
            overbreakLabelRow.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            overbreakLabelRow.setTextFill(Color.web("#495057"));
            GridPane.setConstraints(overbreakLabelRow, 0, 3);

            Label overbreakRecord = new Label("00:00:00");
            overbreakRecord.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
            overbreakRecord.setTextFill(Color.web("#dc3545"));
            GridPane.setConstraints(overbreakRecord, 1, 3);

            recordBox.getChildren().addAll(recordTitle,
                clockInLabel, clockInRecord, spacerLabel, lunchStartLabel, lunchStartRecord,
                clockOutLabel, clockOutRecord, lunchEndLabel, lunchEndRecord,
                overbreakLabelRow, overbreakRecord);

            // String[10]: [0]=Date display, [1]=In (12-hr), [2]=Lunch, [3]=Out (12-hr),
            //             [4]=Net Hrs, [5]=OT Hrs, [6]=Late (HH:MM:SS), [7]=Overbreak,
            //             [8]=Status, [9]=Raw ISO date
            Label historyTitle = new Label("Attendance History  (double-click Late / Overtime rows to add a note)");
            historyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            historyTitle.setTextFill(Color.web("#495057"));
            VBox.setMargin(historyTitle, new Insets(10, 0, 4, 0));

            TableView<String[]> historyTable = new TableView<>();
            historyTable.setPrefHeight(220);
            historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            // Remove the blue focus ring (looks unprofessional)
            historyTable.setStyle(
                "-fx-border-color: #dee2e6; -fx-border-radius: 5; " +
                "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");

            TableColumn<String[], String> dateCol = new TableColumn<>("Date");
            dateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
            dateCol.setPrefWidth(95);

            TableColumn<String[], String> inCol = new TableColumn<>("In");
            inCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
            inCol.setPrefWidth(88);

            TableColumn<String[], String> lunchCol = new TableColumn<>("Lunch");
            lunchCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
            lunchCol.setPrefWidth(50);

            TableColumn<String[], String> outCol = new TableColumn<>("Out");
            outCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
            outCol.setPrefWidth(88);

            TableColumn<String[], String> hoursCol = new TableColumn<>("Net Hrs");
            hoursCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
            hoursCol.setPrefWidth(55);

            TableColumn<String[], String> otCol = new TableColumn<>("OT Hrs");
            otCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
            otCol.setPrefWidth(55);

            // Late duration column: HH:MM:SS (how far past 08:00:00 the employee clocked in)
            TableColumn<String[], String> lateCol = new TableColumn<>("Late");
            lateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
            lateCol.setPrefWidth(62);
            lateCol.setCellFactory(col -> new TableCell<String[], String>() {
                @Override protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null || "--".equals(item)) { setText(null); setStyle(""); }
                    else { setText(item); setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;"); }
                }
            });

            TableColumn<String[], String> overbreakCol = new TableColumn<>("Overbreak");
            overbreakCol.setCellValueFactory(d -> { String[] r = d.getValue(); if (r.length <= 7) { System.err.println("SHORT ROW[overbreakCol] len=" + r.length + " row=" + java.util.Arrays.toString(r)); return new javafx.beans.property.SimpleStringProperty(""); } return new javafx.beans.property.SimpleStringProperty(r[7]); });
            overbreakCol.setPrefWidth(68);

            // Status column: index [8], colour-coded, no Undertime
            TableColumn<String[], String> statusCol = new TableColumn<>("Status");
            statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));
            statusCol.setPrefWidth(105);
            statusCol.setCellFactory(col -> new TableCell<String[], String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if (item.contains("Late") && (item.contains("Overtime") || item.contains("OT"))) {
                            setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;"); // red (late takes priority)
                        } else if (item.contains("Late")) {
                            setStyle("-fx-text-fill: #dc3545; -fx-font-weight: bold;");
                        } else if (item.contains("Overtime") || item.contains("OT")) {
                            setStyle("-fx-text-fill: #0ea5e9; -fx-font-weight: bold;"); // sky blue
                        } else if (item.contains("Complete")) {
                            setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
                        } else {
                            setStyle("-fx-text-fill: #6c757d;");
                        }
                    }
                }
            });

            historyTable.getColumns().addAll(dateCol, inCol, lunchCol, outCol, hoursCol, otCol, lateCol, overbreakCol, statusCol);

            String empId = currentUser.getEmployeeId();
            LocalDate today = LocalDate.now();
            List<Map<String, Object>> dbHistory = db.getAttendanceHistory(empId, 30);
            for (Map<String, Object> row : dbHistory) {
                try {
                    historyTable.getItems().add(attendanceDbRowToDisplay(row));
                } catch (Exception rowEx) {
                    System.err.println("attendanceDbRowToDisplay error (row skipped): " + rowEx.getMessage());
                    System.err.println("Error in " + getClass().getSimpleName() + ": " + rowEx.getMessage());
                }
            }
            if (historyTable.getItems().isEmpty()) {
                // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
                historyTable.getItems().add(new String[]{
                    today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                    "--", "--", "--", "--", "--", "--", "--", "No entries yet", today.toString()
                });
            }

            final LocalTime[] clockInTime    = new LocalTime[1];
            final LocalTime[] clockOutTime   = new LocalTime[1];
            final LocalTime[] lunchStartTime = new LocalTime[1];
            final LocalTime[] lunchEndTime   = new LocalTime[1];
            final boolean[]   isOnLunch      = {false};
            final boolean[]   isClockedIn    = {false};
            final Duration[]  overbreakDuration = {Duration.ZERO};

            final long      STD_LUNCH_MIN = 60L;
            final LocalTime STD_START     = LocalTime.of(8, 0, 0);

            for (Map<String, Object> row : dbHistory) {
                java.sql.Date rowSqlDate = (java.sql.Date) row.get("date");
                if (rowSqlDate == null || !rowSqlDate.toLocalDate().equals(today)) continue;

                java.sql.Time dbIn         = (java.sql.Time) row.get("time_in");
                java.sql.Time dbOut        = (java.sql.Time) row.get("time_out");
                java.sql.Time dbLunchStart = (java.sql.Time) row.get("break_out");
                java.sql.Time dbLunchEnd   = (java.sql.Time) row.get("break_in");
                java.sql.Time dbOverbreak  = (java.sql.Time) row.get("over_break");

                final DateTimeFormatter R12H = DateTimeFormatter.ofPattern("hh:mm:ss a");
                if (dbIn != null) {
                    clockInTime[0] = dbIn.toLocalTime();
                    isClockedIn[0] = true;
                    clockInRecord.setText(clockInTime[0].format(R12H));
                    clockInBtn.setDisable(true);
                    clockOutBtn.setDisable(false);
                    lunchBtn.setDisable(false);
                    boolean isLate = clockInTime[0].isAfter(STD_START);
                    statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
                    statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));
                }
                if (dbLunchStart != null) {
                    lunchStartTime[0] = dbLunchStart.toLocalTime();
                    lunchStartRecord.setText(lunchStartTime[0].format(R12H));
                }
                if (dbLunchEnd != null) {
                    lunchEndTime[0] = dbLunchEnd.toLocalTime();
                    lunchEndRecord.setText(lunchEndTime[0].format(R12H));
                    if (dbOverbreak != null) {
                        Duration ob = Duration.between(LocalTime.MIDNIGHT, dbOverbreak.toLocalTime());
                        overbreakDuration[0] = ob;
                        if (ob.toMinutes() > 0) {
                            overbreakRecord.setText(String.format("%02d:%02d:%02d",
                                ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
                        }
                    }
                }
                if (dbOut != null) {
                    clockOutTime[0] = dbOut.toLocalTime();
                    clockOutRecord.setText(clockOutTime[0].format(R12H));
                    clockOutBtn.setDisable(true);
                    lunchBtn.setDisable(true);
                    statusLabel.setText("Status: Clocked Out");
                    statusLabel.setTextFill(Color.web("#6c757d"));
                }
                break;
            }

            // Mandatory lunch rule: always deduct at least STD_LUNCH_MIN even if
            // employee returns early; the "missing" minutes are NOT working time.
            javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                    dateTimeLabel.setText(java.time.LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy - hh:mm:ss a")));

                    if (isClockedIn[0] && clockOutTime[0] == null) {
                        LocalTime nowTime = LocalTime.now();
                        Duration session  = Duration.between(clockInTime[0], nowTime);

                        // Completed lunch: deduct max(actual, 60 min mandatory)
                        long completedLunchMin = 0L;
                        if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                            long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                            completedLunchMin = Math.max(actual, STD_LUNCH_MIN);
                        }
                        Duration net = session.minusMinutes(completedLunchMin);
                        if (net.isNegative()) net = Duration.ZERO;

                        // Live lunch timer while on break
                        if (isOnLunch[0]) {
                            Duration liveL = Duration.between(lunchStartTime[0], nowTime);
                            long lunchMin  = liveL.toMinutes();
                            long remaining = STD_LUNCH_MIN - lunchMin;
                            if (remaining > 0) {
                                lunchTimerLabel.setText(String.format(
                                    "🍽 LUNCH: %02d:%02d:%02d (%d min remaining)",
                                    liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), remaining));
                                lunchTimerLabel.setTextFill(Color.web("#17a2b8"));
                            } else {
                                lunchTimerLabel.setText(String.format(
                                    "⚠ OVERBREAK: %02d:%02d:%02d (%d min over limit)",
                                    liveL.toHours(), liveL.toMinutesPart(), liveL.toSecondsPart(), -remaining));
                                lunchTimerLabel.setTextFill(Color.web("#dc3545"));
                            }
                        } else {
                            lunchTimerLabel.setText("");
                        }

                        // Overbreak warning banner (after lunch ends)
                        if (lunchStartTime[0] != null && lunchEndTime[0] != null) {
                            long actual = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                            if (actual > STD_LUNCH_MIN) {
                                overbreakLabel.setText(String.format(
                                    "⚠ OVERBREAK DEDUCTED: %d min from working hours", actual - STD_LUNCH_MIN));
                                overbreakLabel.setTextFill(Color.web("#dc3545"));
                            } else {
                                overbreakLabel.setText("");
                            }
                        }

                        durationLabel.setText(String.format("Session: %02d:%02d:%02d",
                            net.toHours(), net.toMinutesPart(), net.toSecondsPart()));
                    }
                })
            );
            timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
            timeline.play();

            clockInBtn.setOnAction(e -> {
                clockInTime[0] = LocalTime.now();
                isClockedIn[0] = true;
                final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
                String timeStr = clockInTime[0].format(FMT12);
                clockInRecord.setText(timeStr);

                boolean isLate = clockInTime[0].isAfter(STD_START);
                statusLabel.setText("Status: " + (isLate ? "Late (Clocked In)" : "Clocked In"));
                statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : "#28a745"));

                // Late duration for the new column
                String lateStr = "--";
                if (isLate) {
                    Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                    lateStr = String.format("%02d:%02d:%02d",
                        lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
                }

                clockInBtn.setDisable(true);
                clockOutBtn.setDisable(false);
                lunchBtn.setDisable(false);

                db.saveAttendanceRecord(empId, today, clockInTime[0], null, null, null, null);

                // Update or insert the today row in the history table
                // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
                boolean updated = false;
                for (int i = 0; i < historyTable.getItems().size(); i++) {
                    String[] r = historyTable.getItems().get(i);
                    if (r.length >= 10 && today.toString().equals(r[9])) {
                        r[1] = timeStr;
                        r[6] = lateStr;
                        r[8] = isLate ? "Late (In Progress)" : "In Progress";
                        historyTable.getItems().set(i, r);
                        updated = true;
                        break;
                    }
                }
                if (!updated) {
                    historyTable.getItems().removeIf(r -> r.length >= 9 && "No entries yet".equals(r[8]));
                    String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                    historyTable.getItems().add(0, new String[]{
                        todayDisp, timeStr, "--", "--", "--", "--", lateStr, "--",
                        isLate ? "Late (In Progress)" : "In Progress", today.toString()
                    });
                }
                historyTable.refresh();
                addTransactionToHistory("Clocked In");
                showAlert("Clock In", "You have successfully clocked in at " + timeStr);
            });

            lunchBtn.setOnAction(e -> {
                if (!isOnLunch[0]) {
                    lunchStartTime[0] = LocalTime.now();
                    isOnLunch[0] = true;
                    String timeStr = lunchStartTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                    lunchStartRecord.setText(timeStr);

                    lunchBtn.setText("End Lunch Break");
                    lunchBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white; -fx-background-radius: 8;");
                    statusLabel.setText("Status: On Lunch Break");
                    statusLabel.setTextFill(Color.web("#ffc107"));
                    clockOutBtn.setDisable(true);
                    lunchTimerLabel.setText("🍽 LUNCH STARTED — 60:00 remaining");
                    lunchTimerLabel.setTextFill(Color.web("#17a2b8"));

                    db.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], null, null);
                    showAlert("Lunch Break", "Lunch break started at " + timeStr +
                        "\n\nNote: 1 hour limit. Excess will be tagged as overbreak.");
                } else {
                    lunchEndTime[0] = LocalTime.now();
                    isOnLunch[0] = false;
                    String timeStr = lunchEndTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
                    lunchEndRecord.setText(timeStr);

                    long actualLunchMin = Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes();
                    Duration ob = Duration.ZERO;
                    if (actualLunchMin > STD_LUNCH_MIN) {
                        ob = Duration.ofMinutes(actualLunchMin - STD_LUNCH_MIN);
                        long overH = ob.toHours();
                        long overM = ob.toMinutesPart();
                        overbreakRecord.setText(String.format("%02d:%02d:00", overH, overM));
                        overbreakDuration[0] = ob;

                        Alert alert = new Alert(Alert.AlertType.WARNING);
                        alert.setTitle("Overbreak Warning");
                        alert.setHeaderText("Lunch Break Exceeded 1 Hour Limit");
                        alert.setContentText(String.format(
                            "Lunch Duration: %02d:%02d\nAllowed: 1:00\nOverbreak: %02d:%02d\n\n" +
                            "The overbreak time will be deducted from your working hours.",
                            actualLunchMin / 60, actualLunchMin % 60, overH, overM));
                        alert.showAndWait();
                    } else {
                        overbreakDuration[0] = Duration.ZERO;
                        overbreakRecord.setText("00:00:00");
                    }

                    lunchTimerLabel.setText("");
                    lunchBtn.setText("Start Lunch Break");
                    lunchBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #212529; -fx-background-radius: 8;");
                    statusLabel.setText("Status: Clocked In");
                    statusLabel.setTextFill(Color.web("#28a745"));
                    clockOutBtn.setDisable(false);

                    LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
                    db.saveAttendanceRecord(empId, today, clockInTime[0], null, lunchStartTime[0], lunchEndTime[0], obTime);

                    // Update lunch column in today's row: index [2], raw date now at [9]
                    String lunchStr = String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60);
                    for (int i = 0; i < historyTable.getItems().size(); i++) {
                        String[] r = historyTable.getItems().get(i);
                        if (r.length >= 10 && today.toString().equals(r[9])) {
                            r[2] = lunchStr;
                            historyTable.getItems().set(i, r);
                            break;
                        }
                    }
                    historyTable.refresh();
                }
            });

            clockOutBtn.setOnAction(e -> {
                clockOutTime[0] = LocalTime.now();
                final DateTimeFormatter FMT12 = DateTimeFormatter.ofPattern("hh:mm:ss a");
                String timeStr = clockOutTime[0].format(FMT12);
                clockOutRecord.setText(timeStr);

                // Net = gross − max(actual_lunch, 60 min mandatory)
                Duration gross = Duration.between(clockInTime[0], clockOutTime[0]);
                long actualLunchMin = (lunchStartTime[0] != null && lunchEndTime[0] != null)
                    ? Duration.between(lunchStartTime[0], lunchEndTime[0]).toMinutes() : 0L;
                long effectiveLunchMin = Math.max(actualLunchMin, STD_LUNCH_MIN);
                Duration net = gross.minusMinutes(effectiveLunchMin);
                if (net.isNegative()) net = Duration.ZERO;

                long   netH     = net.toHours();
                long   netM     = net.toMinutesPart();
                double netHours = netH + netM / 60.0;
                double otHours  = Math.max(0.0, netHours - 8.0);

                // Late duration (how far past 08:00:00 the employee clocked in)
                boolean isLate = clockInTime[0].isAfter(STD_START);
                boolean isOT   = otHours > 0.001;
                String lateStr = "--";
                if (isLate) {
                    Duration lateDur = Duration.between(STD_START, clockInTime[0]);
                    lateStr = String.format("%02d:%02d:%02d",
                        lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
                }

                // Status (no Undertime): employees working < 8 h are just "Complete"
                String status;
                if      (isLate && isOT) status = "Late + Overtime";
                else if (isLate)         status = "Late";
                else if (isOT)           status = "Overtime";
                else                     status = "Complete";

                statusLabel.setText("Status: " + status);
                statusLabel.setTextFill(Color.web(isLate ? "#dc3545" : isOT ? "#0ea5e9" : "#16a34a"));

                clockOutBtn.setDisable(true);
                lunchBtn.setDisable(true);
                timeline.stop();

                Duration ob      = overbreakDuration[0];
                LocalTime obTime = ob.toMinutes() > 0 ? LocalTime.MIDNIGHT.plusMinutes(ob.toMinutes()) : null;
                db.saveAttendanceRecord(empId, today,
                    clockInTime[0], clockOutTime[0], lunchStartTime[0], lunchEndTime[0], obTime);

                addTransactionToHistory("Clocked Out");

                // Update today's history row with final data
                // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
                for (int i = 0; i < historyTable.getItems().size(); i++) {
                    String[] r = historyTable.getItems().get(i);
                    if (r.length >= 10 && today.toString().equals(r[9])) {
                        String todayDisp = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
                        String inTime    = clockInTime[0].format(FMT12);
                        String outTime   = clockOutTime[0].format(FMT12);
                        String lunchStr  = actualLunchMin > 0
                            ? String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60) : "--";
                        String netStr    = String.format("%02d:%02d", netH, netM);
                        String otStr     = otHours > 0.001 ? String.format("%.2f", otHours) : "--";
                        String obStr     = ob.toMinutes() > 0
                            ? String.format("%02d:%02d:%02d", ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()) : "--";
                        historyTable.getItems().set(i, new String[]{
                            todayDisp, inTime, lunchStr, outTime, netStr, otStr, lateStr, obStr, status, today.toString()
                        });
                        break;
                    }
                }
                historyTable.refresh();

                StringBuilder msg = new StringBuilder();
                msg.append("Clocked out at ").append(timeStr).append("\n\n");
                msg.append("Net Working Hours: ").append(String.format("%02d:%02d", netH, netM)).append("\n");
                msg.append("Status: ").append(status).append("\n");
                if (otHours > 0.001) msg.append(String.format("Overtime: %.2f hrs\n", otHours));
                if (ob.toMinutes() > 0)
                    msg.append(String.format("Overbreak Deducted: %02d:%02d:%02d",
                        ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart()));
                showAlert("Clock Out", msg.toString());
            });

            // Double-click: note dialog for Late / Overtime / Overbreak rows
            historyTable.setOnMouseClicked(mouseEvent -> {
                if (mouseEvent.getClickCount() != 2) return;
                String[] sel = historyTable.getSelectionModel().getSelectedItem();
                if (sel == null || sel.length < 10) return;
                String rowStatus = sel[8]; // status is now at index 8
                boolean needsNote = rowStatus.contains("Late")
                    || rowStatus.contains("Overtime") || rowStatus.contains("OT")
                    || rowStatus.contains("Overbreak");
                if (!needsNote) return;
                try {
                    LocalDate noteDate = LocalDate.parse(sel[9]); // raw ISO date now at index 9
                    showAttendanceNoteDialog(empId, noteDate, rowStatus, sel[0]);
                } catch (Exception ex) { /* ignore unparseable dates */ }
            });

            Button closeBtn = new Button("Close");
            closeBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 8 25; -fx-background-radius: 5;");
            closeBtn.setOnAction(e -> attendanceStage.close());

            layout.getChildren().addAll(
                titleLabel, dateTimeLabel, separator,
                statusLabel, durationLabel, lunchTimerLabel, overbreakLabel,
                buttonContainer, recordBox,
                historyTitle, historyTable,
                closeBtn);

            Scene scene = new Scene(layout);
            attendanceStage.setScene(scene);
            attendanceStage.show();

        } catch (Exception e) {
            showAlert("Error", "Could not open Attendance: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Convert a DB row map (from getAttendanceHistory) to the String[10] display array used by
     * the history TableView:
     *   [0]=Date display  [1]=In (12-hr)   [2]=Lunch duration  [3]=Out (12-hr)
     *   [4]=Net Hrs       [5]=OT Hrs        [6]=Late (HH:MM:SS) [7]=Overbreak
     *   [8]=Status        [9]=Raw ISO date  (hidden key)
     *
     * Clock-in / clock-out are formatted in 12-hour time (hh:mm:ss a).
     * Durations (Lunch, Net, OT, Late, Overbreak) use HH:MM or HH:MM:SS.
     * Net hours uses the mandatory 60-min lunch rule: effectiveLunch = max(actual, 60 min).
     * "Undertime" is not used as a status; employees working less than 8 h are just "Complete".
     */
    private String[] attendanceDbRowToDisplay(Map<String, Object> row) {
        final long      STD_LUNCH_MIN = 60L;
        final LocalTime STD_START     = LocalTime.of(8, 0, 0);
        final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm:ss a");

        java.sql.Date sqlDate       = (java.sql.Date) row.get("date");
        java.sql.Time sqlIn         = (java.sql.Time) row.get("time_in");
        java.sql.Time sqlOut        = (java.sql.Time) row.get("time_out");
        java.sql.Time sqlLunchStart = (java.sql.Time) row.get("break_out");
        java.sql.Time sqlLunchEnd   = (java.sql.Time) row.get("break_in");
        java.sql.Time sqlOb         = (java.sql.Time) row.get("over_break");

        String rawDate  = sqlDate != null ? sqlDate.toLocalDate().toString() : "";
        String dispDate = sqlDate != null
            ? sqlDate.toLocalDate().format(DateTimeFormatter.ofPattern("MMMM d, yyyy")) : "--";

        // Clock-in / clock-out displayed in 12-hour format with seconds
        String inStr  = sqlIn  != null ? sqlIn.toLocalTime().format(TIME_12H)  : "--";
        String outStr = sqlOut != null ? sqlOut.toLocalTime().format(TIME_12H) : "--";

        // Actual lunch duration (guard against legacy rows where break times are reversed)
        long   actualLunchMin = 0L;
        String lunchStr       = "--";
        if (sqlLunchStart != null && sqlLunchEnd != null) {
            long raw = Duration.between(sqlLunchStart.toLocalTime(), sqlLunchEnd.toLocalTime()).toMinutes();
            actualLunchMin = Math.max(0L, raw); // clamp: reversed legacy data must not produce negative display
            if (actualLunchMin > 0) {
                lunchStr = String.format("%02d:%02d", actualLunchMin / 60, actualLunchMin % 60);
            }
        }

        // Overbreak duration: HH:MM:SS
        String obStr = "--";
        if (sqlOb != null) {
            LocalTime obTime = sqlOb.toLocalTime();
            if (!obTime.equals(LocalTime.MIDNIGHT)) {
                Duration ob = Duration.between(LocalTime.MIDNIGHT, obTime);
                obStr = String.format("%02d:%02d:%02d", ob.toHours(), ob.toMinutesPart(), ob.toSecondsPart());
            }
        }

        // Late duration: HH:MM:SS (how far past 08:00:00 the employee clocked in)
        String lateStr = "--";
        if (sqlIn != null) {
            LocalTime inTime = sqlIn.toLocalTime();
            if (inTime.isAfter(STD_START)) {
                Duration lateDur = Duration.between(STD_START, inTime);
                lateStr = String.format("%02d:%02d:%02d",
                    lateDur.toHours(), lateDur.toMinutesPart(), lateDur.toSecondsPart());
            }
        }

        // Net hours and status (no Undertime: employees working < 8 h are "Complete")
        String netStr = "--";
        String otStr  = "--";
        String status = "--";

        if (sqlIn != null && sqlOut != null) {
            Duration gross          = Duration.between(sqlIn.toLocalTime(), sqlOut.toLocalTime());
            long     effectiveLunch = Math.max(actualLunchMin, STD_LUNCH_MIN);
            Duration net            = gross.minusMinutes(effectiveLunch);
            if (net.isNegative()) net = Duration.ZERO;

            long   netH     = net.toHours();
            long   netM     = net.toMinutesPart();
            double netHours = netH + netM / 60.0;
            double otHours  = Math.max(0.0, netHours - 8.0);

            netStr = String.format("%02d:%02d", netH, netM);
            otStr  = otHours > 0.001 ? String.format("%.2f", otHours) : "--";

            boolean isLate = sqlIn.toLocalTime().isAfter(STD_START);
            boolean isOT   = otHours > 0.001;

            if      (isLate && isOT) status = "Late + Overtime";
            else if (isLate)         status = "Late";
            else if (isOT)           status = "Overtime";
            else                     status = "Complete";

        } else if (sqlIn != null) {
            boolean isLate = sqlIn.toLocalTime().isAfter(STD_START);
            status = isLate ? "Late (In Progress)" : "In Progress";
        }

        // [0]date [1]in [2]lunch [3]out [4]net [5]ot [6]late [7]ob [8]status [9]rawDate
        return new String[]{dispDate, inStr, lunchStr, outStr, netStr, otStr, lateStr, obStr, status, rawDate};
    }

    /**
     * Modal dialog that prompts the employee to type an explanatory note for a
     * Late / Overtime / Undertime / Overbreak attendance record.
     * The existing note (if any) is pre-loaded from the DB.
     */
    private void showAttendanceNoteDialog(String empId, LocalDate date, String status, String displayDate) {
        Stage noteStage = new Stage();
        noteStage.initModality(Modality.APPLICATION_MODAL);
        noteStage.setTitle("Attendance Note — " + displayDate);
        noteStage.setWidth(480);
        noteStage.setHeight(340);
        noteStage.setResizable(false);

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f8f9fa;");

        Label heading = new Label("Attendance Note Required");
        heading.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        heading.setTextFill(Color.web("#2c3e50"));

        Label subheading = new Label(displayDate + "  —  " + status);
        subheading.setFont(Font.font("Segoe UI", 13));
        subheading.setTextFill(Color.web("#6c757d"));

        Label instruction = new Label("Please provide a brief explanation for this attendance record:");
        instruction.setFont(Font.font("Segoe UI", 12));
        instruction.setTextFill(Color.web("#495057"));
        instruction.setWrapText(true);

        TextArea noteArea = new TextArea();
        noteArea.setPromptText("Enter your explanation here...");
        noteArea.setWrapText(true);
        noteArea.setPrefHeight(110);
        noteArea.setFont(Font.font("Segoe UI", 13));
        noteArea.setStyle(
            "-fx-border-color: #ced4da; -fx-border-radius: 5; -fx-background-radius: 5; " +
            "-fx-focus-color: #008080; -fx-faint-focus-color: rgba(0,128,128,0.1);");

        // Pre-load any existing note from DB
        try {
            List<Map<String, Object>> rows = db.getAttendanceHistory(empId, 60);
            for (Map<String, Object> r : rows) {
                java.sql.Date d = (java.sql.Date) r.get("date");
                if (d != null && d.toLocalDate().equals(date)) {
                    String existing = (String) r.get("notes");
                    if (existing != null && !existing.isBlank()) {
                        noteArea.setText(existing);
                    }
                    break;
                }
            }
        } catch (Exception ignored) { System.err.println("Ignored exception: " + ignored.getMessage()); }

        HBox btnRow = new HBox(10);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 8 20; -fx-background-radius: 5;");
        cancelBtn.setOnAction(ev -> noteStage.close());

        Button saveBtn = new Button("Save Note");
        saveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 8 20; -fx-background-radius: 5;");
        saveBtn.setOnAction(ev -> {
            String text = noteArea.getText().trim();
            if (text.isEmpty()) {
                showAlert("Validation", "Please enter a note before saving.");
                return;
            }
            boolean ok = db.saveAttendanceNote(empId, date, text);
            if (ok) {
                showAlert("Saved", "Note saved successfully.");
                noteStage.close();
            } else {
                showAlert("Error", "Could not save note. Please try again.");
            }
        });

        btnRow.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(heading, subheading, instruction, noteArea, btnRow);

        Scene scene = new Scene(root);
        noteStage.setScene(scene);
        noteStage.show();
    }

    /**
     * Open Benefits View module
     */
    private void openBenefitsView() {
        showAlert("Benefits", "Your Benefits:\n\n• Rice Subsidy: ₱1,500/month\n• Clothing Allowance: ₱1,000/month\n• Phone Allowance: ₱1,000/month\n• Health Insurance: Active\n• Pag-IBIG: Active\n• PhilHealth: Active\n• SSS: Active");
    }
    
    /**
     * Open Help View module
     */
    private void openHelpView() {
        showAlert("Help & Support", "MotorPH Payroll System Help\n\nFor assistance, please contact:\n\nHR Department: hr@motorph.com\nIT Support: support@motorph.com\n\nPhone: (02) 8123-4567");
    }
    
    /**
     * Open Employee Management module (HR)
     */
    private void openEmployeeManagement() {
        try {
            Stage empStage = new Stage();
            empStage.setTitle("Employee Management - MotorPH");
            empStage.setWidth(1000);
            empStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Employee Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox searchBox = new HBox(10);
            searchBox.setAlignment(Pos.CENTER_LEFT);
            TextField searchField = new TextField();
            searchField.setPromptText("Search by name, ID, or department...");
            searchField.setPrefWidth(400);
            Button searchBtn = new Button("Search");
            searchBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
            searchBox.getChildren().addAll(new Label("Search:"), searchField, searchBtn);

            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER_LEFT);
            Button addEmpBtn = new Button("+ Add Employee");
            addEmpBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            Button editBtn = new Button("Edit");
            Button deleteBtn = new Button("Delete");
            deleteBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white;");
            Button exportBtn = new Button("Export to CSV");
            exportBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white;");
            actionBox.getChildren().addAll(addEmpBtn, editBtn, deleteBtn, exportBtn);

            TableView<String> empTable = new TableView<>();
            empTable.setPrefHeight(450);

            TableColumn<String, String> idCol = new TableColumn<>("Employee ID");
            TableColumn<String, String> nameCol = new TableColumn<>("Name");
            nameCol.setPrefWidth(200);
            TableColumn<String, String> deptCol = new TableColumn<>("Department");
            TableColumn<String, String> posCol = new TableColumn<>("Position");
            TableColumn<String, String> statusCol = new TableColumn<>("Status");
            empTable.getColumns().addAll(idCol, nameCol, deptCol, posCol, statusCol);

            empTable.getItems().addAll("10001 - Juan Dela Cruz - IT - Developer - Active",
                "10002 - Maria Santos - HR - Specialist - Active",
                "10003 - Pedro Reyes - Finance - Analyst - Active");

            addEmpBtn.setOnAction(e -> {
                showAlert("Add Employee", "Employee creation form would open here.\n\nFields:\n- Personal Information\n- Employment Details\n- Department Assignment\n- Salary Grade");
            });

            exportBtn.setOnAction(e -> {
                if (empTable.getItems().isEmpty()) {
                    showAlert("No Data", "No employee data to export.");
                    return;
                }
                java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                    empStage, "Save Employee List",
                    "employee_list_" + java.time.LocalDate.now().toString().replace("-", "") + ".csv");
                if (file == null) return;
                try {
                    StringBuilder csv = new StringBuilder();
                    csv.append("Employee ID,Name,Department,Position,Status\n");
                    for (String row : empTable.getItems()) {
                        csv.append(row.replace(" - ", ",")).append("\n");
                    }
                    com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                    showAlert("Export Successful", "Employee list saved to:\n" + file.getAbsolutePath());
                } catch (Exception ex) {
                    showAlert("Export Failed", "Could not save file: " + ex.getMessage());
                }
            });
            
            layout.getChildren().addAll(titleLabel, searchBox, actionBox, empTable);
            
            Scene scene = new Scene(layout);
            empStage.setScene(scene);
            empStage.show();
            
        } catch (Exception e) {
            showAlert("Error", "Could not open Employee Management: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Open Attendance Tracking module (HR)
     */
    private void openAttendanceTracking() {
        try {
            Stage attStage = new Stage();
            attStage.setTitle("Attendance Tracking - MotorPH");
            attStage.setWidth(1000);
            attStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Attendance Tracking");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox filterBox = new HBox(10);
            filterBox.setAlignment(Pos.CENTER_LEFT);
            TextField fromDate = new TextField();
            fromDate.setEditable(false);
            fromDate.setPromptText("From");
            fromDate.setPrefWidth(100);
            Button fromCalBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
            fromCalBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
            fromCalBtn.setOnAction(e -> showCustomDatePicker(fromDate, fromCalBtn.getScene().getWindow()));
            TextField toDate = new TextField();
            toDate.setEditable(false);
            toDate.setPromptText("To");
            toDate.setPrefWidth(100);
            Button toCalBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
            toCalBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 4 6;");
            toCalBtn.setOnAction(e -> showCustomDatePicker(toDate, toCalBtn.getScene().getWindow()));
            ComboBox<String> deptCombo = new ComboBox<>();
            deptCombo.getItems().addAll("All Departments", "IT", "HR", "Finance", "Operations");
            deptCombo.setValue("All Departments");
            Button filterBtn = new Button("Filter");
            filterBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
            filterBox.getChildren().addAll(new Label("Period:"), fromDate, fromCalBtn, toDate, toCalBtn, new Label("Dept:"), deptCombo, filterBtn);
            
            HBox summaryBox = new HBox(15);
            summaryBox.setAlignment(Pos.CENTER);
            
            int _attPresent = getEmployeesPresentToday();
            int _attLate    = getEmployeesLateToday();
            int _attLeave   = getEmployeesOnLeaveToday();
            int _attAbsent  = Math.max(0, getActualEmployeeCount() - _attPresent - _attLeave);
            VBox presentCard = createSummaryCard("Present Today", String.valueOf(_attPresent), AppIcons.APPROVAL,   "#15803d");
            VBox absentCard  = createSummaryCard("Absent Today",  String.valueOf(_attAbsent),  AppIcons.PROFILE,    "#b91c1c");
            VBox lateCard    = createSummaryCard("Late Today",     String.valueOf(_attLate),    AppIcons.ATTENDANCE, "#b45309");
            VBox onLeaveCard = createSummaryCard("On Leave",       String.valueOf(_attLeave),   AppIcons.LEAVE,      "#1d4ed8");

            javafx.scene.control.Tooltip.install(presentCard,
                new javafx.scene.control.Tooltip(
                    "Employees who clocked in today via the Attendance module.\n" +
                    "Source: attendance_record WHERE date = today.\n" +
                    "Click for details."));
            javafx.scene.control.Tooltip.install(absentCard,
                new javafx.scene.control.Tooltip(
                    "Employees with no clock-in record today AND not on approved leave.\n" +
                    "Calculated: Total Active \u2212 Clocked In \u2212 On Leave.\n" +
                    "Click for details."));
            javafx.scene.control.Tooltip.install(lateCard,
                new javafx.scene.control.Tooltip(
                    "Employees who clocked in today with late_minutes > 0.\n" +
                    "Source: attendance_record WHERE date = today AND late_minutes > 0.\n" +
                    "Click for details."));
            javafx.scene.control.Tooltip.install(onLeaveCard,
                new javafx.scene.control.Tooltip(
                    "Employees with an approved leave request covering today.\n" +
                    "Source: leave_request WHERE status = 'Approved' AND today BETWEEN start_date AND end_date.\n" +
                    "Click for details."));

            for (VBox _c : new VBox[]{presentCard, absentCard, lateCard, onLeaveCard})
                _c.setCursor(javafx.scene.Cursor.HAND);

            summaryBox.getChildren().addAll(presentCard, absentCard, lateCard, onLeaveCard);
            
            TableView<String[]> attTable = new TableView<>();
            attTable.setPrefHeight(400);

            String[][] attCols = {{"Employee","1"},{"Date","3"},{"Clock In","4"},{"Clock Out","5"},{"Hours","6"},{"Status","8"}};
            for (String[] col : attCols) {
                final int idx = Integer.parseInt(col[1]);
                TableColumn<String[], String> tc = new TableColumn<>(col[0]);
                tc.setPrefWidth(col[0].equals("Employee") ? 200 : 120);
                tc.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                    d.getValue().length > idx ? d.getValue()[idx] : ""));
                attTable.getColumns().add(tc);
            }

            // Load real attendance data
            java.util.List<String[]> attRecords = com.motorph.payroll.service.DashboardDataService.getAttendanceRecords();
            attTable.getItems().addAll(attRecords);
            if (attRecords.isEmpty()) attTable.setPlaceholder(new Label("No attendance records found."));

            // Drill-down: clicking a summary card filters the table to that category
            presentCard.setOnMouseClicked(_ev -> {
                LocalDate today = LocalDate.now();
                attTable.getItems().setAll(attRecords.stream()
                    .filter(r -> r[3].equals(today.toString()) && r[8].contains("Present"))
                    .collect(java.util.stream.Collectors.toList()));
                attTable.setPlaceholder(new Label("No employees with 'Present' status today."));
            });
            absentCard.setOnMouseClicked(_ev -> {
                LocalDate today = LocalDate.now();
                attTable.getItems().setAll(attRecords.stream()
                    .filter(r -> r[3].equals(today.toString()) && r[8].contains("Absent"))
                    .collect(java.util.stream.Collectors.toList()));
                attTable.setPlaceholder(new Label("No employees with 'Absent' status today."));
            });
            lateCard.setOnMouseClicked(_ev -> {
                LocalDate today = LocalDate.now();
                attTable.getItems().setAll(attRecords.stream()
                    .filter(r -> r[3].equals(today.toString()) && r[8].contains("Late"))
                    .collect(java.util.stream.Collectors.toList()));
                attTable.setPlaceholder(new Label("No employees with 'Late' status today."));
            });
            onLeaveCard.setOnMouseClicked(_ev -> {
                java.util.List<String[]> leaveRows = com.motorph.payroll.service.DashboardDataService.getAllLeaveRequests("Approved");
                LocalDate today = LocalDate.now();
                java.util.List<String[]> onLeaveList = leaveRows.stream()
                    .filter(r -> {
                        try {
                            LocalDate start = LocalDate.parse(r[3]);
                            LocalDate end = LocalDate.parse(r[4]);
                            return !today.isBefore(start) && !today.isAfter(end);
                        } catch (Exception ex) { return false; }
                    })
                    .map(r -> new String[]{"", r[1], "", r[3], r[4], "", "", "", "On Leave"})
                    .collect(java.util.stream.Collectors.toList());
                attTable.getItems().setAll(onLeaveList);
                attTable.setPlaceholder(new Label("No employees on leave today."));
            });

            // Export CSV button
            Button exportBtn = new Button("Export CSV");
            exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:5;");
            exportBtn.setOnAction(e -> {
                if (attTable.getItems().isEmpty()) {
                    showAlert("No Data", "No attendance data to export.");
                    return;
                }
                java.io.File file = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                    attStage, "Save Attendance Report",
                    "attendance_report_" + java.time.LocalDate.now().toString().replace("-", "") + ".csv");
                if (file == null) return;
                try {
                    StringBuilder csv = new StringBuilder();
                    csv.append("Employee,Date,Clock In,Clock Out,Hours,Status\n");
                    for (String[] row : attTable.getItems()) {
                        csv.append(String.join(",", row)).append("\n");
                    }
                    com.motorph.payroll.util.CsvExportService.writeCsvContent(file, csv.toString());
                    showAlert("Export Successful", "Attendance report saved to:\n" + file.getAbsolutePath());
                } catch (Exception ex) {
                    showAlert("Export Failed", "Could not save file: " + ex.getMessage());
                }
            });

            HBox bottomBox = new HBox(10, exportBtn);
            bottomBox.setAlignment(Pos.CENTER_RIGHT);
            bottomBox.setPadding(new Insets(10, 0, 0, 0));

            layout.getChildren().addAll(titleLabel, filterBox, summaryBox, attTable, bottomBox);
            
            Scene scene = new Scene(layout);
            attStage.setScene(scene);
            attStage.show();
            
        } catch (Exception e) {
            showAlert("Error", "Could not open Attendance Tracking: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Create summary card for attendance/payroll/performance tracking.
     * Uses AppIcons (PNG from icons folder); no hardcoded icon strings.
     */
    protected VBox createSummaryCard(String title, String value, AppIcons icon, String accentColor) {
        return DashboardWidgetFactory.createSummaryCard(title, value, icon, accentColor);
    }
    
    /**
     * Open Leave Management module (HR)
     */
    private void openLeaveManagement() {
        try {
            Stage leaveStage = new Stage();
            leaveStage.setTitle("Leave Management - MotorPH");
            leaveStage.setWidth(1000);
            leaveStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Leave Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox filterBox = new HBox(10);
            filterBox.setAlignment(Pos.CENTER_LEFT);
            ComboBox<String> statusCombo = new ComboBox<>();
            statusCombo.getItems().addAll("All", "Pending", "Approved", "Rejected");
            statusCombo.setValue("Pending");
            ComboBox<String> typeCombo = new ComboBox<>();
            typeCombo.getItems().addAll("All Types", "Sick Leave", "Vacation Leave", "Emergency Leave");
            typeCombo.setValue("All Types");
            Button refreshBtn = new Button("Refresh");
            refreshBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
            filterBox.getChildren().addAll(new Label("Status:"), statusCombo, new Label("Type:"), typeCombo, refreshBtn);
            
            TableView<String> leaveTable = new TableView<>();
            leaveTable.setPrefHeight(400);

            TableColumn<String, String> reqIdCol = new TableColumn<>("Request ID");
            TableColumn<String, String> empNameCol = new TableColumn<>("Employee");
            empNameCol.setPrefWidth(150);
            TableColumn<String, String> leaveTypeCol = new TableColumn<>("Type");
            TableColumn<String, String> datesCol = new TableColumn<>("Dates");
            TableColumn<String, String> daysCol = new TableColumn<>("Days");
            TableColumn<String, String> reasonCol = new TableColumn<>("Reason");
            reasonCol.setPrefWidth(200);
            TableColumn<String, String> statusCol = new TableColumn<>("Status");
            leaveTable.getColumns().addAll(reqIdCol, empNameCol, leaveTypeCol, datesCol, daysCol, reasonCol, statusCol);

            leaveTable.getItems().addAll(
                "LR-001 - Juan Dela Cruz - Sick Leave - Mar 10-11, 2025 - 2 - Medical checkup - Pending",
                "LR-002 - Maria Santos - Vacation Leave - Mar 15-17, 2025 - 3 - Family trip - Pending",
                "LR-003 - Pedro Reyes - Emergency Leave - Mar 12, 2025 - 1 - Family emergency - Approved"
            );
            
            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER);

            Button viewBtn = new Button("View Details");
            Button approveBtn = new Button("Approve");
            approveBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            Button rejectBtn = new Button("Reject");
            rejectBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white;");
            
            approveBtn.setOnAction(e -> {
                String selected = leaveTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    showAlert("Approved", "Leave request approved successfully.\n\n" + selected);
                } else {
                    showAlert("Select Item", "Please select a leave request to approve");
                }
            });
            
            rejectBtn.setOnAction(e -> {
                String selected = leaveTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    showAlert("Rejected", "Leave request rejected.\n\n" + selected);
                } else {
                    showAlert("Select Item", "Please select a leave request to reject");
                }
            });
            
            actionBox.getChildren().addAll(viewBtn, approveBtn, rejectBtn);
            
            Label balanceLabel = new Label("Leave Balance Summary");
            balanceLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            balanceLabel.setTextFill(Color.web("#2c3e50"));
            
            // Get current user's leave balance for display
            double[] currentLeaveBalances = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveBalance(currentUser.getEmployeeId());
            
            HBox balanceBox = new HBox(20);
            balanceBox.setAlignment(Pos.CENTER_LEFT);
            balanceBox.getChildren().addAll(
                new Label("Sick Leave: " + String.format("%.0f", currentLeaveBalances[0]) + " days/year"),
                new Label("Vacation Leave: " + String.format("%.0f", currentLeaveBalances[1]) + " days/year"),
                new Label("Emergency Leave: " + String.format("%.0f", currentLeaveBalances[2]) + " days/year")
            );
            
            layout.getChildren().addAll(titleLabel, filterBox, leaveTable, actionBox, balanceLabel, balanceBox);
            
            Scene scene = new Scene(layout);
            leaveStage.setScene(scene);
            leaveStage.show();
            
        } catch (Exception e) {
            showAlert("Error", "Could not open Leave Management: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Open Payroll Processing module (HR) - Placeholder for HR role
     * Finance dashboard uses the comprehensive openPayrollProcessing() implementation
     */
    private void openPayrollProcessingHR() {
        try {
            Stage payrollStage = new Stage();
            payrollStage.setTitle("Payroll Processing - MotorPH");
            payrollStage.setWidth(1000);
            payrollStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Payroll Processing");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox periodBox = new HBox(10);
            periodBox.setAlignment(Pos.CENTER_LEFT);
            ComboBox<String> monthCombo = new ComboBox<>();
            monthCombo.getItems().addAll("January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December");
            monthCombo.setValue("March");
            ComboBox<String> yearCombo = new ComboBox<>();
            yearCombo.getItems().addAll("2024", "2025");
            yearCombo.setValue("2025");
            ComboBox<String> periodCombo = new ComboBox<>();
            periodCombo.getItems().addAll("1st Half (1-15)", "2nd Half (16-30/31)");
            periodCombo.setValue("2nd Half (16-30/31)");
            Button processBtn = new Button("Process Payroll");
            processBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            periodBox.getChildren().addAll(new Label("Pay Period:"), monthCombo, yearCombo, periodCombo, processBtn);
            
            HBox summaryBox = new HBox(15);
            summaryBox.setAlignment(Pos.CENTER);
            summaryBox.getChildren().addAll(
                createSummaryCard("Total Employees", "50",     AppIcons.TEAM,        "#1d4ed8"),
                createSummaryCard("Gross Payroll",   "\u20B12.5M", AppIcons.MONEY,       "#15803d"),
                createSummaryCard("Deductions",      "\u20B1450K", AppIcons.RECEIPT,     "#b91c1c"),
                createSummaryCard("Net Payroll",     "\u20B12.05M",AppIcons.ANALYTICS,   "#0891b2")
            );
            
            TableView<String> payrollTable = new TableView<>();
            payrollTable.setPrefHeight(400);

            TableColumn<String, String> idCol = new TableColumn<>("ID");
            TableColumn<String, String> empCol = new TableColumn<>("Employee");
            empCol.setPrefWidth(180);
            TableColumn<String, String> basicCol = new TableColumn<>("Basic");
            TableColumn<String, String> allowancesCol = new TableColumn<>("Allowances");
            TableColumn<String, String> grossCol = new TableColumn<>("Gross");
            TableColumn<String, String> deductCol = new TableColumn<>("Deductions");
            TableColumn<String, String> netCol = new TableColumn<>("Net Pay");
            payrollTable.getColumns().addAll(idCol, empCol, basicCol, allowancesCol, grossCol, deductCol, netCol);

            payrollTable.getItems().addAll(
                "10001 - Juan Dela Cruz - ₱45,000 - ₱5,000 - ₱50,000 - ₱9,000 - ₱41,000",
                "10002 - Maria Santos - ₱40,000 - ₱4,000 - ₱44,000 - ₱8,000 - ₱36,000",
                "10003 - Pedro Reyes - ₱42,000 - ₱4,500 - ₱46,500 - ₱8,500 - ₱38,000"
            );
            
            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER);
            Button calculateBtn = new Button("Calculate All");
            calculateBtn.setStyle("-fx-background-color: #ffc107;");
            Button generateBtn = new Button("Generate Payslips");
            generateBtn.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white;");
            Button exportBtn = new Button("Export to Bank Format");
            exportBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white;");
            
            processBtn.setOnAction(e -> showAlert("Processing", "Payroll processing initiated...\n\nCalculating salaries, deductions, and contributions"));
            generateBtn.setOnAction(e -> showAlert("Payslips", "Payslips generated and ready for distribution"));
            
            actionBox.getChildren().addAll(calculateBtn, generateBtn, exportBtn);
            
            layout.getChildren().addAll(titleLabel, periodBox, summaryBox, payrollTable, actionBox);
            
            Scene scene = new Scene(layout);
            payrollStage.setScene(scene);
            payrollStage.show();
            
        } catch (Exception e) {
            showAlert("Error", "Could not open Payroll Processing: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Create report card for HR Reports
     */
    private VBox createReportCard(String title, String description) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #e9ecef; -fx-border-width: 1; -fx-cursor: hand;");
        card.setPrefWidth(350);
        
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        Label descLabel = new Label(description);
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.web("#6c757d"));
        descLabel.setWrapText(true);
        
        Button viewBtn = new Button("View Report");
        viewBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
        viewBtn.setOnAction(e -> showAlert(title, "Report data would be displayed here\n\n" + description));
        
        card.getChildren().addAll(titleLabel, descLabel, viewBtn);
        
        card.setOnMouseEntered(e -> card.setStyle("-fx-background-color: #e3f2fd; -fx-background-radius: 8; -fx-border-color: #3498db; -fx-border-width: 1;"));
        card.setOnMouseExited(e -> card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #e9ecef; -fx-border-width: 1;"));
        
        return card;
    }
    
    /**
     * Open Performance Management module (HR)
     */
    private void openPerformanceManagement() {
        try {
            Stage perfStage = new Stage();
            perfStage.setTitle("Performance Management - MotorPH");
            perfStage.setWidth(1000);
            perfStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(20));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            Label titleLabel = new Label("Performance Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            HBox periodBox = new HBox(10);
            periodBox.setAlignment(Pos.CENTER_LEFT);
            ComboBox<String> periodCombo = new ComboBox<>();
            periodCombo.getItems().addAll("Q1 2025", "Q2 2025", "Q3 2025", "Q4 2025", "Annual 2024");
            periodCombo.setValue("Q1 2025");
            Button newEvalBtn = new Button("New Evaluation");
            newEvalBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
            periodBox.getChildren().addAll(new Label("Period:"), periodCombo, newEvalBtn);
            
            HBox summaryBox = new HBox(15);
            summaryBox.setAlignment(Pos.CENTER);
            summaryBox.getChildren().addAll(
                createSummaryCard("Excellent",         "12", AppIcons.APPROVAL,    "#15803d"),
                createSummaryCard("Good",               "25", AppIcons.TRENDING_UP, "#0891b2"),
                createSummaryCard("Satisfactory",       "10", AppIcons.CLIPBOARD,   "#b45309"),
                createSummaryCard("Needs Improvement",  "3",  AppIcons.TOOL,        "#b91c1c")
            );
            
            TableView<String> perfTable = new TableView<>();
            perfTable.setPrefHeight(400);

            TableColumn<String, String> empIdCol = new TableColumn<>("ID");
            TableColumn<String, String> empNameCol = new TableColumn<>("Employee");
            empNameCol.setPrefWidth(180);
            TableColumn<String, String> deptCol = new TableColumn<>("Department");
            TableColumn<String, String> ratingCol = new TableColumn<>("Rating");
            TableColumn<String, String> scoreCol = new TableColumn<>("Score");
            TableColumn<String, String> statusCol = new TableColumn<>("Status");
            perfTable.getColumns().addAll(empIdCol, empNameCol, deptCol, ratingCol, scoreCol, statusCol);

            perfTable.getItems().addAll(
                "10001 - Juan Dela Cruz - IT - Excellent - 92% - Completed",
                "10002 - Maria Santos - HR - Good - 85% - Completed",
                "10003 - Pedro Reyes - Finance - Satisfactory - 75% - Pending Review"
            );
            
            HBox actionBox = new HBox(10);
            actionBox.setAlignment(Pos.CENTER);
            Button viewBtn = new Button("View Details");
            Button editBtn = new Button("Edit Evaluation");
            Button printBtn = new Button("Print Report");

            newEvalBtn.setOnAction(e -> showAlert("New Evaluation", "Performance evaluation form would open\n\nSections:\n- Goal Setting\n- Competency Assessment\n- Development Plan\n- Manager Comments"));

            actionBox.getChildren().addAll(viewBtn, editBtn, printBtn);

            Label goalsLabel = new Label("Department Goals - Q1 2025");
            goalsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            
            VBox goalsBox = new VBox(5);
            goalsBox.setPadding(new Insets(10));
            goalsBox.setStyle("-fx-background-color: white; -fx-background-radius: 5;");
            goalsBox.getChildren().addAll(
                new Label("• Achieve 95% employee satisfaction"),
                new Label("• Reduce turnover to below 5%"),
                new Label("• Complete all Q1 performance reviews"),
                new Label("• Launch new training programs")
            );
            
            layout.getChildren().addAll(titleLabel, periodBox, summaryBox, perfTable, actionBox, goalsLabel, goalsBox);
            
            Scene scene = new Scene(layout);
            perfStage.setScene(scene);
            perfStage.show();
            
        } catch (Exception e) {
            showAlert("Error", "Could not open Performance Management: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /**
     * Create module panel
     */
    private VBox createModulePanel(String title, List<ModuleCard> modules) {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(15));
        panel.setSpacing(10);
        panel.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #e9ecef; -fx-border-width: 1;");
        
        Label panelTitle = new Label(title);
        panelTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        panelTitle.setTextFill(Color.rgb(44, 62, 80));

        GridPane moduleGrid = new GridPane();
        moduleGrid.setHgap(15);
        moduleGrid.setVgap(15);
        moduleGrid.setPadding(new Insets(10));
        
        int row = 0, col = 0;
        for (ModuleCard module : modules) {
            VBox moduleCard = createModuleCard(module);
            moduleGrid.add(moduleCard, col, row);
            col++;
            if (col > 2) {
                col = 0;
                row++;
            }
        }
        
        VBox panelContent = new VBox(10);
        panelContent.getChildren().addAll(panelTitle, moduleGrid);
        panel.getChildren().addAll(panelContent);
        
        return panel;
    }
    
    /**
     * Create module card
     */
    private VBox createModuleCard(ModuleCard module) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(15));
        card.setSpacing(8);
        card.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 8; -fx-border-color: #e9ecef; -fx-border-width: 1; -fx-cursor: hand;");
        card.setPrefSize(200, 120);
        
        ImageView iconLabel = module.getIcon().toImageView(24);

        Label titleLabel = new Label(module.getTitle());
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        titleLabel.setTextFill(Color.rgb(44, 62, 80));
        titleLabel.setWrapText(true);

        Label descLabel = new Label(module.getDescription());
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.rgb(100, 116, 139));
        descLabel.setWrapText(true);

        card.getChildren().addAll(iconLabel, titleLabel, descLabel);

        card.setOnMouseEntered(e -> {
            card.setStyle("-fx-background-color: #e3f2fd; -fx-background-radius: 8; -fx-border-color: #3498db; -fx-border-width: 1; -fx-cursor: hand;");
        });
        
        card.setOnMouseExited(e -> {
            card.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 8; -fx-border-color: #e9ecef; -fx-border-width: 1; -fx-cursor: hand;");
        });
        
        card.setOnMouseClicked(e -> {
            showAlert(module.getTitle(), "This module is under development.\n\n" + module.getDetails());
        });
        
        return card;
    }
    
    /**
     * Get quick actions based on user role
     */
    private List<ModuleCard> getQuickActions() {
        List<ModuleCard> actions = new ArrayList<>();
        
        // Common actions for all users
        actions.add(new ModuleCard(AppIcons.PROFILE,  "My Profile",    "View and edit personal information",    "Personal profile management with contact details and preferences", Color.rgb(52, 152, 219)));
        actions.add(new ModuleCard(AppIcons.DOCUMENT, "My Payslips",   "View salary payslips and history",      "Access all your payslips and salary history records",             Color.rgb(46, 204, 113)));
        actions.add(new ModuleCard(AppIcons.LEAVE,    "Leave Request", "Submit leave and time-off requests",    "Apply for leave, vacation, and time-off requests",                Color.rgb(241, 196, 15)));

        // Role-specific actions
        switch (currentUser.getRole()) {
            case ADMIN:
                actions.add(new ModuleCard(AppIcons.SETTINGS,  "System Settings",  "Manage system configuration",       "Full system administration and configuration management",     Color.rgb(231, 76, 60)));
                actions.add(new ModuleCard(AppIcons.TEAM,       "User Management",  "Manage all user accounts",          "Complete user account management and access control",         Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,  "Reports",          "View system reports and analytics", "Comprehensive system reports and business analytics",         Color.rgb(155, 89, 182)));
                break;
            case MANAGEMENT:
                actions.add(new ModuleCard(AppIcons.TEAM,       "Team Management",     "Manage team members and performance", "Team performance tracking and management tools",       Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,  "Department Reports",  "View departmental analytics",         "Department-specific reports and metrics",              Color.rgb(155, 89, 182)));
                actions.add(new ModuleCard(AppIcons.APPROVAL,   "Approvals",           "Review and approve requests",         "Request approval workflow and management",             Color.rgb(46, 204, 113)));
                actions.add(new ModuleCard(AppIcons.MONEY,      "Budget Management",   "Manage department budgets",           "Budget planning and expense management",               Color.rgb(52, 152, 219)));
                break;
            case HR:
                actions.add(new ModuleCard(AppIcons.TEAM,       "Employee Management",    "Add, edit, and manage employee records",    "Complete employee database management system",        Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.ATTENDANCE, "Attendance Tracking",    "Monitor employee attendance and time",      "Employee attendance monitoring and time tracking",    Color.rgb(241, 196, 15)));
                actions.add(new ModuleCard(AppIcons.LEAVE,      "Leave Management",       "Process leave requests and balances",       "Leave request processing and balance management",     Color.rgb(241, 196, 15)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,  "HR Reports",             "Generate HR analytics and reports",         "HR-specific reports and analytics",                   Color.rgb(155, 89, 182)));
                actions.add(new ModuleCard(AppIcons.TARGET,     "Performance Management", "Employee evaluations and development",      "Performance reviews and development planning",        Color.rgb(231, 76, 60)));
                break;
            case FINANCE:
                actions.add(new ModuleCard(AppIcons.MONEY,      "Financial Planning",  "Budget forecasting and planning",          "Financial budgeting and forecasting tools",       Color.rgb(52, 152, 219)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,  "Financial Reports",   "P&L statements and financial analysis",    "Financial reporting and analysis tools",          Color.rgb(155, 89, 182)));
                actions.add(new ModuleCard(AppIcons.RECEIPT,    "Accounting",          "Manage accounts and bookkeeping",          "General accounting and bookkeeping management",   Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.GOVERNMENT, "Compliance & Tax",    "Tax compliance and regulatory reporting",  "Tax compliance and regulatory reporting",         Color.rgb(231, 76, 60)));
                break;
            case PAYROLL:
                actions.add(new ModuleCard(AppIcons.CALCULATION, "Salary Calculation",      "Compute salaries and wages",          "Salary and wage calculation tools",                       Color.rgb(52, 152, 219)));
                actions.add(new ModuleCard(AppIcons.GOVERNMENT,  "Government Contributions","SSS, PhilHealth, Pag-IBIG",           "Government contributions and deductions management",       Color.rgb(231, 76, 60)));
                actions.add(new ModuleCard(AppIcons.RECEIPT,     "Tax Withholding",         "Calculate and withhold taxes",        "Tax calculation and withholding management",               Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.DOCUMENT,    "Payslip Generation",      "Create and distribute payslips",      "Payslip creation and distribution tools",                 Color.rgb(46, 204, 113)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,   "Payroll Reports",         "Generate payroll reports",            "Payroll reporting and analytics",                         Color.rgb(155, 89, 182)));
                actions.add(new ModuleCard(AppIcons.SETTINGS,    "Payroll Settings",        "Configure payroll parameters",        "Payroll system configuration and settings",               Color.rgb(231, 76, 60)));
                break;
            case IT:
                actions.add(new ModuleCard(AppIcons.SECURITY,    "Security Management", "User access and system security",       "System security and access control management",        Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.SETTINGS,    "System Maintenance",  "System updates and maintenance",        "System maintenance and update management",             Color.rgb(231, 76, 60)));
                actions.add(new ModuleCard(AppIcons.INTEGRATION, "System Integration",  "Manage third-party integrations",       "Third-party system integration management",            Color.rgb(52, 152, 219)));
                actions.add(new ModuleCard(AppIcons.DATABASE,    "Database Management", "Database backup and optimization",      "Database administration and maintenance",               Color.rgb(33, 150, 243)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,   "System Monitoring",   "Performance and uptime monitoring",     "System performance monitoring tools",                  Color.rgb(155, 89, 182)));
                actions.add(new ModuleCard(AppIcons.TARGET,      "User Support",        "Help desk and technical support",       "Technical support and help desk management",           Color.rgb(231, 76, 60)));
                break;
            case EMPLOYEE:
                actions.add(new ModuleCard(AppIcons.PROFILE,    "My Profile",    "View and edit personal information", "Personal profile management with contact details", Color.rgb(52, 152, 219)));
                actions.add(new ModuleCard(AppIcons.DOCUMENT,   "My Payslips",   "View salary payslips and history",   "Access all your payslips and salary history",      Color.rgb(46, 204, 113)));
                actions.add(new ModuleCard(AppIcons.LEAVE,      "Leave Request", "Submit leave and time-off requests", "Apply for leave, vacation, and time-off",          Color.rgb(241, 196, 15)));
                actions.add(new ModuleCard(AppIcons.ATTENDANCE, "My Attendance", "View attendance and time records",   "Personal attendance and time tracking records",    Color.rgb(241, 196, 15)));
                actions.add(new ModuleCard(AppIcons.MONEY,      "Benefits",      "View employee benefits and allowances", "Employee benefits and compensation details",    Color.rgb(52, 152, 219)));
                actions.add(new ModuleCard(AppIcons.ANALYTICS,  "My Reports",    "Personal reports and documents",     "Personal reports and document management",         Color.rgb(155, 89, 182)));
                break;
        }
        
        return actions;
    }
    
    /**
     * Get system modules based on user role
     */
    private List<ModuleCard> getSystemModules() {
        List<ModuleCard> modules = new ArrayList<>();
        
        // Common modules for most roles
        modules.add(new ModuleCard(AppIcons.HOME,      "Dashboard", "Main dashboard overview",   "Main dashboard with overview and quick access",        Color.rgb(52, 152, 219)));
        modules.add(new ModuleCard(AppIcons.ANALYTICS, "Analytics", "Business metrics and KPIs", "Business analytics and key performance indicators",    Color.rgb(155, 89, 182)));

        // Role-specific modules
        switch (currentUser.getRole()) {
            case ADMIN:
                modules.add(new ModuleCard(AppIcons.TOOL,      "System Administration", "Full system control and settings", "Complete system administration and control",          Color.rgb(231, 76, 60)));
                modules.add(new ModuleCard(AppIcons.GLOBE,     "Executive Reports",     "High-level business reports",      "Executive-level business reports and insights",       Color.rgb(46, 204, 113)));
                break;
            case MANAGEMENT:
                modules.add(new ModuleCard(AppIcons.ANALYTICS,    "Business Analytics",  "Trends and business insights",     "Business trend analysis and insights",         Color.rgb(155, 89, 182)));
                modules.add(new ModuleCard(AppIcons.TRENDING_UP,  "Performance Metrics", "Track team KPIs and goals",        "Team performance metrics and goal tracking",   Color.rgb(52, 152, 219)));
                break;
            case HR:
                break;
            case FINANCE:
                modules.add(new ModuleCard(AppIcons.MONEY,       "Budget Management",   "Department budget planning",        "Department budget planning and management",    Color.rgb(52, 152, 219)));
                modules.add(new ModuleCard(AppIcons.TRENDING_UP, "Financial Analytics", "Trends and financial insights",     "Financial trend analysis and insights",        Color.rgb(155, 89, 182)));
                break;
            case PAYROLL:
                modules.add(new ModuleCard(AppIcons.CALCULATION, "Payroll Configuration", "System payroll settings", "Payroll system configuration and settings",      Color.rgb(231, 76, 60)));
                modules.add(new ModuleCard(AppIcons.ANALYTICS,   "Audit Logs",            "Payroll audit trails",    "Payroll audit logs and compliance tracking",      Color.rgb(155, 89, 182)));
                break;
            case IT:
                modules.add(new ModuleCard(AppIcons.TOOL,      "System Tools",   "Advanced system utilities",  "Advanced system administration tools",             Color.rgb(231, 76, 60)));
                modules.add(new ModuleCard(AppIcons.CLIPBOARD, "System Health",  "Overall system monitoring",  "System health monitoring and diagnostics",         Color.rgb(52, 152, 219)));
                break;
            case EMPLOYEE:
                modules.add(new ModuleCard(AppIcons.BOOKS, "Help & Support", "User guides and documentation", "Help documentation and user guides", Color.rgb(52, 152, 219)));
                break;
        }
        
        return modules;
    }
    
    /**
     * Create footer
     */
    private HBox createFooter() {
        HBox footer = new HBox(20);
        footer.setPadding(new Insets(15));
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-background-color: white; -fx-border-color: #e9ecef; -fx-border-width: 0 1 0 0;");
        
        Label copyrightLabel = new Label("© 2025 MotorPH Corporation. All rights reserved.");
        copyrightLabel.setFont(Font.font("Segoe UI", 11));
        copyrightLabel.setTextFill(Color.rgb(100, 116, 139));
        
        footer.getChildren().add(copyrightLabel);
        
        return footer;
    }
    
    /**
     * Show alert dialog
     */
    protected void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Show floating clock widget for easy clock out access
     */
    protected void showFloatingClock(LocalDateTime[] clockInTime) {
        Stage floatingStage = new Stage();
        floatingStage.setTitle("Clocked In - MotorPH");
        floatingStage.setWidth(250);
        floatingStage.setHeight(180);
        floatingStage.setAlwaysOnTop(true);
        
        floatingStage.setX(javafx.stage.Screen.getPrimary().getVisualBounds().getWidth() - 270);
        floatingStage.setY(javafx.stage.Screen.getPrimary().getVisualBounds().getHeight() - 200);
        
        VBox layout = new VBox(10);
        layout.setPadding(new Insets(15));
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-background-color: #28a745; -fx-background-radius: 10;");
        
        Label statusLabel = new Label("Clocked In", AppIcons.CHECKMARK.toImageView(16));
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        statusLabel.setTextFill(Color.WHITE);

        String timeStr = clockInTime[0].format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
        Label timeLabel = new Label("In: " + timeStr);
        timeLabel.setFont(Font.font("Segoe UI", 12));
        timeLabel.setTextFill(Color.WHITE);

        Label durationLabel = new Label("Duration: 00:00:00");
        durationLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        durationLabel.setTextFill(Color.WHITE);

        Button clockOutBtn = new Button("Clock Out");
        clockOutBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 10 30; -fx-border-radius: 5; -fx-background-radius: 5;");
        clockOutBtn.setOnMouseEntered(e -> clockOutBtn.setStyle("-fx-background-color: #c82333; -fx-text-fill: white; -fx-padding: 10 30; -fx-border-radius: 5; -fx-background-radius: 5;"));
        clockOutBtn.setOnMouseExited(e -> clockOutBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 10 30; -fx-border-radius: 5; -fx-background-radius: 5;"));

        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                long hours = ChronoUnit.HOURS.between(clockInTime[0], LocalDateTime.now());
                long minutes = ChronoUnit.MINUTES.between(clockInTime[0], LocalDateTime.now()) % 60;
                long seconds = ChronoUnit.SECONDS.between(clockInTime[0], LocalDateTime.now()) % 60;
                durationLabel.setText(String.format("Duration: %02d:%02d:%02d", hours, minutes, seconds));
            })
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();
        
        clockOutBtn.setOnAction(e -> {
            LocalDateTime clockOutTime = LocalDateTime.now();
            String outTimeStr = clockOutTime.format(DateTimeFormatter.ofPattern("hh:mm:ss a"));

            long hours = ChronoUnit.HOURS.between(clockInTime[0], clockOutTime);
            long minutes = ChronoUnit.MINUTES.between(clockInTime[0], clockOutTime) % 60;
            
            timeline.stop();
            floatingStage.close();
            
            showAlert("Clock Out", "You have successfully clocked out at " + outTimeStr + 
                "\nTotal Duration: " + String.format("%02d:%02d", hours, minutes));
        });
        
        layout.getChildren().addAll(statusLabel, timeLabel, durationLabel, clockOutBtn);
        
        Scene scene = new Scene(layout);
        floatingStage.setScene(scene);
        floatingStage.show();
    }
    
    /**
     * Create large stakeholder card for department navigation
     */
    private VBox createStakeholderCard(StakeholderCard card) {
        VBox container = new VBox(0);
        container.setPrefSize(280, 180);
        container.setMaxSize(280, 180);
        container.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-cursor: hand;" +
                          "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");

        HBox accentBar = new HBox();
        accentBar.setPrefHeight(6);
        String colorHex = String.format("#%02X%02X%02X",
            (int)(card.getColor().getRed() * 255),
            (int)(card.getColor().getGreen() * 255),
            (int)(card.getColor().getBlue() * 255));
        accentBar.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 12 12 0 0;");

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setAlignment(Pos.TOP_LEFT);

        StackPane iconContainer = new StackPane();
        iconContainer.setMinSize(56, 56);
        iconContainer.setMaxSize(56, 56);
        iconContainer.setStyle("-fx-background-color: " + colorHex + "20; -fx-background-radius: 28;");
        ImageView iconView = card.getIcon().toImageView(28);
        iconContainer.getChildren().add(iconView);

        Label titleLabel = new Label(card.getTitle());
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        titleLabel.setTextFill(Color.web("#1e293b"));

        Label subtitleLabel = new Label(card.getSubtitle());
        subtitleLabel.setFont(Font.font("Segoe UI", 12));
        subtitleLabel.setTextFill(card.getColor());

        Label descLabel = new Label(card.getDescription());
        descLabel.setFont(Font.font("Segoe UI", 11));
        descLabel.setTextFill(Color.web("#64748b"));
        descLabel.setWrapText(true);
        descLabel.setMaxHeight(40);

        content.getChildren().addAll(iconContainer, titleLabel, subtitleLabel, descLabel);
        container.getChildren().addAll(accentBar, content);

        container.setOnMouseEntered(e -> {
            container.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-cursor: hand;" +
                              "-fx-effect: dropshadow(gaussian, " + colorHex + "40, 16, 0, 0, 6);");
            accentBar.setStyle("-fx-background-color: linear-gradient(to right, " + colorHex + ", " + colorHex + "aa); -fx-background-radius: 12 12 0 0;");
        });

        container.setOnMouseExited(e -> {
            container.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-cursor: hand;" +
                              "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");
            accentBar.setStyle("-fx-background-color: " + colorHex + "; -fx-background-radius: 12 12 0 0;");
        });

        container.setOnMouseClicked(e -> handleStakeholderCardClick(card));

        return container;
    }

    /**
     * Handle click on stakeholder card - open department modules
     */
    private void handleStakeholderCardClick(StakeholderCard card) {
        javafx.scene.Node content = null;
        switch (card.getDepartmentCode()) {
            case "HR":        content = createHRDepartmentDashboard();        break;
            case "FINANCE":   content = createFinanceDepartmentDashboard();   break;
            // case "EMPLOYEES": content = createEmployeeDashboardPanel();       break;
            case "IT":        content = createITDepartmentDashboard();        break;
            case "EXECUTIVE": content = createAdminDashboard(); break;
        }
        if (content != null) navigateInCurrentTab(content);
    }

    /**
     * Create Employee Card Dashboard (no sidebar)
     */
    protected VBox createEmployeeCardDashboard() {
        VBox dashboard = new VBox(25);
        dashboard.setPadding(new Insets(30, 40, 30, 40));
        dashboard.setStyle("-fx-background-color: #f8fafc;");
        
        dashboard.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        dashboard.setFillWidth(true);

        HBox headerWithStats = new HBox(20);
        headerWithStats.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headerWithStats, Priority.ALWAYS);

        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER_LEFT);
        int hourOfDay = LocalDateTime.now().getHour();
        String timeGreeting = hourOfDay < 12 ? "Good Morning" : hourOfDay < 17 ? "Good Afternoon" : "Good Evening";
        Label greetLabel = new Label(timeGreeting + ", " + currentUser.getFullName().split(" ")[0] + "!");
        greetLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        greetLabel.setTextFill(Color.web("#0f172a"));
        Label subtitleLabel = new Label("Employee Self-Service Portal");
        subtitleLabel.setFont(Font.font("Segoe UI", 14));
        subtitleLabel.setTextFill(Color.web("#64748b"));
        header.getChildren().addAll(greetLabel, subtitleLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox statsRow = new HBox(15);
        statsRow.setAlignment(Pos.CENTER_RIGHT);

        String[] latestPayslipInfo = getLatestPayslipInfo();
        VBox payslipStat = createMiniStatCard("Latest Payslip", latestPayslipInfo[0], AppIcons.RECEIPT, "#008080");
        payslipStat.setOnMouseClicked(e -> {
            addTransactionToHistory("Latest Payslip Viewed");
            openLatestPayslip();
        });
        payslipStat.setCursor(javafx.scene.Cursor.HAND);

        // Auto-refresh Latest Payslip stat card every 10 seconds
        try {
            Label payslipValueLabel = (Label) ((HBox) payslipStat.getChildren().get(0)).getChildren().get(1);
            javafx.animation.Timeline payslipRefreshTimer = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> {
                    if (payslipStat.getScene() == null) return;
                    Thread t = new Thread(() -> {
                        try {
                            String[] info = getLatestPayslipInfo();
                            Platform.runLater(() -> {
                                if (payslipStat.getScene() == null) return;
                                payslipValueLabel.setText(info[0]);
                            });
                        } catch (Exception ex) {
                            System.err.println("Error refreshing latest payslip stat: " + ex.getMessage());
                        }
                    });
                    t.setDaemon(true);
                    t.start();
                }));
            payslipRefreshTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
            payslipRefreshTimer.play();
            payslipStat.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene == null) payslipRefreshTimer.stop();
            });
        } catch (Exception e) {
            System.err.println("Could not attach payslip refresh timer: " + e.getMessage());
        }

        // Leave balance stat card with real-time refresh
        VBox leaveStat = createMiniStatCard("Leave Balance", String.format("%.0f days", getCurrentEmployeeLeaveBalance().getTotalBalance()), AppIcons.LEAVE, "#22c55e");

        // Structure: VBox(card) > [0] HBox(topRow) > [1] Label(valueLabel)
        final Label[] leaveBalanceLabel = new Label[1];

        try {
            HBox topRow = (HBox) leaveStat.getChildren().get(0);
            leaveBalanceLabel[0] = (Label) topRow.getChildren().get(1);
            leaveBalanceMiniLabel = leaveBalanceLabel[0];
        } catch (Exception e) {
            System.err.println("Error finding leave balance label: " + e.getMessage());
        }
        
        final double[] lastKnownBalance = { -1.0 }; // -1 indicates no previous value

        // Auto-refresh leave balance every 10 seconds on a background thread
        javafx.animation.Timeline leaveBalanceRefreshTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), event -> {
                if (leaveStat.getScene() == null) return;
                Thread t = new Thread(() -> {
                    try {
                        LeaveBalanceData currentBalance = getCurrentEmployeeLeaveBalance();
                        double currentTotal = currentBalance.getTotalBalance();
                        if (leaveBalanceLabel[0] != null) {
                            String newBalanceText = String.format("%.0f days", currentTotal);
                            Platform.runLater(() -> {
                                if (leaveStat.getScene() == null) return;
                                leaveBalanceLabel[0].setText(newBalanceText);
                                lastKnownBalance[0] = currentTotal;
                            });
                        }
                    } catch (Exception e) {
                        System.err.println("Error checking leave balance: " + e.getMessage());
                    }
                });
                t.setDaemon(true);
                t.start();
            })
        );
        leaveBalanceRefreshTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        leaveBalanceRefreshTimer.play();
        
        leaveStat.setOnMouseClicked(e -> {
            addTransactionToHistory("Leave Balance Details Viewed");
            showLeaveBalanceDetails();
        });
        leaveStat.setCursor(javafx.scene.Cursor.HAND);

        // Dynamic Leave Status: reads latest request from DB
        String[] latestLeaveInfo = getLatestLeaveStatusInfo();
        String leaveStatusText = latestLeaveInfo[0];
        String leaveStatusColor = latestLeaveInfo[1];
        VBox leaveStatusStat = createMiniStatCard("Leave Status", leaveStatusText, AppIcons.APPROVAL, leaveStatusColor);

        // Structure: VBox(card) > [0] HBox(topRow) > [1] Label(valueLabel)
        Label leaveStatusValueLabel = (Label) ((HBox) leaveStatusStat.getChildren().get(0)).getChildren().get(1);
        leaveStatusMiniLabel = leaveStatusValueLabel;

        // Live-poll every 5 s on a background thread so FX thread is never blocked
        javafx.animation.Timeline leaveStatusTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(5), ae -> {
                if (leaveStatusStat.getScene() == null) return; // card no longer visible
                Thread t = new Thread(() -> {
                    try {
                        String[] info = getLatestLeaveStatusInfo();
                        Platform.runLater(() -> {
                            if (leaveStatusStat.getScene() == null) return;
                            leaveStatusValueLabel.setText(info[0]);
                            leaveStatusValueLabel.setTextFill(Color.web(info[1]));
                        });
                    } catch (Exception ignored) { System.err.println("Ignored exception: " + ignored.getMessage()); }
                });
                t.setDaemon(true);
                t.start();
            }));
        leaveStatusTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        leaveStatusTimer.play();
        // Stop polling as soon as the card is detached from any scene (navigation away)
        leaveStatusStat.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) leaveStatusTimer.stop();
        });

        leaveStatusStat.setOnMouseClicked(e -> {
            addTransactionToHistory("Leave Status Viewed");
            try {
                showLeaveStatusHistory();
            } catch (Exception ex) {
                System.err.println("ERROR: Failed to open leave status history: " + ex.getMessage());
                showAlert("Error", "Could not load leave history. Please try again.");
            }
        });
        leaveStatusStat.setCursor(javafx.scene.Cursor.HAND);
        
        statsRow.getChildren().addAll(payslipStat, leaveStat, leaveStatusStat);
        
        headerWithStats.getChildren().addAll(header, spacer, statsRow);

        Region verticalSpacer = new Region();
        verticalSpacer.setPrefHeight(30); // Reduced spacing since stats are now in header
        verticalSpacer.setMaxHeight(30);

        VBox mainContent = new VBox(20);
        mainContent.setAlignment(Pos.CENTER);

        HBox bottomRow = new HBox(30);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        VBox cardsContainer = new VBox();
        cardsContainer.setAlignment(Pos.CENTER_LEFT);

        GridPane cardGrid = new GridPane();
        cardGrid.setHgap(20);
        cardGrid.setVgap(20);
        cardGrid.setAlignment(Pos.CENTER_LEFT);

        List<ModuleCard> employeeModules = getEmployeeModules();
        int col = 0, row = 0;
        for (ModuleCard module : employeeModules) {
            VBox moduleCard = createModernModuleCard(module);
            moduleCard.setOnMouseClicked(e -> handleModuleClick(module.getTitle()));
            cardGrid.add(moduleCard, col, row);
            col++;
            if (col > 2) {
                col = 0;
                row++;
            }
        }

        cardsContainer.getChildren().add(cardGrid);

        VBox historyPanel = createRecentHistoryPanel();

        bottomRow.getChildren().addAll(cardsContainer, historyPanel);
        HBox.setHgrow(cardsContainer, Priority.ALWAYS);
        HBox.setHgrow(historyPanel, Priority.NEVER);

        mainContent.getChildren().addAll(bottomRow);

        dashboard.getChildren().addAll(headerWithStats, verticalSpacer, mainContent);
        return dashboard;
    }

    /**
     * Create Recent History Panel - loads from system_audit_log for current employee
     */
    private VBox createRecentHistoryPanel() {
        VBox historyPanel = new VBox(15);
        historyPanel.setPadding(new Insets(20));
        historyPanel.setPrefWidth(340);
        historyPanel.setMaxWidth(340);
        historyPanel.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.1), 5, 0, 0, 3);");
        
        // Store reference for auto-refresh
        currentHistoryPanel = historyPanel;

        Label historyHeader = new Label("Recent History");
        historyHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        historyHeader.setTextFill(Color.web("#2c3e50"));
        
        VBox historyItems = new VBox(10);
        historyItems.setId("historyItemsContainer");

        // Load from database for current employee
        loadHistoryFromDatabase(historyItems);
        
        Button viewAllBtn = new Button("View All History");
        viewAllBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-background-radius: 5; -fx-padding: 8 16; -fx-cursor: hand;");
        viewAllBtn.setOnMouseEntered(e -> viewAllBtn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-background-radius: 5; -fx-padding: 8 16; -fx-cursor: hand;"));
        viewAllBtn.setOnMouseExited(e -> viewAllBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-background-radius: 5; -fx-padding: 8 16; -fx-cursor: hand;"));
        viewAllBtn.setOnAction(e -> showFullHistory());
        
        ScrollPane scrollPane = new ScrollPane(historyItems);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(200);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        
        historyPanel.getChildren().addAll(historyHeader, scrollPane, viewAllBtn);
        
        return historyPanel;
    }
    
    /** Loads audit history from DB for the current employee into the given VBox. */
    private void loadHistoryFromDatabase(VBox historyItems) {
        historyItems.getChildren().clear();
        java.util.List<String[]> dbHistory = com.motorph.payroll.service.DashboardDataService
            .getAuditLogForEmployee(currentUser.getEmployeeId(), 10);
        
        if (!dbHistory.isEmpty()) {
            // Sync in-memory list with DB
            recentHistory.clear();
            for (String[] row : dbHistory) {
                String performedAt = row[3] != null ? row[3] : "";
                String action = row[2] != null ? row[2] : "";
                String color = getTransactionColor(action);
                recentHistory.add(new String[]{performedAt, action, color});
            }
        }
        
        int itemsToShow = Math.min(5, recentHistory.size());
        for (int i = 0; i < itemsToShow; i++) {
            String[] historyEntry = recentHistory.get(i);
            String time = historyEntry[0];
            String description = historyEntry[1];
            String color = historyEntry[2];
            VBox item = createDynamicHistoryItem(description, time, color);
            historyItems.getChildren().add(item);
        }
        
        if (recentHistory.isEmpty()) {
            VBox placeholderItem = createDynamicHistoryItem("No recent activity", "", "#94a3b8");
            historyItems.getChildren().add(placeholderItem);
        }
    }
    
    /**
     * Create a dynamic history item
     */
    private VBox createDynamicHistoryItem(String description, String time, String color) {
        HBox item = new HBox(10);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setPadding(new Insets(8));
        item.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 5; -fx-cursor: hand;");
        
        StackPane indicator = new StackPane();
        indicator.setMinSize(8, 8);
        indicator.setMaxSize(8, 8);
        indicator.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 4;");
        
        VBox textContainer = new VBox(2);
        Label descLabel = new Label(description);
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.web("#2c3e50"));
        
        Label timeLabel = new Label(time);
        timeLabel.setFont(Font.font("Segoe UI", 10));
        timeLabel.setTextFill(Color.web("#64748b"));
        
        textContainer.getChildren().addAll(descLabel, timeLabel);
        
        item.getChildren().addAll(indicator, textContainer);
        
        item.setOnMouseEntered(e -> item.setStyle("-fx-background-color: #e9ecef; -fx-background-radius: 5; -fx-cursor: hand;"));
        item.setOnMouseExited(e -> item.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 5; -fx-cursor: hand;"));

        return new VBox(item);
    }

    /**
     * Show full history dialog - loads all entries from DB for current employee
     */
    private void showFullHistory() {
        Stage historyStage = new Stage();
        historyStage.setTitle("Full History - MotorPH");
        historyStage.initModality(Modality.APPLICATION_MODAL);
        historyStage.setResizable(false);

        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(30));
        mainContainer.setStyle("-fx-background-color: #f8fafc;");

        Label headerLabel = new Label("Full Activity History");
        headerLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        headerLabel.setTextFill(Color.web("#0f172a"));

        VBox historyList = new VBox(8);
        historyList.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-padding: 20;");

        java.util.List<String[]> fullHistory = com.motorph.payroll.service.DashboardDataService
            .getAuditLogForEmployee(currentUser.getEmployeeId(), 50);
        
        if (fullHistory.isEmpty()) {
            Label emptyLabel = new Label("No recent activity to display.");
            emptyLabel.setFont(Font.font("Segoe UI", 14));
            emptyLabel.setTextFill(Color.web("#64748b"));
            historyList.getChildren().add(emptyLabel);
        } else {
            for (String[] row : fullHistory) {
                String performedAt = row[3] != null ? row[3] : "";
                String action = row[2] != null ? row[2] : "";
                String color = getTransactionColor(action);
                VBox item = createDynamicHistoryItem(action, performedAt, color);
                historyList.getChildren().add(item);
            }
        }

        Button closeButton = new Button("Close");
        closeButton.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-padding: 10 20;");
        closeButton.setOnAction(e -> historyStage.close());

        ScrollPane scrollPane = new ScrollPane(historyList);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(480);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        mainContainer.getChildren().addAll(headerLabel, scrollPane, closeButton);

        Scene scene = new Scene(mainContainer, 500, 600);
        historyStage.setScene(scene);
        historyStage.centerOnScreen();
        historyStage.show();
    }
    
    /**
     * Create a history item
     */
    private VBox createHistoryItem(String title, String description, String time, AppIcons icon) {
        HBox item = new HBox(10);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setPadding(new Insets(8));
        item.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 5; -fx-cursor: hand;");
        
        ImageView iconView = icon.toImageView(24);

        VBox content = new VBox(2);
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        Label descLabel = new Label(description);
        descLabel.setFont(Font.font("Segoe UI", 11));
        descLabel.setTextFill(Color.web("#7f8c8d"));
        
        content.getChildren().addAll(titleLabel, descLabel);

        Label timeLabel = new Label(time);
        timeLabel.setFont(Font.font("Segoe UI", 10));
        timeLabel.setTextFill(Color.web("#95a5a6"));
        
        item.getChildren().addAll(iconView, content, timeLabel);

        item.setOnMouseEntered(e -> item.setStyle("-fx-background-color: #e8f4f8; -fx-background-radius: 5; -fx-cursor: hand;"));
        item.setOnMouseExited(e -> item.setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 5; -fx-cursor: hand;"));
        
        return new VBox(item);
    }

    /**
     * Create a mini stat card for the side panel
     */
    protected VBox createMiniStatCard(String title, String value, AppIcons icon, String color) {
        return DashboardWidgetFactory.createMiniStatCard(title, value, icon, color);
    }

    /**
     * Create an editable field for profile editing
     */
    private TextField createEditableField(String fieldName, String initialValue) {
        TextField field = new TextField(initialValue);
        field.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        field.setMaxWidth(350);
        field.setPadding(new Insets(5, 8, 5, 8));
        field.setStyle("-fx-background-color: white; -fx-background-radius: 6; -fx-border-color: #008080; -fx-border-width: 2; -fx-border-radius: 6; -fx-focus-color: #008080; -fx-faint-focus-color: rgba(0,128,128,0.1);");
        field.setMinHeight(40);
        field.setVisible(false);
        field.setManaged(false);
        
        editableFields.put(fieldName, field);
        return field;
    }
    
    /**
     * Create a label that can be toggled with an editable field
     */
    private VBox createEditableFieldContainer(String fieldName, String initialValue, String labelText) {
        VBox container = new VBox(2);

        Label label = createValueLabel(initialValue);

        TextField editableField = createEditableField(fieldName, initialValue);
        
        container.getChildren().addAll(label, editableField);
        return container;
    }
    
    /**
     * Toggle edit mode for profile fields
     */
    private void toggleEditMode(boolean isEditing) {
        for (Map.Entry<String, TextField> entry : editableFields.entrySet()) {
            TextField field = entry.getValue();
            field.setVisible(isEditing);
            field.setManaged(isEditing);

            if (!(field.getParent() instanceof VBox)) continue;
            VBox parent = (VBox) field.getParent();
            if (parent != null && parent.getChildren().size() >= 2) {
                // Toggle the read-only label (child 0)
                Label label = (Label) parent.getChildren().get(0);
                label.setVisible(!isEditing);
                label.setManaged(!isEditing);

                // Always hide live-preview pane (child 2, address only).
                // The focusedProperty listener on the address field controls when it appears.
                if (parent.getChildren().size() >= 3) {
                    javafx.scene.Node previewPane = parent.getChildren().get(2);
                    previewPane.setVisible(false);
                    previewPane.setManaged(false);
                }
            }
        }
    }
    
    /**
     * Save profile changes to database
     */
    private boolean saveProfileChanges() {
        TextField phoneField   = editableFields.get("phone_number");
        TextField addressField = editableFields.get("address");
        String phone      = phoneField   != null ? phoneField.getText()   : null;
        String streetName = addressField != null ? addressField.getText() : null;
        return com.motorph.payroll.service.DashboardDataService.saveProfileChanges(
            currentUser.getUsername(), phone, streetName);
    }

    /**
     * Show Profile as a popup dialog
     */
    private void showProfilePopup() {
        editableFields.clear();

        // No owner or modality: required so Windows enables the minimize button
        Stage popupStage = new Stage();
        popupStage.setTitle("My Profile");
        popupStage.initStyle(StageStyle.DECORATED);
        popupStage.setResizable(true);
        popupStage.setMinWidth(650);
        popupStage.setMinHeight(550);

        VBox container = new VBox(0);
        container.setPadding(new Insets(0));
        container.setStyle("-fx-background-color: #f8fafc;");

        VBox profileCard = createProfileContentCard();
        profileCard.setPrefWidth(650);
        profileCard.setMaxWidth(Double.MAX_VALUE);

        ScrollPane scrollPane = new ScrollPane(profileCard);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f8fafc; -fx-background-color: #f8fafc;");
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        container.getChildren().add(scrollPane);

        Scene popupScene = new Scene(container, 650, 550);
        popupStage.setScene(popupScene);
        popupStage.centerOnScreen();
        popupStage.show();
    }
    
    /**
     * Create the profile content card (reusable for both popup and full view)
     */
    private VBox createProfileContentCard() {
        java.util.Map<String, String> data = fetchEmployeeProfileData(currentUser.getUsername());

        VBox profileCard = new VBox(20);
        profileCard.setPadding(new Insets(30));
        profileCard.setStyle("-fx-background-color: white; -fx-background-radius: 12;" +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");
        profileCard.setMaxWidth(700);

        // Profile header with avatar
        HBox profileHeader = new HBox(20);
        profileHeader.setAlignment(Pos.CENTER_LEFT);
        
        // Avatar with initials
        String[] nameParts = currentUser.getFullName().split(" ");
        String initials = nameParts.length >= 2
            ? String.valueOf(nameParts[0].charAt(0)) + nameParts[nameParts.length - 1].charAt(0)
            : String.valueOf(nameParts[0].charAt(0));
        
        StackPane avatarCircle = new StackPane();
        avatarCircle.setMinSize(80, 80);
        avatarCircle.setMaxSize(80, 80);
        avatarCircle.setStyle("-fx-background-color: #008080; -fx-background-radius: 40;");
        Label avatarLabel = new Label(initials.toUpperCase());
        avatarLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        avatarLabel.setTextFill(Color.WHITE);
        avatarCircle.getChildren().add(avatarLabel);
        
        VBox nameBox = new VBox(5);
        Label nameLabel = new Label(currentUser.getFullName());
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        nameLabel.setTextFill(Color.web("#1e293b"));

        Label roleLabel = new Label(currentUser.getRole().getDisplayName());
        roleLabel.setFont(Font.font("Segoe UI", 14));
        roleLabel.setTextFill(Color.web("#64748b"));

        Label statusLabel = new Label("● Active");
        statusLabel.setFont(Font.font("Segoe UI", 12));
        statusLabel.setTextFill(Color.web("#22c55e"));

        nameBox.getChildren().addAll(nameLabel, roleLabel, statusLabel);

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        final boolean[] isEditing = {false};

        // Cancel button: hidden until edit mode starts
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #64748b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        cancelBtn.setMinWidth(100);
        cancelBtn.setPrefWidth(100);
        cancelBtn.setVisible(false);
        cancelBtn.setManaged(false);

        // Edit/Save toggle button
        Button editSaveBtn = new Button("Edit Profile");
        editSaveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        editSaveBtn.setMinWidth(140);
        editSaveBtn.setPrefWidth(140);

        // Capture original so Cancel can restore it
        final String originalAddress = data.getOrDefault("address", "N/A");

        cancelBtn.setOnAction(e -> {
            addTransactionToHistory("Profile Edit Cancelled");

            TextField af = editableFields.get("address");
            if (af != null) af.setText(originalAddress);
            isEditing[0] = false;
            editSaveBtn.setText("Edit Profile");
            editSaveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
            cancelBtn.setVisible(false);
            cancelBtn.setManaged(false);
            toggleEditMode(false);
        });

        editSaveBtn.setOnAction(e -> {
            if (!isEditing[0]) {
                addTransactionToHistory("Profile Edit Started");
                
                isEditing[0] = true;
                editSaveBtn.setText("Save Profile");
                editSaveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
                cancelBtn.setVisible(true);
                cancelBtn.setManaged(true);
                toggleEditMode(true);
            } else {
                if (saveProfileChanges()) {
                    addTransactionToHistory("Profile Changes Saved");
                    
                    isEditing[0] = false;
                    editSaveBtn.setText("Edit Profile");
                    editSaveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
                    cancelBtn.setVisible(false);
                    cancelBtn.setManaged(false);
                    toggleEditMode(false);
                    showAlert("Success", "Profile changes saved successfully!");
                } else {
                    showAlert("Error", "Failed to save profile changes. Please try again.");
                }
            }
        });

        HBox btnGroup = new HBox(8, cancelBtn, editSaveBtn);
        btnGroup.setAlignment(Pos.CENTER_RIGHT);
        profileHeader.getChildren().addAll(avatarCircle, nameBox, spacer, btnGroup);
        
        // Separator
        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #e2e8f0;");
        
        Label personalInfoLabel = new Label("Personal Information");
        personalInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        personalInfoLabel.setTextFill(Color.web("#1e293b"));

        GridPane personalInfoGrid = new GridPane();
        personalInfoGrid.setHgap(40);
        personalInfoGrid.setVgap(15);

        personalInfoGrid.add(createInfoLabel("Employee ID:"), 0, 0);
        personalInfoGrid.add(createValueLabel(currentUser.getUsername()), 1, 0);
        personalInfoGrid.add(createInfoLabel("Full Name:"), 0, 1);
        personalInfoGrid.add(createValueLabel(currentUser.getFullName()), 1, 1);
        personalInfoGrid.add(createInfoLabel("Date of Birth:"), 0, 2);
        personalInfoGrid.add(createValueLabel(data.getOrDefault("birth_date", "N/A")), 1, 2);
        personalInfoGrid.add(createInfoLabel("Gender:"), 0, 3);
        personalInfoGrid.add(createValueLabel(data.getOrDefault("gender", "N/A")), 1, 3);
        personalInfoGrid.add(createInfoLabel("Marital Status:"), 0, 4);
        personalInfoGrid.add(createValueLabel(data.getOrDefault("marital_status", "N/A")), 1, 4);

        Label contactInfoLabel = new Label("Contact Information");
        contactInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        contactInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(contactInfoLabel, new Insets(15, 0, 0, 0));

        GridPane contactInfoGrid = new GridPane();
        contactInfoGrid.setHgap(40);
        contactInfoGrid.setVgap(15);

        contactInfoGrid.add(createInfoLabel("Email Address:"), 0, 0);
        contactInfoGrid.add(createValueLabel(currentUser.getUsername().toLowerCase() + "@motorph.com"), 1, 0);
        contactInfoGrid.add(createInfoLabel("Phone Number:"), 0, 1);

        VBox phoneContainer = new VBox(2);
        Label phoneLabel = createValueLabel(data.getOrDefault("phone_number", "N/A"));
        TextField phoneEditField = createEditableField("phone_number", data.getOrDefault("phone_number", "N/A"));
        phoneContainer.getChildren().addAll(phoneLabel, phoneEditField);
        contactInfoGrid.add(phoneContainer, 1, 1);

        contactInfoGrid.add(createInfoLabel("Address:"), 0, 2);
        
        // Child order in addressContainer matters for toggleEditMode
        VBox addressContainer = new VBox(6);
        Label addressLabel = createValueLabel(data.getOrDefault("address", "N/A"));
        TextField addressField = createEditableField("address", data.getOrDefault("address", "N/A"));

        // Live preview pane: hidden by default; appears only when address field has focus
        VBox addressPreviewPane = new VBox(4);
        addressPreviewPane.setStyle(
            "-fx-background-color: #f0fdfa; -fx-background-radius: 6;" +
            " -fx-border-color: #008080; -fx-border-width: 1; -fx-border-radius: 6;" +
            " -fx-padding: 8 10;");
        addressPreviewPane.setVisible(false);
        addressPreviewPane.setManaged(false);

        Label previewTitle = new Label("Live Preview");
        previewTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        previewTitle.setTextFill(Color.web("#008080"));

        Label previewText = new Label(data.getOrDefault("address", "N/A"));
        previewText.setFont(Font.font("Segoe UI", 13));
        previewText.setTextFill(Color.web("#1e293b"));
        previewText.setWrapText(true);
        previewText.setMaxWidth(Double.MAX_VALUE);

        addressPreviewPane.getChildren().addAll(previewTitle, previewText);

        addressField.textProperty().addListener((obs, oldVal, newVal) ->
            previewText.setText(newVal.isEmpty() ? "(empty)" : newVal));

        // Show preview only while address field is focused and edit mode is active
        addressField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused && isEditing[0]) {
                addressPreviewPane.setVisible(true);
                addressPreviewPane.setManaged(true);
            } else {
                addressPreviewPane.setVisible(false);
                addressPreviewPane.setManaged(false);
            }
        });

        addressContainer.getChildren().addAll(addressLabel, addressField, addressPreviewPane);
        contactInfoGrid.add(addressContainer, 1, 2);

        Label govIdLabel = new Label("Government Identifiers");
        govIdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        govIdLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(govIdLabel, new Insets(15, 0, 0, 0));

        GridPane govIdGrid = new GridPane();
        govIdGrid.setHgap(40);
        govIdGrid.setVgap(15);

        govIdGrid.add(createInfoLabel("Tax ID (TIN):"), 0, 0);
        govIdGrid.add(createValueLabel(data.getOrDefault("tin_number", "N/A")), 1, 0);
        govIdGrid.add(createInfoLabel("SSS Number:"), 0, 1);
        govIdGrid.add(createValueLabel(data.getOrDefault("sss_number", "N/A")), 1, 1);
        govIdGrid.add(createInfoLabel("PhilHealth:"), 0, 2);
        govIdGrid.add(createValueLabel(data.getOrDefault("philhealth_number", "N/A")), 1, 2);
        govIdGrid.add(createInfoLabel("Pag-IBIG (HDMF):"), 0, 3);
        govIdGrid.add(createValueLabel(data.getOrDefault("pagibig_number", "N/A")), 1, 3);

        Label employmentInfoLabel = new Label("Employment Information");
        employmentInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        employmentInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(employmentInfoLabel, new Insets(15, 0, 0, 0));

        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setHgap(40);
        employmentInfoGrid.setVgap(15);

        employmentInfoGrid.add(createInfoLabel("Department:"), 0, 0);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("department", "N/A")), 1, 0);
        employmentInfoGrid.add(createInfoLabel("Position:"), 0, 1);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("position", "N/A")), 1, 1);
        employmentInfoGrid.add(createInfoLabel("Date Hired:"), 0, 2);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("hire_date", "N/A")), 1, 2);
        employmentInfoGrid.add(createInfoLabel("Employment Status:"), 0, 3);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("status", "N/A")), 1, 3);
        employmentInfoGrid.add(createInfoLabel("Supervisor:"), 0, 4);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("supervisor", "N/A")), 1, 4);

        Label salaryLabel = new Label("Salary Information");
        salaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        salaryLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(salaryLabel, new Insets(15, 0, 0, 0));

        GridPane salaryGrid = new GridPane();
        salaryGrid.setHgap(40);
        salaryGrid.setVgap(15);

        salaryGrid.add(createInfoLabel("Basic Salary:"), 0, 0);
        salaryGrid.add(createValueLabel(data.getOrDefault("basic_salary", "₱0.00")), 1, 0);
        salaryGrid.add(createInfoLabel("Rice Subsidy:"), 0, 1);
        salaryGrid.add(createValueLabel(data.getOrDefault("rice_subsidy", "₱0.00")), 1, 1);
        salaryGrid.add(createInfoLabel("Phone Allowance:"), 0, 2);
        salaryGrid.add(createValueLabel(data.getOrDefault("phone_allowance", "₱0.00")), 1, 2);
        salaryGrid.add(createInfoLabel("Clothing Allowance:"), 0, 3);
        salaryGrid.add(createValueLabel(data.getOrDefault("clothing_allowance", "₱0.00")), 1, 3);

        Label leaveLabel = new Label("Leave Information");
        leaveLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        leaveLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(leaveLabel, new Insets(15, 0, 0, 0));

        // Leave credits from database
        String[] leaveCredits = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(currentUser.getUsername());
        
        GridPane leaveGrid = new GridPane();
        leaveGrid.setHgap(40);
        leaveGrid.setVgap(15);

        leaveGrid.add(createInfoLabel("Total Leave Credits:"), 0, 0);
        leaveGrid.add(createValueLabel(leaveCredits[0]), 1, 0);
        leaveGrid.add(createInfoLabel("Sick Leaves:"), 0, 1);
        leaveGrid.add(createValueLabel(leaveCredits[1]), 1, 1);
        leaveGrid.add(createInfoLabel("Vacation Leaves:"), 0, 2);
        leaveGrid.add(createValueLabel(leaveCredits[2]), 1, 2);

        profileCard.getChildren().addAll(profileHeader, separator, personalInfoLabel, personalInfoGrid,
                                         contactInfoLabel, contactInfoGrid,
                                         govIdLabel, govIdGrid,
                                         employmentInfoLabel, employmentInfoGrid,
                                         salaryLabel, salaryGrid,
                                         leaveLabel, leaveGrid);

        return profileCard;
    }

    /**
     * Create Profile View with back button (kept for compatibility)
     */
    private VBox createProfileViewWithBack() {
        java.util.Map<String, String> data = fetchEmployeeProfileData(currentUser.getUsername());

        VBox container = new VBox(20);
        container.setPadding(new Insets(30, 40, 30, 40));
        container.setStyle("-fx-background-color: #f8fafc;");

        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);

        Button backBtn = new Button("← Back to Dashboard");
        backBtn.setStyle("-fx-background-color: #64748b; -fx-text-fill: white; -fx-font-size: 13; -fx-padding: 8 16; -fx-background-radius: 6;");
        backBtn.setOnAction(e -> {
            BorderPane mainLayout = (BorderPane) stage.getScene().getRoot();
            ScrollPane scrollPane = (ScrollPane) mainLayout.getCenter();
            scrollPane.setContent(createEmployeeCardDashboard());
        });
        
        Label titleLabel = new Label("My Profile");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        header.getChildren().addAll(backBtn, titleLabel);

        VBox profileCard = new VBox(20);
        profileCard.setPadding(new Insets(30));
        profileCard.setStyle("-fx-background-color: white; -fx-background-radius: 12;" +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");
        profileCard.setMaxWidth(700);

        HBox profileHeader = new HBox(20);
        profileHeader.setAlignment(Pos.CENTER_LEFT);

        String[] nameParts = currentUser.getFullName().split(" ");
        String initials = nameParts.length >= 2
            ? String.valueOf(nameParts[0].charAt(0)) + nameParts[nameParts.length - 1].charAt(0)
            : String.valueOf(nameParts[0].charAt(0));

        StackPane avatarCircle = new StackPane();
        avatarCircle.setMinSize(80, 80);
        avatarCircle.setMaxSize(80, 80);
        avatarCircle.setStyle("-fx-background-color: #008080; -fx-background-radius: 40;");
        Label avatarLabel = new Label(initials.toUpperCase());
        avatarLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        avatarLabel.setTextFill(Color.WHITE);
        avatarCircle.getChildren().add(avatarLabel);

        VBox nameBox = new VBox(5);
        Label nameLabel = new Label(currentUser.getFullName());
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        nameLabel.setTextFill(Color.web("#1e293b"));

        Label roleLabel = new Label(currentUser.getRole().getDisplayName());
        roleLabel.setFont(Font.font("Segoe UI", 14));
        roleLabel.setTextFill(Color.web("#64748b"));

        Label statusLabel = new Label("● Active");
        statusLabel.setFont(Font.font("Segoe UI", 12));
        statusLabel.setTextFill(Color.web("#22c55e"));

        nameBox.getChildren().addAll(nameLabel, roleLabel, statusLabel);

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button editBtn = new Button("Edit Profile");
        editBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        editBtn.setOnAction(e -> showAlert("Edit Profile", "Profile editing form would open here\n\nFields that can be edited:\n- Phone Number\n- Address\n- Emergency Contact\n- Profile Picture"));

        profileHeader.getChildren().addAll(avatarCircle, nameBox, spacer, editBtn);

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #e2e8f0;");

        Label personalInfoLabel = new Label("Personal Information");
        personalInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        personalInfoLabel.setTextFill(Color.web("#1e293b"));

        GridPane personalInfoGrid = new GridPane();
        personalInfoGrid.setHgap(40);
        personalInfoGrid.setVgap(15);

        personalInfoGrid.add(createInfoLabel("Employee ID:"), 0, 0);
        personalInfoGrid.add(createValueLabel(currentUser.getUsername()), 1, 0);

        personalInfoGrid.add(createInfoLabel("Full Name:"), 0, 1);
        personalInfoGrid.add(createValueLabel(currentUser.getFullName()), 1, 1);

        personalInfoGrid.add(createInfoLabel("Date of Birth:"), 0, 2);
        personalInfoGrid.add(createValueLabel(data.getOrDefault("birth_date", "N/A")), 1, 2);

        personalInfoGrid.add(createInfoLabel("Gender:"), 0, 3);
        personalInfoGrid.add(createValueLabel(data.getOrDefault("gender", "N/A")), 1, 3);

        personalInfoGrid.add(createInfoLabel("Marital Status:"), 0, 4);
        personalInfoGrid.add(createValueLabel(data.getOrDefault("marital_status", "N/A")), 1, 4);

        Label employmentInfoLabel = new Label("Employment Information");
        employmentInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        employmentInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(employmentInfoLabel, new Insets(15, 0, 0, 0));

        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setHgap(40);
        employmentInfoGrid.setVgap(15);

        employmentInfoGrid.add(createInfoLabel("Department:"), 0, 0);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("department", "N/A")), 1, 0);

        employmentInfoGrid.add(createInfoLabel("Position:"), 0, 1);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("position", "N/A")), 1, 1);

        employmentInfoGrid.add(createInfoLabel("Date Hired:"), 0, 2);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("hire_date", "N/A")), 1, 2);

        employmentInfoGrid.add(createInfoLabel("Employment Status:"), 0, 3);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("status", "N/A")), 1, 3);

        employmentInfoGrid.add(createInfoLabel("Supervisor:"), 0, 4);
        employmentInfoGrid.add(createValueLabel(data.getOrDefault("supervisor", "N/A")), 1, 4);

        Label contactInfoLabel = new Label("Contact Information");
        contactInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        contactInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(contactInfoLabel, new Insets(15, 0, 0, 0));
        
        GridPane contactInfoGrid = new GridPane();
        contactInfoGrid.setHgap(40);
        contactInfoGrid.setVgap(15);

        contactInfoGrid.add(createInfoLabel("Email Address:"), 0, 0);
        contactInfoGrid.add(createValueLabel(currentUser.getUsername().toLowerCase() + "@motorph.com"), 1, 0);

        contactInfoGrid.add(createInfoLabel("Address:"), 0, 1);

        VBox addressContainer2 = new VBox(2);
        Label addressLabel2 = createValueLabel(data.getOrDefault("address", "N/A"));
        TextField addressField2 = createEditableField("address", data.getOrDefault("address", "N/A"));
        addressContainer2.getChildren().addAll(addressLabel2, addressField2);
        contactInfoGrid.add(addressContainer2, 1, 1);

        Label govIdLabel = new Label("Government Identifiers");
        govIdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        govIdLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(govIdLabel, new Insets(15, 0, 0, 0));

        GridPane govIdGrid = new GridPane();
        govIdGrid.setHgap(40);
        govIdGrid.setVgap(15);

        govIdGrid.add(createInfoLabel("Tax ID (TIN):"), 0, 0);
        govIdGrid.add(createValueLabel(data.getOrDefault("tin_number", "N/A")), 1, 0);

        govIdGrid.add(createInfoLabel("SSS Number:"), 0, 1);
        govIdGrid.add(createValueLabel(data.getOrDefault("sss_number", "N/A")), 1, 1);

        govIdGrid.add(createInfoLabel("PhilHealth:"), 0, 2);
        govIdGrid.add(createValueLabel(data.getOrDefault("philhealth_number", "N/A")), 1, 2);

        govIdGrid.add(createInfoLabel("Pag-IBIG (HDMF):"), 0, 3);
        govIdGrid.add(createValueLabel(data.getOrDefault("pagibig_number", "N/A")), 1, 3);

        Label salaryLabel = new Label("Salary Information");
        salaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        salaryLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(salaryLabel, new Insets(15, 0, 0, 0));

        GridPane salaryGrid = new GridPane();
        salaryGrid.setHgap(40);
        salaryGrid.setVgap(15);

        salaryGrid.add(createInfoLabel("Basic Salary:"), 0, 0);
        salaryGrid.add(createValueLabel(data.getOrDefault("basic_salary", "₱0.00")), 1, 0);

        salaryGrid.add(createInfoLabel("Rice Subsidy:"), 0, 1);
        salaryGrid.add(createValueLabel(data.getOrDefault("rice_subsidy", "₱0.00")), 1, 1);

        salaryGrid.add(createInfoLabel("Phone Allowance:"), 0, 2);
        salaryGrid.add(createValueLabel(data.getOrDefault("phone_allowance", "₱0.00")), 1, 2);

        salaryGrid.add(createInfoLabel("Clothing Allowance:"), 0, 3);
        salaryGrid.add(createValueLabel(data.getOrDefault("clothing_allowance", "₱0.00")), 1, 3);

        Label leaveLabel = new Label("Leave Information");
        leaveLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        leaveLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(leaveLabel, new Insets(15, 0, 0, 0));

        GridPane leaveGrid = new GridPane();
        leaveGrid.setHgap(40);
        leaveGrid.setVgap(15);

        String[] leaveCredits = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(currentUser.getUsername());

        leaveGrid.add(createInfoLabel("Total Leave Credits:"), 0, 0);
        leaveGrid.add(createValueLabel(leaveCredits[0]), 1, 0);

        leaveGrid.add(createInfoLabel("Sick Leaves:"), 0, 1);
        leaveGrid.add(createValueLabel(leaveCredits[1]), 1, 1);

        leaveGrid.add(createInfoLabel("Vacation Leaves:"), 0, 2);
        leaveGrid.add(createValueLabel(leaveCredits[2]), 1, 2);

        profileCard.getChildren().addAll(profileHeader, separator, personalInfoLabel, personalInfoGrid,
                                         contactInfoLabel, contactInfoGrid,
                                         govIdLabel, govIdGrid,
                                         employmentInfoLabel, employmentInfoGrid,
                                         salaryLabel, salaryGrid,
                                         leaveLabel, leaveGrid);

        container.getChildren().addAll(header, profileCard);
        return container;
    }
    
    private java.util.Map<String, String> fetchEmployeeProfileData(String employeeId) {
        java.util.Map<String, String> data = new java.util.HashMap<>();
        String sql = "SELECT e.emp_id, e.first_name, e.last_name, e.birthday, e.gender, e.phone_number, " +
                     "e.hire_date, e.termination_date, e.supervisor_id, e.marital_status, " +
                     "jp.position_name, d.department_name, es.status_name, " +
                     "cp.basic_salary, cp.rice_subsidy, cp.phone_allowance, cp.clothing_allowance, " +
                     "gov.sss_number, gov.philhealth_number, gov.pagibig_number, gov.tin_number, " +
                     "sup.first_name as supervisor_first_name, sup.last_name as supervisor_last_name, " +
                     "addr.street_number, addr.street_name, addr.barangay_name, addr.city, addr.province, addr.post_code " +
                     "FROM employee e " +
                     "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                     "LEFT JOIN department d ON e.department_id = d.department_id " +
                     "LEFT JOIN employment_status es ON e.status_id = es.status_id " +
                     "LEFT JOIN compensation_package cp ON e.emp_id = cp.emp_id " +
                     "LEFT JOIN government_id gov ON e.emp_id = gov.emp_id " +
                     "LEFT JOIN employee sup ON e.supervisor_id = sup.emp_id " +
                     "LEFT JOIN employee_address ea ON e.emp_id = ea.emp_id " +
                     "LEFT JOIN address addr ON ea.add_id = addr.add_id " +
                     "WHERE e.emp_id = ?";
        try (java.sql.Connection conn = MySQLDatabaseConnection.getInstance().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, employeeId);
            java.sql.ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                data.put("gender", getStringOrDefault(rs, "gender", "N/A"));
                data.put("marital_status", getStringOrDefault(rs, "marital_status", "N/A"));
                data.put("birth_date", getStringOrDefault(rs, "birthday", "N/A"));
                data.put("phone_number", getStringOrDefault(rs, "phone_number", "N/A"));
                data.put("hire_date", getStringOrDefault(rs, "hire_date", "N/A"));
                data.put("status", getStringOrDefault(rs, "status_name", "N/A")); // status_name comes from employment_status lookup table
                
                // Position and Department
                data.put("position", getStringOrDefault(rs, "position_name", "N/A"));
                data.put("department", getStringOrDefault(rs, "department_name", "N/A"));
                
                // Supervisor name
                String supervisorFirst = getStringOrDefault(rs, "supervisor_first_name", "");
                String supervisorLast = getStringOrDefault(rs, "supervisor_last_name", "");
                if (!supervisorFirst.isEmpty() && !supervisorLast.isEmpty()) {
                    data.put("supervisor", supervisorFirst + " " + supervisorLast);
                } else {
                    data.put("supervisor", "N/A");
                }
                
                // Address - build from joined address columns
                StringBuilder addr = new StringBuilder();
                String streetNumber = rs.getString("street_number");
                String streetName = rs.getString("street_name");
                String barangay = rs.getString("barangay_name");
                String city = rs.getString("city");
                String province = rs.getString("province");
                String postCode = rs.getString("post_code");
                
                if (streetNumber != null && !streetNumber.trim().isEmpty()) {
                    addr.append(streetNumber.trim());
                }
                if (streetName != null && !streetName.trim().isEmpty()) {
                    if (addr.length() > 0) addr.append(" ");
                    addr.append(streetName.trim());
                }
                if (barangay != null && !barangay.trim().isEmpty()) {
                    if (addr.length() > 0) addr.append(", ");
                    addr.append(barangay.trim());
                }
                if (city != null && !city.trim().isEmpty()) {
                    if (addr.length() > 0) addr.append(", ");
                    addr.append(city.trim());
                }
                if (province != null && !province.trim().isEmpty()) {
                    if (addr.length() > 0) addr.append(", ");
                    addr.append(province.trim());
                }
                if (postCode != null && !postCode.trim().isEmpty()) {
                    if (addr.length() > 0) addr.append(" ");
                    addr.append(postCode.trim());
                }
                data.put("address", addr.length() > 0 ? addr.toString() : "N/A");
                
                // Government IDs from joined table
                data.put("tin_number", getStringOrDefault(rs, "tin_number", "N/A"));
                data.put("sss_number", getStringOrDefault(rs, "sss_number", "N/A"));
                data.put("philhealth_number", getStringOrDefault(rs, "philhealth_number", "N/A"));
                data.put("pagibig_number", getStringOrDefault(rs, "pagibig_number", "N/A"));
                
                // Salary from joined table - handle null values
                double basicSalary = rs.getDouble("basic_salary");
                if (rs.wasNull()) basicSalary = 0;
                double riceSubsidy = rs.getDouble("rice_subsidy");
                if (rs.wasNull()) riceSubsidy = 0;
                double phoneAllowance = rs.getDouble("phone_allowance");
                if (rs.wasNull()) phoneAllowance = 0;
                double clothingAllowance = rs.getDouble("clothing_allowance");
                if (rs.wasNull()) clothingAllowance = 0;
                
                data.put("basic_salary", formatCurrency(basicSalary));
                data.put("rice_subsidy", formatCurrency(riceSubsidy));
                data.put("phone_allowance", formatCurrency(phoneAllowance));
                data.put("clothing_allowance", formatCurrency(clothingAllowance));
                
            }
        } catch (Exception e) {
            System.err.println("Error fetching employee profile: " + e.getMessage());
        }
        return data;
    }
    
    
    protected String getStringOrDefault(java.sql.ResultSet rs, String column, String defaultVal) {
        try {
            String val = rs.getString(column);
            return (val != null && !val.isEmpty()) ? val : defaultVal;
        } catch (Exception e) {
            return defaultVal;
        }
    }
    
    protected String formatCurrency(double amount) {
        return "₱" + String.format("%,.2f", amount);
    }
    
    
    /**
     * Create an info label for profile sections
     */
    private Label createInfoLabel(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", 13));
        label.setTextFill(Color.web("#64748b"));
        label.setMinWidth(140);
        return label;
    }
    
    /**
     * Create a value label for profile sections
     */
    private Label createValueLabel(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        label.setTextFill(Color.web("#1e293b"));
        label.setWrapText(true);
        label.setMaxWidth(300);
        label.setAlignment(Pos.TOP_LEFT);
        return label;
    }
    
    /**
     * Get actual employee count from database
     * @return Number of active employees (excluding terminated/resigned)
     */
    protected int getActualEmployeeCount() {
        return DashboardDataService.getActualEmployeeCount();
    }

    /**
     * Get actual count of employees on approved leave today
     * @return Number of employees on approved leave for current date
     */
    protected int getEmployeesOnLeaveToday() {
        return DashboardDataService.getEmployeesOnLeaveToday();
    }

    /**
     * Get current user's latest leave status
     * @return [statusText, colorHex] for current user's leave status
     */
    private String[] getCurrentUserLeaveStatus() {
        return com.motorph.payroll.service.DashboardDataService.getLatestLeaveStatus(currentUser.getUsername());
    }

    /**
     * Refresh dashboard statistics (call after data changes)
     */
    private void refreshDashboardStats() {
        try {
            // Refresh main dashboard stats if it exists
            if (employeeContentArea != null && employeeDashboardPanel != null) {
                // Rebuild the dashboard to show updated stats
                this.employeeDashboardPanel = createEmployeeCardDashboard();
                this.employeeDashboardPanel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                employeeContentArea.getChildren().setAll(this.employeeDashboardPanel);
                System.out.println("Employee dashboard stats refreshed");
            }
            
        } catch (Exception ex) {
            System.err.println("Error refreshing dashboard stats: " + ex.getMessage());
        }
    }

    /**
     * Create HR Card Dashboard (no sidebar)
     */
    protected VBox createHRCardDashboard() {
        // Get actual employee count and leave count
        int actualEmployeeCount = getActualEmployeeCount();
        int employeesOnLeave = getEmployeesOnLeaveToday();
        
        java.util.List<StatCardCfg> stats = java.util.List.of(
            new StatCardCfg("Total Employees", String.valueOf(actualEmployeeCount), AppIcons.TEAM, "#008080", () -> {
                addTransactionToHistory("Employee Management Accessed");
                navigateToHRModule(createEmployeeManagementCardWithBack());
            }, () -> String.valueOf(getActualEmployeeCount())),
            new StatCardCfg("Present Today", String.valueOf(getEmployeesPresentToday()), AppIcons.ATTENDANCE, "#22c55e", () -> {
                addTransactionToHistory("Attendance Details Viewed");
                int _clocked = getEmployeesPresentToday();
                int _lv      = getEmployeesOnLeaveToday();
                int _tot     = getActualEmployeeCount();
                int _absent  = Math.max(0, _tot - _clocked - _lv);
                Alert _a = new Alert(Alert.AlertType.CONFIRMATION);
                _a.setTitle("Attendance — Today");
                _a.setHeaderText("Today's Attendance Summary");
                _a.setContentText(
                    "Clocked In Today :  " + _clocked + " employee(s)\n" +
                    "On Approved Leave:  " + _lv      + " employee(s)\n" +
                    "Not Yet Arrived  :  " + _absent  + " employee(s)\n" +
                    "Total Active     :  " + _tot     + " employee(s)\n\n" +
                    "\u26a0 Note: Attendance is tracked via clock-in/clock-out\n" +
                    "  in the Attendance Tracking module.\n" +
                    "  Employee system logins are NOT counted\n" +
                    "  as attendance check-ins.\n\n" +
                    "Open Attendance Tracking module?");
                _a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                _a.showAndWait().ifPresent(_r -> {
                    if (_r == ButtonType.YES)
                        navigateToHRModule(createHRAttendanceTrackingView());
                });
            }, () -> String.valueOf(getEmployeesPresentToday())),
            new StatCardCfg("On Leave Today", String.valueOf(employeesOnLeave), AppIcons.LEAVE, "#d97706", () -> {
                addTransactionToHistory("Leave Details Viewed");
                showAlert("Leave Today", "On Leave Today: " + getEmployeesOnLeaveToday() + " employees");
            }, () -> String.valueOf(getEmployeesOnLeaveToday()))
        );
        java.util.List<ModuleCfg> modules = java.util.List.of(
            new ModuleCfg(AppIcons.TEAM,       "Employee Management", "Add, edit, delete employees",     "#008080", () -> {
                addTransactionToHistory("Employee Management Accessed");
                navigateToHRModule(createEmployeeManagementCardWithBack());
            }),
            new ModuleCfg(AppIcons.ATTENDANCE, "Attendance Tracking", "Monitor time and attendance",     "#22c55e", () -> {
                addTransactionToHistory("Attendance Tracking Accessed");
                navigateToHRModule(createHRAttendanceTrackingView());
            }),
            new ModuleCfg(AppIcons.LEAVE,      "Leave Management",    "Process leave requests",          "#d97706", () -> {
                addTransactionToHistory("Leave Management Accessed");
                navigateToHRModule(createHRLeaveManagementView());
            })
        );
        return createRoleCardDashboard("HR Department Dashboard", stats, modules);
    }

    /**
     * Open HR Reports module
     */
    protected void openHRReports() {
        try {
            Stage reportsStage = new Stage();
            reportsStage.initModality(Modality.APPLICATION_MODAL);
            reportsStage.setTitle("HR Reports - MotorPH");
            reportsStage.setWidth(900);
            reportsStage.setHeight(700);
            
            VBox layout = new VBox(15);
            layout.setPadding(new Insets(25));
            layout.setStyle("-fx-background-color: #f8f9fa;");
            
            // Header
            Label titleLabel = new Label("HR Analytics & Reports");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
            titleLabel.setTextFill(Color.web("#2c3e50"));
            
            // Report type selection
            HBox reportBox = new HBox(15);
            reportBox.setAlignment(Pos.CENTER_LEFT);
            reportBox.setPadding(new Insets(10, 0, 10, 0));
            
            Label reportLabel = new Label("Select Report:");
            reportLabel.setFont(Font.font("Segoe UI", 13));
            
            ComboBox<String> reportType = new ComboBox<>();
            reportType.getItems().addAll(
                "Headcount Report",
                "Attendance Summary",
                "Leave Balance Report",
                "Turnover Report",
                "Performance Summary"
            );
            reportType.setValue("Headcount Report");
            reportType.setPrefWidth(200);
            
            Button generateReportBtn = new Button("Generate Report");
            generateReportBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5;");
            
            Button exportPdfBtn = new Button("Export as PDF");
            exportPdfBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 5;");
            
            reportBox.getChildren().addAll(reportLabel, reportType, generateReportBtn, exportPdfBtn);
            
            // Report preview area
            Label previewLabel = new Label("Report Preview");
            previewLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            previewLabel.setTextFill(Color.web("#495057"));
            
            // Sample headcount report table
            TableView<String[]> reportTable = new TableView<>();
            reportTable.setPrefHeight(400);
            reportTable.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5;");
            
            TableColumn<String[], String> deptCol = new TableColumn<>("Department");
            deptCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[0]));
            deptCol.setPrefWidth(150);
            
            TableColumn<String[], String> headcountCol = new TableColumn<>("Headcount");
            headcountCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[1]));
            headcountCol.setPrefWidth(100);
            
            TableColumn<String[], String> activeCol = new TableColumn<>("Active");
            activeCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[2]));
            activeCol.setPrefWidth(80);
            
            TableColumn<String[], String> inactiveCol = new TableColumn<>("Inactive");
            inactiveCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[3]));
            inactiveCol.setPrefWidth(80);
            
            TableColumn<String[], String> newHiresCol = new TableColumn<>("New Hires (YTD)");
            newHiresCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue()[4]));
            newHiresCol.setPrefWidth(120);
            
            reportTable.getColumns().addAll(deptCol, headcountCol, activeCol, inactiveCol, newHiresCol);
            
            // Sample data
            reportTable.getItems().addAll(
                new String[]{"Executive", "4", "4", "0", "0"},
                new String[]{"Finance", "8", "8", "0", "1"},
                new String[]{"HR", "5", "5", "0", "0"},
                new String[]{"IT", "12", "11", "1", "2"},
                new String[]{"Marketing", "6", "6", "0", "1"},
                new String[]{"Operations", "20", "19", "1", "3"}
            );
            
            // Close button
            Button closeBtn = new Button("Close");
            closeBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 10 25; -fx-background-radius: 5;");
            closeBtn.setOnAction(e -> reportsStage.close());
            
            layout.getChildren().addAll(titleLabel, reportBox, previewLabel, reportTable, closeBtn);
            
            Scene scene = new Scene(layout);
            reportsStage.setScene(scene);
            reportsStage.show();
            
        } catch (Exception e) {
            showAlert("Error", "Could not open HR Reports: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /**
     * Create a module card for dashboard grid. Style matches employee dashboard:
     * no circular icon background, icon + text centred, teal hover.
     */
    protected VBox createModuleCard(AppIcons icon, String title, String description, String color) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(22));
        card.setPrefSize(240, 155);
        card.setMaxSize(240, 155);
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-cursor: hand;" +
                     "-fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10;");

        ImageView iconView = icon.toImageView(32);

        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLabel.setTextFill(Color.web("#1e293b"));
        titleLabel.setAlignment(Pos.CENTER);

        Label descLabel = new Label(description);
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.web("#64748b"));
        descLabel.setWrapText(true);
        descLabel.setMaxWidth(196);
        descLabel.setAlignment(Pos.CENTER);
        descLabel.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        card.getChildren().addAll(iconView, titleLabel, descLabel);

        // Hover: teal theme, consistent with employee dashboard
        card.setOnMouseEntered(e -> {
            card.setStyle("-fx-background-color: #e0f2f1; -fx-background-radius: 10; -fx-cursor: hand;" +
                         "-fx-border-color: #008080; -fx-border-width: 1; -fx-border-radius: 10;" +
                         "-fx-effect: dropshadow(gaussian, rgba(0,128,128,0.2), 12, 0, 0, 4);");
        });
        card.setOnMouseExited(e -> {
            card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; -fx-cursor: hand;" +
                         "-fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10;");
        });

        return card;
    }

    /**
     * Employee Management Card with back button for HR
     */
    protected VBox createEmployeeManagementCardWithBack() {
        VBox container = new VBox(20);
        container.setPadding(new Insets(30, 40, 30, 40));
        container.setStyle("-fx-background-color: #f8fafc;");

        // Back button header - use standardized structure
        HBox header = createStandardHeader("Back to Dashboard", "Employee Management", "#008080");
        
        // Override back button action for employee management
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> {
            navigateBackToDashboard();
        });

        // Reuse existing employee management card
        VBox empMgmtCard = createEmployeeManagementCard();
        
        container.getChildren().addAll(header, empMgmtCard);
        return container;
    }

    /**
     * Create HR Department Dashboard with Employee Management card
     */
    protected VBox createHRDepartmentDashboard() {
        VBox dashboard = new VBox(20);
        dashboard.setPadding(new Insets(30, 40, 30, 40));
        dashboard.setStyle("-fx-background-color: #f8fafc;");
        dashboard.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        dashboard.setFillWidth(true);

        // Header with back button
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);
        
        Button backBtn = new Button("← Back to Dashboard");
        backBtn.setStyle("-fx-background-color: #64748b; -fx-text-fill: white; -fx-font-size: 13; -fx-padding: 8 16; -fx-background-radius: 6;");
        backBtn.setOnAction(e -> {
            BorderPane mainLayout = (BorderPane) stage.getScene().getRoot();
            ScrollPane scrollPane = (ScrollPane) mainLayout.getCenter();
            scrollPane.setContent(createStakeholderDashboard());
        });
        
        Label titleLabel = new Label("HR Department - Employee Management");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        header.getChildren().addAll(backBtn, titleLabel);

        // Employee Management Card
        VBox empMgmtCard = createEmployeeManagementCard();
        
        dashboard.getChildren().addAll(header, empMgmtCard);
        return dashboard;
    }

    /**
     * Create Employee Management Card with search and CRUD buttons
     */
    protected VBox createEmployeeManagementCard() {
        VBox card = new VBox(15);
        card.setPadding(new Insets(25));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12;" +
                     "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");
        card.setMaxWidth(Double.MAX_VALUE);

        HBox cardHeader = new HBox(10);
        cardHeader.setAlignment(Pos.CENTER_LEFT);
        Label cardTitle = new Label("Employee Management");
        cardTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        cardTitle.setTextFill(Color.web("#1e293b"));
        cardHeader.getChildren().addAll(AppIcons.TEAM.toImageView(32), cardTitle);

        HBox searchSection = new HBox(10);
        searchSection.setAlignment(Pos.CENTER_LEFT);
        TextField searchField = new TextField();
        searchField.setPromptText("Search by name, ID, position, or department...");
        searchField.setPrefWidth(420);
        searchField.setStyle("-fx-border-color: #e2e8f0; -fx-border-radius: 6; -fx-padding: 10;");
        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-padding: 10 20; -fx-background-radius: 6;");
        searchSection.getChildren().addAll(searchField, searchBtn, clearBtn);

        HBox crudButtons = new HBox(12);
        crudButtons.setAlignment(Pos.CENTER_LEFT);
        // Industry standard: uniform 130px width, primary green / neutral greys for inactive
        String btnBase = "-fx-font-weight: bold; -fx-padding: 9 0; -fx-background-radius: 5; -fx-text-fill: white; -fx-min-width: 130; -fx-pref-width: 130;";
        Button addBtn    = new Button("＋ Add Employee");
        addBtn.setStyle("-fx-background-color: #16a34a; " + btnBase);
        Button updateBtn = new Button("✎ Update");
        updateBtn.setStyle("-fx-background-color: #d97706; " + btnBase);
        updateBtn.setDisable(true);
        Button deleteBtn = new Button("✕ Delete");
        deleteBtn.setStyle("-fx-background-color: #dc2626; " + btnBase);
        deleteBtn.setDisable(true);
        Button viewBtn   = new Button("👁 View Profile");
        viewBtn.setStyle("-fx-background-color: #2563eb; " + btnBase);
        viewBtn.setDisable(true);
        crudButtons.getChildren().addAll(addBtn, updateBtn, deleteBtn, viewBtn);

        // Columns: [empId, fullName, position, department, status]
        TableView<String[]> empTable = new TableView<>();
        empTable.setPrefHeight(400);
        empTable.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        empTable.setPlaceholder(new Label("No employees found."));

        TableColumn<String[], String> empIdCol = new TableColumn<>("Employee ID");
        empIdCol.setPrefWidth(100);
        empIdCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));

        TableColumn<String[], String> nameCol = new TableColumn<>("Full Name");
        nameCol.setPrefWidth(180);
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));

        TableColumn<String[], String> positionCol = new TableColumn<>("Position");
        positionCol.setPrefWidth(160);
        positionCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));

        TableColumn<String[], String> deptCol = new TableColumn<>("Department");
        deptCol.setPrefWidth(150);
        deptCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));

        TableColumn<String[], String> statusCol = new TableColumn<>("Employment Status");
        statusCol.setPrefWidth(130);
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));

        TableColumn<String[], String> supervisorCol = new TableColumn<>("Supervisor");
        supervisorCol.setPrefWidth(160);
        supervisorCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));

        TableColumn<String[], String> hireDateCol = new TableColumn<>("Hire Date");
        hireDateCol.setPrefWidth(100);
        hireDateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));

        TableColumn<String[], String> maritalCol = new TableColumn<>("Marital Status");
        maritalCol.setPrefWidth(110);
        maritalCol.setCellValueFactory(d -> { String[] r = d.getValue(); if (r.length <= 7) { System.err.println("SHORT ROW[maritalCol] len=" + r.length + " row=" + java.util.Arrays.toString(r)); return new javafx.beans.property.SimpleStringProperty(""); } return new javafx.beans.property.SimpleStringProperty(r[7]); });

        // Logical order: ID, Name, Dept, Position, Employment Status, Marital Status, Hire Date, Supervisor
        empTable.getColumns().addAll(empIdCol, nameCol, deptCol, positionCol, statusCol, maritalCol, hireDateCol, supervisorCol);

        java.util.List<String[]> allEmployees =
            com.motorph.payroll.service.DashboardDataService.getAllEmployeesForManagement();
        empTable.getItems().addAll(allEmployees);

        empTable.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
        empTable.getSelectionModel().getSelectedItems().addListener(
            (javafx.collections.ListChangeListener<String[]>) change -> {
                int n = empTable.getSelectionModel().getSelectedItems().size();
                updateBtn.setDisable(n != 1);
                viewBtn.setDisable(n != 1);
                deleteBtn.setDisable(n == 0);
                deleteBtn.setText(n > 1 ? "✕ Delete (" + n + ")" : "✕ Delete");
            });

        empTable.setOnMouseClicked(evt -> {
            if (evt.getClickCount() == 2 && evt.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                String[] sel = empTable.getSelectionModel().getSelectedItem();
                if (sel != null) openEmployeeProfileDialog(sel[0]);
            }
        });

        // Enter key triggers search (both approaches for reliability)
        searchField.setOnAction(ke -> searchBtn.fire());
        searchField.setOnKeyPressed(ke -> {
            if (ke.getCode() == javafx.scene.input.KeyCode.ENTER) searchBtn.fire();
        });
        searchBtn.setOnAction(e -> {
            String term = searchField.getText().toLowerCase().trim();
            empTable.getItems().clear();
            if (term.isEmpty()) { empTable.getItems().addAll(allEmployees); return; }
            for (String[] emp : allEmployees) {
                if (emp[0].toLowerCase().contains(term) || emp[1].toLowerCase().contains(term)
                        || emp[2].toLowerCase().contains(term) || emp[3].toLowerCase().contains(term)
                        || emp[5].toLowerCase().contains(term)) {
                    empTable.getItems().add(emp);
                }
            }
        });
        clearBtn.setOnAction(e -> { searchField.clear(); empTable.getItems().setAll(allEmployees); });

        addBtn.setOnAction(e -> openAddEmployeeDialog(empTable, allEmployees));

        updateBtn.setOnAction(e -> {
            String[] selected = empTable.getSelectionModel().getSelectedItem();
            if (selected == null) { showAlert("No Selection", "Please select an employee to update."); return; }
            openUpdateEmployeeDialog(selected, empTable, allEmployees);
        });

        deleteBtn.setOnAction(e -> {
            java.util.List<String[]> selected = new java.util.ArrayList<>(empTable.getSelectionModel().getSelectedItems());
            if (selected.isEmpty()) return;
            int count = selected.size();
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Employee" + (count > 1 ? "s" : ""));
            confirm.setHeaderText("Delete " + count + " employee" + (count > 1 ? "s" : "") + "?");
            StringBuilder content = new StringBuilder();
            for (String[] emp : selected) content.append("- ").append(emp[1]).append(" (").append(emp[0]).append(")\n");
            content.append("\nThis action cannot be undone.");
            confirm.setContentText(content.toString());
            confirm.showAndWait().ifPresent(response -> {
                if (response != ButtonType.OK) return;
                java.util.List<String> empIds = new java.util.ArrayList<>();
                for (String[] emp : selected) empIds.add(emp[0]);
                String errorMsg = com.motorph.payroll.service.DashboardDataService.deleteEmployees(empIds);
                if (errorMsg == null) {
                    empTable.getItems().removeAll(selected);
                    allEmployees.removeAll(selected);
                    showAlert("Success", selected.size() + " employee" + (selected.size() > 1 ? "s" : "") + " deleted successfully.");
                } else {
                    showAlert("Error", "Could not delete. No changes made.\n\n" + errorMsg);
                }
            });
        });

        viewBtn.setOnAction(e -> {
            String[] selected = empTable.getSelectionModel().getSelectedItem();
            if (selected == null) { showAlert("No Selection", "Please select an employee to view."); return; }
            openEmployeeProfileDialog(selected[0]);
        });

        card.getChildren().addAll(cardHeader, new Separator(), searchSection, crudButtons, empTable);
        return card;
    }

    /**
     * Helper method to add numeric-only input filter for money fields
     */
    private void addNumericInputFilter(TextField field) {
        field.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*(\\.\\d{0,2})?")) {
                field.setText(oldValue);
            }
        });
    }
    
    /**
     * Helper method to add phone number input filter
     */
    private void addPhoneInputFilter(TextField field) {
        field.textProperty().addListener((observable, oldValue, newValue) -> {
            // Allow only digits, optional + at start, and max 15 characters
            if (!newValue.matches("\\+?\\d{0,15}")) {
                field.setText(oldValue);
            }
        });
    }
    
    /**
     * Shared method to setup input filters for employee fields (used by both ADD and UPDATE dialogs)
     */
    private void setupEmployeeFieldInputFilters(TextField phoneField, 
                                              TextField basicSalaryField, 
                                              TextField riceSubsidyField, 
                                              TextField phoneAllowanceField, 
                                              TextField clothingAllowanceField) {
        // Add input filters to all relevant fields
        addPhoneInputFilter(phoneField);
        addNumericInputFilter(basicSalaryField);
        addNumericInputFilter(riceSubsidyField);
        addNumericInputFilter(phoneAllowanceField);
        addNumericInputFilter(clothingAllowanceField);
    }

    /**
     * Shared validation method for employee data (used by both ADD and UPDATE dialogs)
     */
    private StringBuilder validateEmployeeData(String firstName, String lastName, String email,
            String streetNumber, String streetName, String barangay, String city, String province, String postalCode,
            String phoneNumber, String position, String department, String status,
            String basicSalary, String riceSubsidy, String phoneAllowance, String clothingAllowance,
            boolean validateEmailFormat, boolean validateStatus) {
        
        StringBuilder errors = new StringBuilder();
        
        // Personal information validation
        if (firstName.isEmpty()) errors.append("- First name is required\n");
        if (lastName.isEmpty()) errors.append("- Last name is required\n");
        
        // Address fields validation
        if (streetNumber.isEmpty()) errors.append("- Street number is required\n");
        if (streetName.isEmpty()) errors.append("- Street name is required\n");
        if (barangay.isEmpty()) errors.append("- Barangay is required\n");
        if (city.isEmpty()) errors.append("- City is required\n");
        if (province.isEmpty()) errors.append("- Province is required\n");
        if (postalCode.isEmpty()) errors.append("- Postal code is required\n");
        
        // Contact information validation
        if (phoneNumber.isEmpty()) errors.append("- Phone number is required\n");
        
        // Employment validation
        if (position == null) errors.append("- Position is required\n");
        if (department == null) errors.append("- Department is required\n");
        if (validateStatus && status == null) errors.append("- Status is required\n");
        
        // Email validation (only if format validation is requested)
        if (validateEmailFormat && !email.isEmpty() && !com.motorph.payroll.util.ValidationUtil.isValidEmail(email)) {
            errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getEmailErrorMessage()).append("\n");
        }
        
        // Salary and allowances validation
        if (basicSalary.isEmpty()) errors.append("- Basic salary is required\n");
        if (riceSubsidy.isEmpty()) errors.append("- Rice subsidy is required\n");
        if (phoneAllowance.isEmpty()) errors.append("- Phone allowance is required\n");
        if (clothingAllowance.isEmpty()) errors.append("- Clothing allowance is required\n");
        
        // Numeric validation - no negative values allowed
        try {
            double basicSalaryValue = Double.parseDouble(basicSalary);
            if (basicSalaryValue <= 0) errors.append("- Basic salary must be greater than zero\n");
        } catch (NumberFormatException ex) {
            errors.append("- Basic salary must be a valid number\n");
        }
        
        try {
            double riceValue = Double.parseDouble(riceSubsidy);
            if (riceValue < 0) errors.append("- Rice subsidy cannot be negative\n");
        } catch (NumberFormatException ex) {
            errors.append("- Rice subsidy must be a valid number\n");
        }
        
        try {
            double phoneValue = Double.parseDouble(phoneAllowance);
            if (phoneValue < 0) errors.append("- Phone allowance cannot be negative\n");
        } catch (NumberFormatException ex) {
            errors.append("- Phone allowance must be a valid number\n");
        }
        
        try {
            double clothingValue = Double.parseDouble(clothingAllowance);
            if (clothingValue < 0) errors.append("- Clothing allowance cannot be negative\n");
        } catch (NumberFormatException ex) {
            errors.append("- Clothing allowance must be a valid number\n");
        }
        
        return errors;
    }

    /**
     * Add Employee dialog
     * Sections: Personal Info, Address, Employment, Government IDs, Compensation.
     */
    protected void openAddEmployeeDialog(TableView<String[]> table, java.util.List<String[]> allEmployees) {
        Stage addStage = new Stage();
        addStage.initModality(Modality.APPLICATION_MODAL);
        addStage.setTitle("Add New Employee - MotorPH");
        addStage.setWidth(750);
        addStage.setHeight(830);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f8f9fa;");
        
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        
        // Header
        Label titleLabel = new Label("Add New Employee");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        // ========== PERSONAL INFORMATION SECTION ==========
        GridPane personalGrid = new GridPane();
        personalGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        personalGrid.setHgap(15);
        personalGrid.setVgap(12);
        personalGrid.setPadding(new Insets(10));
        
        // First Name
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First name");
        addFormField(personalGrid, 0, "First Name *:", firstNameField);
        
        // Last Name
        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Last name");
        addFormField(personalGrid, 1, "Last Name *:", lastNameField);
        
        // Date of Birth - Custom date picker
        HBox dobBox = new HBox(5);
        TextField dobField = new TextField();
        dobField.setPromptText("MM/DD/YYYY");
        dobField.setEditable(false);
        dobField.setPrefWidth(150);
        Button dobPickerBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
        dobPickerBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        dobPickerBtn.setOnAction(e -> showCustomDatePicker(dobField, addStage));
        dobBox.getChildren().addAll(dobField, dobPickerBtn);
        addFormField(personalGrid, 2, "Date of Birth:", dobBox);
        
        // Gender
        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("Male", "Female", "Other");
        genderCombo.setPromptText("Select gender");
        addFormField(personalGrid, 3, "Gender:", genderCombo);
        
        // Marital Status
        ComboBox<String> maritalStatusCombo = new ComboBox<>();
        maritalStatusCombo.getItems().addAll("Single", "Married", "Single Parent");
        maritalStatusCombo.setPromptText("Select status");
        addFormField(personalGrid, 4, "Marital Status:", maritalStatusCombo);
        
        // Phone Number
        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g., 09123456789");
        addFormField(personalGrid, 5, "Phone Number *:", phoneField);
        
        // ========== EMPLOYMENT INFORMATION SECTION ==========
        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        employmentInfoGrid.setHgap(15);
        employmentInfoGrid.setVgap(12);
        employmentInfoGrid.setPadding(new Insets(10));
        
        // Hire Date - Custom date picker
        HBox hireDateBox = new HBox(5);
        TextField hireDateField = new TextField();
        hireDateField.setPromptText("MM/DD/YYYY");
        hireDateField.setEditable(false);
        hireDateField.setPrefWidth(150);
        hireDateField.setText(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        Button hireDatePickerBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
        hireDatePickerBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        hireDatePickerBtn.setOnAction(e -> showCustomDatePicker(hireDateField, addStage));
        hireDateBox.getChildren().addAll(hireDateField, hireDatePickerBtn);
        addFormField(employmentInfoGrid, 0, "Hire Date *:", hireDateBox);
        
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.getItems().addAll("Accounting", "Customer Service", "Executive Management", "Finance", "Human Resources", "IT", "Marketing", "Supply Chain & Logistics");
        deptCombo.setPromptText("Select department");
        addFormField(employmentInfoGrid, 1, "Department *:", deptCombo);
        
        ComboBox<String> positionCombo = new ComboBox<>();
        positionCombo.setPromptText("Select department first");
        positionCombo.setDisable(true);
        addFormField(employmentInfoGrid, 2, "Position *:", positionCombo);
        
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Regular", "Probationary");
        statusCombo.setValue("Probationary");
        addFormField(employmentInfoGrid, 3, "Status *:", statusCombo);
        
        ComboBox<String> supervisorCombo = new ComboBox<>();
        supervisorCombo.setPromptText("Select supervisor");
        addFormField(employmentInfoGrid, 4, "Supervisor:", supervisorCombo);
        
        // ========== ADDRESS SECTION ==========
        GridPane addressGrid = new GridPane();
        addressGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        addressGrid.setHgap(15);
        addressGrid.setVgap(12);
        addressGrid.setPadding(new Insets(10));
        
        TextField streetNumField = new TextField();
        streetNumField.setPromptText("Street number *");
        addFormField(addressGrid, 0, "Street Number *:", streetNumField);
        
        TextField streetNameField = new TextField();
        streetNameField.setPromptText("Street name *");
        addFormField(addressGrid, 1, "Street Name *:", streetNameField);
        
        TextField roomNumberField = new TextField();
        roomNumberField.setPromptText("e.g., Room 502");
        addFormField(addressGrid, 2, "Room Number:", roomNumberField);
        
        TextField floorNumberField = new TextField();
        floorNumberField.setPromptText("e.g., 5th Floor");
        addFormField(addressGrid, 3, "Floor Number:", floorNumberField);
        
        TextField buildingNameField = new TextField();
        buildingNameField.setPromptText("e.g., Palm Village Condos");
        addFormField(addressGrid, 4, "Building Name:", buildingNameField);
        
        TextField barangayField = new TextField();
        barangayField.setPromptText("Barangay *");
        addFormField(addressGrid, 5, "Barangay *:", barangayField);
        
        TextField cityField = new TextField();
        cityField.setPromptText("City *");
        addFormField(addressGrid, 6, "City *:", cityField);
        
        TextField provinceField = new TextField();
        provinceField.setPromptText("Province *");
        addFormField(addressGrid, 7, "Province *:", provinceField);
        
        TextField postalCodeField = new TextField();
        postalCodeField.setPromptText("Postal code *");
        addFormField(addressGrid, 8, "Postal Code *:", postalCodeField);
        
        // Position data mapped by department
        java.util.Map<String, java.util.List<String>> positionsByDept = new java.util.HashMap<>();
        positionsByDept.put("Executive Management", java.util.Arrays.asList("Chief Executive Officer", "Chief Operating Officer", "Chief Finance Officer", "Chief Marketing Officer"));
        positionsByDept.put("IT", java.util.Arrays.asList("IT Operations and Systems", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Accounting", java.util.Arrays.asList("Accounting Head", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Finance", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Marketing", java.util.Arrays.asList("Sales & Marketing", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Human Resources", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Supply Chain & Logistics", java.util.Arrays.asList("Supply Chain and Logistics", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Customer Service", java.util.Arrays.asList("Customer Service and Relations", "Manager", "Team Leader", "Rank and File"));
        
        // Load supervisors from database with their emp_id - for Add Employee dialog
        java.util.Map<String, java.util.List<String>> supervisorsByDept = new java.util.HashMap<>();
        java.util.Map<String, Integer> supervisorIdMap = new java.util.HashMap<>(); // Maps "Name" to emp_id
        
        for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisors()) {
            String dept = row[2], name = row[1];
            supervisorsByDept.computeIfAbsent(dept, k -> new java.util.ArrayList<>()).add(name);
            supervisorIdMap.put(name, Integer.parseInt(row[0]));
        }
        
        // Update supervisor dropdown when department changes - always fetch fresh from database
        deptCombo.setOnAction(e -> {
            String selectedDept = deptCombo.getValue();
            
            // Update position dropdown based on department
            positionCombo.getItems().clear();
            if (selectedDept != null && positionsByDept.containsKey(selectedDept)) {
                positionCombo.getItems().addAll(positionsByDept.get(selectedDept));
                positionCombo.setDisable(false);
            }
            
            // Always populate supervisor dropdown fresh from database
            supervisorCombo.getItems().clear();
            supervisorCombo.setValue(null);
            supervisorCombo.setDisable(false);
            supervisorCombo.setPromptText("Select supervisor");
            
            if (selectedDept != null) {
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selectedDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });
        
        // Handle position changes - clear supervisor for top-level positions, reload for others
        positionCombo.setOnAction(e -> {
            String selectedPosition = positionCombo.getValue();
            String selectedDept = deptCombo.getValue();
            
            if (selectedPosition != null && isTopLevelPosition(selectedPosition)) {
                // Top-level positions have no direct supervisor
                supervisorCombo.getItems().clear();
                supervisorCombo.setValue(null);
                supervisorCombo.setDisable(true);
                supervisorCombo.setPromptText("N/A - Top Level Position");
            } else if (selectedDept != null) {
                // Re-enable supervisor dropdown and reload fresh from database
                supervisorCombo.setDisable(false);
                supervisorCombo.setPromptText("Select supervisor");
                supervisorCombo.getItems().clear();
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selectedDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });
        
        // ========== GOVERNMENT IDs SECTION ==========
        GridPane govGrid = new GridPane();
        govGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        govGrid.setHgap(15);
        govGrid.setVgap(12);
        govGrid.setPadding(new Insets(10));
        
        // SSS Number with checkbox
        Label sssLabel = new Label("SSS Number:");
        sssLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField sssField = new TextField();
        sssField.setPromptText("XX-XXXXXXX-X");
        sssField.setPrefWidth(200);
        sssField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addSSS_Mask(sssField);
        CheckBox sssToFollow = new CheckBox("To Follow");
        sssToFollow.setFont(Font.font("Segoe UI", 12));
        sssToFollow.setOnAction(e -> {
            sssField.setDisable(sssToFollow.isSelected());
            if (sssToFollow.isSelected()) {
                sssField.clear();
                sssField.setPromptText("To be acquired");
            } else {
                sssField.setPromptText("XX-XXXXXXX-X");
            }
        });
        govGrid.add(sssLabel, 0, 0);
        govGrid.add(sssField, 1, 0);
        govGrid.add(sssToFollow, 2, 0);
        
        // PhilHealth Number with checkbox
        Label philLabel = new Label("PhilHealth Number:");
        philLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField philhealthField = new TextField();
        philhealthField.setPromptText("XX-XXXXXXXXX-X");
        philhealthField.setPrefWidth(200);
        philhealthField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addPhilHealth_Mask(philhealthField);
        CheckBox philToFollow = new CheckBox("To Follow");
        philToFollow.setFont(Font.font("Segoe UI", 12));
        philToFollow.setOnAction(e -> {
            philhealthField.setDisable(philToFollow.isSelected());
            if (philToFollow.isSelected()) {
                philhealthField.clear();
                philhealthField.setPromptText("To be acquired");
            } else {
                philhealthField.setPromptText("XX-XXXXXXXXX-X");
            }
        });
        govGrid.add(philLabel, 0, 1);
        govGrid.add(philhealthField, 1, 1);
        govGrid.add(philToFollow, 2, 1);
        
        // Pag-IBIG Number with checkbox
        Label pagibigLabel = new Label("Pag-IBIG Number:");
        pagibigLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField pagibigField = new TextField();
        pagibigField.setPromptText("XXXX-XXXX-XXXX");
        pagibigField.setPrefWidth(200);
        pagibigField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addPagIBIG_Mask(pagibigField);
        CheckBox pagibigToFollow = new CheckBox("To Follow");
        pagibigToFollow.setFont(Font.font("Segoe UI", 12));
        pagibigToFollow.setOnAction(e -> {
            pagibigField.setDisable(pagibigToFollow.isSelected());
            if (pagibigToFollow.isSelected()) {
                pagibigField.clear();
                pagibigField.setPromptText("To be acquired");
            } else {
                pagibigField.setPromptText("XXXX-XXXX-XXXX");
            }
        });
        govGrid.add(pagibigLabel, 0, 2);
        govGrid.add(pagibigField, 1, 2);
        govGrid.add(pagibigToFollow, 2, 2);
        
        // TIN Number with checkbox
        Label tinLabel = new Label("TIN Number:");
        tinLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField tinField = new TextField();
        tinField.setPromptText("XXX-XXX-XXX-XXX");
        tinField.setPrefWidth(200);
        tinField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        com.motorph.payroll.util.InputMaskUtil.addTIN_Mask(tinField);
        CheckBox tinToFollow = new CheckBox("To Follow");
        tinToFollow.setFont(Font.font("Segoe UI", 12));
        tinToFollow.setOnAction(e -> {
            tinField.setDisable(tinToFollow.isSelected());
            if (tinToFollow.isSelected()) {
                tinField.clear();
                tinField.setPromptText("To be acquired");
            } else {
                tinField.setPromptText("XXX-XXX-XXX-XXX");
            }
        });
        govGrid.add(tinLabel, 0, 3);
        govGrid.add(tinField, 1, 3);
        govGrid.add(tinToFollow, 2, 3);
        
        // ========== COMPENSATION SECTION ==========
        GridPane compGrid = new GridPane();
        compGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        compGrid.setHgap(15);
        compGrid.setVgap(12);
        compGrid.setPadding(new Insets(10));
        
        TextField basicSalaryField = new TextField();
        basicSalaryField.setPromptText("e.g., 50000");
        addFormField(compGrid, 0, "Basic Salary *:", basicSalaryField);
        
        TextField riceSubsidyField = new TextField();
        riceSubsidyField.setPromptText("e.g., 1500");
        addFormField(compGrid, 1, "Rice Subsidy *:", riceSubsidyField);
        
        TextField phoneAllowanceField = new TextField();
        phoneAllowanceField.setPromptText("e.g., 500");
        addFormField(compGrid, 2, "Phone Allowance *:", phoneAllowanceField);
        
        TextField clothingAllowanceField = new TextField();
        clothingAllowanceField.setPromptText("e.g., 1000");
        addFormField(compGrid, 3, "Clothing Allowance *:", clothingAllowanceField);
        
        // Apply shared input filters to all fields
        setupEmployeeFieldInputFilters(phoneField, basicSalaryField, riceSubsidyField, phoneAllowanceField, clothingAllowanceField);
        
        // ========== BUTTONS ==========
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));
        
        Button saveBtn = new Button("Add Employee");
        saveBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 5;");
        
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 12 35; -fx-background-radius: 5;");
        cancelBtn.setOnAction(e -> addStage.close());
                // Save action with validation and database insertion
        saveBtn.setOnAction(e -> {
            com.motorph.payroll.service.DashboardDataService.fixPositionNameRankFile();
            
            // Validate required fields
            StringBuilder errors = new StringBuilder();
            
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String email = ""; // Will be auto-generated
            
            int nextEmpId = com.motorph.payroll.service.DashboardDataService.generateNextEmployeeId();
            email = nextEmpId + "@motorph.com";
            
            String city = cityField.getText().trim();
            String position = positionCombo.getValue();
            String department = deptCombo.getValue();
            String basicSalary = basicSalaryField.getText().trim();
            String gender = genderCombo.getValue();
            
            // Use shared validation method
            String streetNumber = streetNumField.getText().trim();
            String streetName = streetNameField.getText().trim();
            String barangay = barangayField.getText().trim();
            String province = provinceField.getText().trim();
            String postalCode = postalCodeField.getText().trim();
            String phoneNumber = phoneField.getText().trim();
            String riceSubsidy = riceSubsidyField.getText().trim();
            String phoneAllowance = phoneAllowanceField.getText().trim();
            String clothingAllowance = clothingAllowanceField.getText().trim();
            
            StringBuilder validationErrors = validateEmployeeData(
                firstName, lastName, email,
                streetNumber, streetName, barangay, city, province, postalCode,
                phoneNumber, position, department, null, // status is null for ADD dialog
                basicSalary, riceSubsidy, phoneAllowance, clothingAllowance,
                false, false // validateEmailFormat=false (auto-generated), validateStatus=false (no status in ADD)
            );
            
            // Add gender validation (specific to ADD dialog)
            if (gender == null) validationErrors.append("- Gender is required\n");
            
            // Combine with existing errors
            errors.append(validationErrors);
            
            
            // Government ID format validation (only if not "To Follow")
            if (!sssToFollow.isSelected() && !sssField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidSSS(sssField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getSSSErrorMessage()).append("\n");
                }
            }
            
            if (!philToFollow.isSelected() && !philhealthField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPhilHealth(philhealthField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPhilHealthErrorMessage()).append("\n");
                }
            }
            
            if (!pagibigToFollow.isSelected() && !pagibigField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPagIBIG(pagibigField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPagIBIGErrorMessage()).append("\n");
                }
            }
            
            if (!tinToFollow.isSelected() && !tinField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidTIN(tinField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getTINErrorMessage()).append("\n");
                }
            }
            
            if (errors.length() > 0) {
                showAlert("Validation Error", "Please correct the following:\n\n" + errors.toString());
                return;
            }
            
            // Save to database via service layer
            try {
                Integer supervisorId = null;
                String supervisorValue = supervisorCombo.getValue();
                if (supervisorValue != null && !supervisorValue.isEmpty())
                    supervisorId = supervisorIdMap.get(supervisorValue);
                String birthdayStr = null;
                if (dobField.getText() != null && !dobField.getText().isEmpty()) {
                    try { birthdayStr = java.time.LocalDate.parse(dobField.getText(),
                        java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")).toString();
                    } catch (Exception ignored) {}
                }
                String hireDateStr = (hireDateField.getText() != null && !hireDateField.getText().isEmpty())
                    ? java.time.LocalDate.parse(hireDateField.getText(),
                        java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")).toString()
                    : java.time.LocalDate.now().toString();
                java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
                data.put("empId", nextEmpId);
                data.put("firstName", firstName);  data.put("lastName", lastName);
                data.put("birthday", birthdayStr); data.put("phone", phoneField.getText().trim());
                data.put("email", email);           data.put("hireDate", hireDateStr);
                data.put("position", position);     data.put("department", department);
                data.put("status", statusCombo.getValue()); data.put("gender", gender);
                data.put("maritalStatus", maritalStatusCombo.getValue());
                data.put("supervisorId", supervisorId);
                data.put("basicSalary",       basicSalary.isEmpty() ? 0.0 : Double.parseDouble(basicSalary));
                data.put("riceSubsidy",       riceSubsidyField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(riceSubsidyField.getText().trim()));
                data.put("phoneAllowance",    phoneAllowanceField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(phoneAllowanceField.getText().trim()));
                data.put("clothingAllowance", clothingAllowanceField.getText().trim().isEmpty() ? 0.0 : Double.parseDouble(clothingAllowanceField.getText().trim()));
                data.put("roomNumber", roomNumberField.getText().trim()); data.put("floorNumber", floorNumberField.getText().trim());
                data.put("buildingName", buildingNameField.getText().trim()); data.put("streetNum", streetNumField.getText().trim());
                data.put("streetName", streetNameField.getText().trim()); data.put("barangay", barangayField.getText().trim());
                data.put("city", city); data.put("province", provinceField.getText().trim()); data.put("postalCode", postalCodeField.getText().trim());
                data.put("sss",        sssToFollow.isSelected()     ? null : sssField.getText().trim());
                data.put("philhealth", philToFollow.isSelected()    ? null : philhealthField.getText().trim());
                data.put("pagibig",    pagibigToFollow.isSelected() ? null : pagibigField.getText().trim());
                data.put("tin",        tinToFollow.isSelected()     ? null : tinField.getText().trim());
                int empId = com.motorph.payroll.service.DashboardDataService.saveNewEmployee(data);
                if (empId < 0) throw new Exception("Service returned error");
                if ("Regular".equalsIgnoreCase(statusCombo.getValue())) {
                    com.motorph.payroll.service.DashboardDataService.seedLeaveBalancesForEmployee(String.valueOf(empId));
                }
                String fullName = firstName + " " + lastName;
                String supervisorName = supervisorCombo.getValue() != null ? supervisorCombo.getValue() : "";
                String newHireDate = hireDateField.getText() != null ? hireDateField.getText() : "";
                String[] newEmployee = new String[]{
                    String.valueOf(empId), fullName, position, department,
                    statusCombo.getValue(), supervisorName, newHireDate, ""
                };
                table.getItems().add(0, newEmployee);
                if (allEmployees != null) allEmployees.add(0, newEmployee);
                showAlert("Success", "Employee ID " + empId + " has been added successfully!");
                addStage.close();
                
            } catch (Exception ex) {
                String errorMsg = "Could not save employee: " + ex.getMessage();
                if (ex.getCause() != null) {
                    errorMsg += "\nCaused by: " + ex.getCause().getMessage();
                }
                showAlert("Database Error", errorMsg);
                System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
            }
        });
        
        buttonBox.getChildren().addAll(cancelBtn, saveBtn);
        
        // Add all sections to layout
        layout.getChildren().addAll(
            titleLabel,
            personalGrid,
            employmentInfoGrid,
            addressGrid,
            govGrid,
            compGrid,
            buttonBox
        );
        
        scrollPane.setContent(layout);
        
        Scene scene = new Scene(scrollPane);
        addStage.setScene(scene);
        addStage.show();
    }
    

    protected void openUpdateEmployeeDialog(String[] employee, TableView<String[]> table, java.util.List<String[]> allEmployees) {
        String employeeId = employee[0];
        
        Stage updateStage = new Stage();
        updateStage.initModality(Modality.APPLICATION_MODAL);
        updateStage.setTitle("Update Employee - " + employeeId + " - MotorPH");
        updateStage.setWidth(750);
        updateStage.setHeight(830);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #f8f9fa;");
        
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8f9fa;");
        
        // Header
        Label titleLabel = new Label("Update Employee");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        // ========== PERSONAL INFORMATION SECTION ==========
        GridPane personalGrid = new GridPane();
        personalGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        personalGrid.setHgap(15);
        personalGrid.setVgap(12);
        personalGrid.setPadding(new Insets(10));
        
        TextField empIdField = new TextField(employeeId);
        empIdField.setEditable(false);
        empIdField.setStyle("-fx-background-color: #e9ecef;");
        addFormField(personalGrid, 0, "Employee ID:", empIdField);
        
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First name");
        addFormField(personalGrid, 1, "First Name *:", firstNameField);
        
        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Last name");
        addFormField(personalGrid, 2, "Last Name *:", lastNameField);
        
        // Date of Birth - Custom date picker
        HBox dobBox = new HBox(5);
        TextField dobField = new TextField();
        dobField.setPromptText("MM/DD/YYYY");
        dobField.setEditable(false);
        dobField.setPrefWidth(150);
        Button dobPickerBtn = new Button("", AppIcons.CALENDAR.toImageView(16));
        dobPickerBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white;");
        dobPickerBtn.setOnAction(e -> showCustomDatePicker(dobField, updateStage));
        dobBox.getChildren().addAll(dobField, dobPickerBtn);
        addFormField(personalGrid, 3, "Date of Birth:", dobBox);
        
        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("Male", "Female", "Other");
        genderCombo.setPromptText("Select gender");
        addFormField(personalGrid, 4, "Gender:", genderCombo);
        
        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g., 09123456789");
        addFormField(personalGrid, 5, "Phone Number *:", phoneField);
        
        TextField emailField = new TextField();
        emailField.setPromptText("e.g., employee@motorph.com");
        emailField.setEditable(false);
        emailField.setStyle("-fx-background-color: #e9ecef;");
        addFormField(personalGrid, 6, "Email *:", emailField);
        
        // ========== ADDRESS SECTION ==========
        GridPane addressGrid = new GridPane();
        addressGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        addressGrid.setHgap(15);
        addressGrid.setVgap(12);
        addressGrid.setPadding(new Insets(10));
        
        TextField streetNumField = new TextField();
        streetNumField.setPromptText("Street number *");
        addFormField(addressGrid, 0, "Street Number *:", streetNumField);
        
        TextField streetNameField = new TextField();
        streetNameField.setPromptText("Street name *");
        addFormField(addressGrid, 1, "Street Name *:", streetNameField);
        
        TextField roomNumberField = new TextField();
        roomNumberField.setPromptText("e.g., Room 502");
        addFormField(addressGrid, 2, "Room Number:", roomNumberField);
        
        TextField floorNumberField = new TextField();
        floorNumberField.setPromptText("e.g., 5th Floor");
        addFormField(addressGrid, 3, "Floor Number:", floorNumberField);
        
        TextField buildingNameField = new TextField();
        buildingNameField.setPromptText("e.g., Palm Village Condos");
        addFormField(addressGrid, 4, "Building Name:", buildingNameField);
        
        TextField barangayField = new TextField();
        barangayField.setPromptText("Barangay *");
        addFormField(addressGrid, 5, "Barangay *:", barangayField);
        
        TextField cityField = new TextField();
        cityField.setPromptText("City *");
        addFormField(addressGrid, 6, "City *:", cityField);
        
        TextField provinceField = new TextField();
        provinceField.setPromptText("Province *");
        addFormField(addressGrid, 7, "Province *:", provinceField);
        
        TextField postalCodeField = new TextField();
        postalCodeField.setPromptText("Postal code *");
        addFormField(addressGrid, 8, "Postal Code *:", postalCodeField);
        
        // ========== EMPLOYMENT INFORMATION SECTION ==========
        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        employmentInfoGrid.setHgap(15);
        employmentInfoGrid.setVgap(12);
        employmentInfoGrid.setPadding(new Insets(10));
        
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.getItems().addAll("Accounting", "Customer Service", "Executive Management", "Finance", "Human Resources", "IT", "Marketing", "Supply Chain & Logistics");
        deptCombo.setPromptText("Select department");
        addFormField(employmentInfoGrid, 0, "Department *:", deptCombo);
        
        ComboBox<String> positionCombo = new ComboBox<>();
        positionCombo.setPromptText("Select department first");
        positionCombo.setDisable(true);
        addFormField(employmentInfoGrid, 1, "Position *:", positionCombo);
        
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Regular", "Probationary");
        statusCombo.setPromptText("Select status");
        addFormField(employmentInfoGrid, 2, "Status *:", statusCombo);
        
        ComboBox<String> supervisorCombo = new ComboBox<>();
        supervisorCombo.setPromptText("Select supervisor");
        addFormField(employmentInfoGrid, 3, "Supervisor Name:", supervisorCombo);
        
        // Load supervisors via service layer - for Update Employee dialog
        java.util.Map<String, java.util.List<String>> supervisorsByDept = new java.util.HashMap<>();
        java.util.Map<String, Integer> supervisorIdMap = new java.util.HashMap<>();
        for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisors()) {
            String dept = row[2], name = row[1];
            supervisorsByDept.computeIfAbsent(dept, k -> new java.util.ArrayList<>()).add(name);
            supervisorIdMap.put(name, Integer.parseInt(row[0]));
        }
        
        // Position data mapped by department
        java.util.Map<String, java.util.List<String>> positionsByDept = new java.util.HashMap<>();
        positionsByDept.put("Executive Management", java.util.Arrays.asList("Chief Executive Officer", "Chief Operating Officer", "Chief Finance Officer", "Chief Marketing Officer"));
        positionsByDept.put("IT", java.util.Arrays.asList("IT Operations and Systems", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Accounting", java.util.Arrays.asList("Accounting Head", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Finance", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Marketing", java.util.Arrays.asList("Sales & Marketing", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Human Resources", java.util.Arrays.asList("Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Supply Chain & Logistics", java.util.Arrays.asList("Supply Chain and Logistics", "Manager", "Team Leader", "Rank and File"));
        positionsByDept.put("Customer Service", java.util.Arrays.asList("Customer Service and Relations", "Manager", "Team Leader", "Rank and File"));
        
        deptCombo.setOnAction(e -> {
            String selDept = deptCombo.getValue();
            positionCombo.getItems().clear();
            if (selDept != null && positionsByDept.containsKey(selDept)) {
                positionCombo.getItems().addAll(positionsByDept.get(selDept));
                positionCombo.setDisable(false);
            }
            supervisorCombo.getItems().clear();
            supervisorCombo.setValue(null);
            supervisorCombo.setDisable(false);
            supervisorCombo.setPromptText("Select supervisor");
            if (selDept != null) {
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });

        positionCombo.setOnAction(e -> {
            String selPos  = positionCombo.getValue();
            String selDept = deptCombo.getValue();
            if (selPos != null && isTopLevelPosition(selPos)) {
                supervisorCombo.getItems().clear();
                supervisorCombo.setValue(null);
                supervisorCombo.setDisable(true);
                supervisorCombo.setPromptText("N/A - Top Level Position");
            } else if (selDept != null) {
                supervisorCombo.setDisable(false);
                supervisorCombo.setPromptText("Select supervisor");
                supervisorCombo.getItems().clear();
                supervisorIdMap.clear();
                for (String[] row : com.motorph.payroll.service.DashboardDataService.getSupervisorsByDept(selDept)) {
                    supervisorCombo.getItems().add(row[1]);
                    supervisorIdMap.put(row[1], Integer.parseInt(row[0]));
                }
            }
        });

        // ========== COMPENSATION SECTION ==========
        GridPane compGrid = new GridPane();
        compGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        compGrid.setHgap(15);
        compGrid.setVgap(12);
        compGrid.setPadding(new Insets(10));
        
        TextField basicSalaryField = new TextField();
        basicSalaryField.setPromptText("e.g., 50000");
        addFormField(compGrid, 0, "Basic Salary *:", basicSalaryField);
        
        TextField riceSubsidyField = new TextField();
        riceSubsidyField.setPromptText("e.g., 1500");
        addFormField(compGrid, 1, "Rice Subsidy *:", riceSubsidyField);
        
        TextField phoneAllowanceField = new TextField();
        phoneAllowanceField.setPromptText("e.g., 500");
        addFormField(compGrid, 2, "Phone Allowance *:", phoneAllowanceField);
        
        TextField clothingAllowanceField = new TextField();
        clothingAllowanceField.setPromptText("e.g., 1000");
        addFormField(compGrid, 3, "Clothing Allowance *:", clothingAllowanceField);
        
        // Apply shared input filters to all fields
        setupEmployeeFieldInputFilters(phoneField, basicSalaryField, riceSubsidyField, phoneAllowanceField, clothingAllowanceField);
        
        // ========== GOVERNMENT IDs SECTION ==========
        GridPane govGrid = new GridPane();
        govGrid.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        govGrid.setHgap(15);
        govGrid.setVgap(12);
        govGrid.setPadding(new Insets(10));
        
        // SSS Number with checkbox
        Label sssLabel = new Label("SSS Number:");
        sssLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField sssField = new TextField();
        sssField.setPromptText("XX-XXXXXXX-X");
        sssField.setPrefWidth(200);
        sssField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox sssToFollow = new CheckBox("To Follow");
        sssToFollow.setFont(Font.font("Segoe UI", 12));
        sssToFollow.setOnAction(e -> {
            sssField.setDisable(sssToFollow.isSelected());
            if (sssToFollow.isSelected()) {
                sssField.clear();
                sssField.setPromptText("To be acquired");
            } else {
                sssField.setPromptText("XX-XXXXXXX-X");
            }
        });
        govGrid.add(sssLabel, 0, 0);
        govGrid.add(sssField, 1, 0);
        govGrid.add(sssToFollow, 2, 0);
        
        // PhilHealth Number with checkbox
        Label philLabel = new Label("PhilHealth Number:");
        philLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField philhealthField = new TextField();
        philhealthField.setPromptText("XX-XXXXXXXXX-X");
        philhealthField.setPrefWidth(200);
        philhealthField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox philToFollow = new CheckBox("To Follow");
        philToFollow.setFont(Font.font("Segoe UI", 12));
        philToFollow.setOnAction(e -> {
            philhealthField.setDisable(philToFollow.isSelected());
            if (philToFollow.isSelected()) {
                philhealthField.clear();
                philhealthField.setPromptText("To be acquired");
            } else {
                philhealthField.setPromptText("XX-XXXXXXXXX-X");
            }
        });
        govGrid.add(philLabel, 0, 1);
        govGrid.add(philhealthField, 1, 1);
        govGrid.add(philToFollow, 2, 1);
        
        // Pag-IBIG Number with checkbox
        Label pagibigLabel = new Label("Pag-IBIG Number:");
        pagibigLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField pagibigField = new TextField();
        pagibigField.setPromptText("XXXX-XXXX-XXXX");
        pagibigField.setPrefWidth(200);
        pagibigField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox pagibigToFollow = new CheckBox("To Follow");
        pagibigToFollow.setFont(Font.font("Segoe UI", 12));
        pagibigToFollow.setOnAction(e -> {
            pagibigField.setDisable(pagibigToFollow.isSelected());
            if (pagibigToFollow.isSelected()) {
                pagibigField.clear();
                pagibigField.setPromptText("To be acquired");
            } else {
                pagibigField.setPromptText("XXXX-XXXX-XXXX");
            }
        });
        govGrid.add(pagibigLabel, 0, 2);
        govGrid.add(pagibigField, 1, 2);
        govGrid.add(pagibigToFollow, 2, 2);
        
        // TIN Number with checkbox
        Label tinLabel = new Label("TIN Number:");
        tinLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        TextField tinField = new TextField();
        tinField.setPromptText("XXX-XXX-XXX-XXX");
        tinField.setPrefWidth(200);
        tinField.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        CheckBox tinToFollow = new CheckBox("To Follow");
        tinToFollow.setFont(Font.font("Segoe UI", 12));
        tinToFollow.setOnAction(e -> {
            tinField.setDisable(tinToFollow.isSelected());
            if (tinToFollow.isSelected()) {
                tinField.clear();
                tinField.setPromptText("To be acquired");
            } else {
                tinField.setPromptText("XXX-XXX-XXX-XXX");
            }
        });
        com.motorph.payroll.util.InputMaskUtil.addSSS_Mask(sssField);
        com.motorph.payroll.util.InputMaskUtil.addPhilHealth_Mask(philhealthField);
        com.motorph.payroll.util.InputMaskUtil.addPagIBIG_Mask(pagibigField);
        com.motorph.payroll.util.InputMaskUtil.addTIN_Mask(tinField);
        govGrid.add(tinLabel, 0, 3);
        govGrid.add(tinField, 1, 3);
        govGrid.add(tinToFollow, 2, 3);
        
        // Load employee data via service layer
        try {
            java.util.Map<String, String> ed = com.motorph.payroll.service.DashboardDataService.getEmployeeFormDetails(employeeId);
            if (!ed.isEmpty()) {
                firstNameField.setText(ed.getOrDefault("firstName", ""));
                lastNameField.setText(ed.getOrDefault("lastName", ""));
                phoneField.setText(ed.getOrDefault("phone", ""));
                String empEmail = ed.get("email");
                emailField.setText(empEmail != null && !empEmail.isEmpty() ? empEmail : employeeId + "@motorph.com");
                String birthday = ed.get("birthday");
                if (birthday != null && !birthday.isEmpty()) {
                    try {
                        dobField.setText(java.time.LocalDate.parse(birthday)
                            .format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
                    } catch (Exception ignored) {}
                }
                positionCombo.setValue(ed.getOrDefault("position", ""));
                deptCombo.setValue(ed.getOrDefault("department", ""));
                statusCombo.setValue(ed.getOrDefault("status", ""));
                String gender = ed.get("gender");
                if (gender != null && !gender.isEmpty()) genderCombo.setValue(gender);
                String supName = ed.get("supervisorName");
                String supIdStr = ed.get("supervisorId");
                if (supName != null && supIdStr != null) {
                    supervisorCombo.setValue(supName);
                    try { supervisorIdMap.put(supName, Integer.parseInt(supIdStr)); } catch (Exception ignored) {}
                }
                String bs = ed.get("basicSalary"); if (bs != null && !bs.isEmpty()) { try { basicSalaryField.setText(String.valueOf((int)Double.parseDouble(bs))); } catch(Exception ignored) {} }
                String rs2 = ed.get("riceSubsidy"); if (rs2 != null && !rs2.isEmpty()) { try { riceSubsidyField.setText(String.valueOf((int)Double.parseDouble(rs2))); } catch(Exception ignored) {} }
                String pa = ed.get("phoneAllowance"); if (pa != null && !pa.isEmpty()) { try { phoneAllowanceField.setText(String.valueOf((int)Double.parseDouble(pa))); } catch(Exception ignored) {} }
                String ca = ed.get("clothingAllowance"); if (ca != null && !ca.isEmpty()) { try { clothingAllowanceField.setText(String.valueOf((int)Double.parseDouble(ca))); } catch(Exception ignored) {} }
                streetNumField.setText(ed.getOrDefault("streetNum", ""));    streetNameField.setText(ed.getOrDefault("streetName", ""));
                roomNumberField.setText(ed.getOrDefault("roomNumber", ""));   floorNumberField.setText(ed.getOrDefault("floorNumber", ""));
                buildingNameField.setText(ed.getOrDefault("buildingName", "")); barangayField.setText(ed.getOrDefault("barangay", ""));
                cityField.setText(ed.getOrDefault("city", ""));              provinceField.setText(ed.getOrDefault("province", ""));
                postalCodeField.setText(ed.getOrDefault("postalCode", ""));
                    
                String sssNum = ed.get("sss");
                    if (sssNum != null && !sssNum.isEmpty()) {
                        sssField.setText(sssNum);
                        sssToFollow.setSelected(false);
                    } else {
                        sssField.setDisable(true);
                        sssField.setPromptText("To be acquired");
                        sssToFollow.setSelected(true);
                    }
                    String philNum = ed.get("philhealth");
                    if (philNum != null && !philNum.isEmpty()) {
                        philhealthField.setText(philNum);
                        philToFollow.setSelected(false);
                    } else {
                        philhealthField.setDisable(true);
                        philhealthField.setPromptText("To be acquired");
                        philToFollow.setSelected(true);
                    }
                    
                String pagibigNum = ed.get("pagibig");
                    if (pagibigNum != null && !pagibigNum.isEmpty()) {
                        pagibigField.setText(pagibigNum);
                        pagibigToFollow.setSelected(false);
                    } else {
                        pagibigField.setDisable(true);
                        pagibigField.setPromptText("To be acquired");
                        pagibigToFollow.setSelected(true);
                    }
                String tinNum = ed.get("tin");
                    if (tinNum != null && !tinNum.isEmpty()) {
                        tinField.setText(tinNum);
                        tinToFollow.setSelected(false);
                    } else {
                        tinField.setDisable(true);
                        tinField.setPromptText("To be acquired");
                        tinToFollow.setSelected(true);
                    }
            }
        } catch (Exception ex) {
            System.err.println("Error loading employee data: " + ex.getMessage());
        }
        
        // ========== BUTTONS ==========
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20, 0, 10, 0));
        
        Button saveBtn = new Button("Save Changes");
        saveBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 12 35; -fx-background-radius: 5;");
        
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 12 35; -fx-background-radius: 5;");
        cancelBtn.setOnAction(e -> updateStage.close());
        
        saveBtn.setOnAction(e -> {
            StringBuilder errors = new StringBuilder();
            
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String email = emailField.getText().trim();
            String city = cityField.getText().trim();
            String position = positionCombo.getValue();
            String department = deptCombo.getValue();
            String basicSalary = basicSalaryField.getText().trim();
            
            // Use shared validation method
            String streetNumber = streetNumField.getText().trim();
            String streetName = streetNameField.getText().trim();
            String barangay = barangayField.getText().trim();
            String province = provinceField.getText().trim();
            String postalCode = postalCodeField.getText().trim();
            String phoneNumber = phoneField.getText().trim();
            String riceSubsidy = riceSubsidyField.getText().trim();
            String phoneAllowance = phoneAllowanceField.getText().trim();
            String clothingAllowance = clothingAllowanceField.getText().trim();
            String status = statusCombo.getValue();
            
            StringBuilder validationErrors = validateEmployeeData(
                firstName, lastName, email,
                streetNumber, streetName, barangay, city, province, postalCode,
                phoneNumber, position, department, status,
                basicSalary, riceSubsidy, phoneAllowance, clothingAllowance,
                true, true // validateEmailFormat=true (existing email), validateStatus=true (status field exists)
            );
            
            // Add email required validation (specific to UPDATE dialog)
            if (email.isEmpty()) validationErrors.insert(0, "- Email is required\n");
            
            // Combine with existing errors
            errors.append(validationErrors);
            
            // Government ID format validation (only if not "To Follow")
            if (!sssToFollow.isSelected() && !sssField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidSSS(sssField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getSSSErrorMessage()).append("\n");
                }
            }
            
            if (!philToFollow.isSelected() && !philhealthField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPhilHealth(philhealthField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPhilHealthErrorMessage()).append("\n");
                }
            }
            
            if (!pagibigToFollow.isSelected() && !pagibigField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidPagIBIG(pagibigField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getPagIBIGErrorMessage()).append("\n");
                }
            }
            
            if (!tinToFollow.isSelected() && !tinField.getText().trim().isEmpty()) {
                if (!com.motorph.payroll.util.ValidationUtil.isValidTIN(tinField.getText().trim())) {
                    errors.append("- ").append(com.motorph.payroll.util.ValidationUtil.getTINErrorMessage()).append("\n");
                }
            }

            if (errors.length() > 0) {
                showAlert("Validation Error", "Please correct the following:\n\n" + errors.toString());
                return;
            }
            
            // Update the employee data in table (move to top)
            String fullName = firstName + " " + lastName;
            // Must match getAllEmployeesForManagement() 8-column format:
            // [0]empId [1]fullName [2]position [3]department [4]status [5]supervisor [6]hireDate [7]maritalStatus
            String[] updatedEmployee = new String[]{
                employeeId, fullName, position, department, statusCombo.getValue(),
                supervisorCombo.getValue() != null ? supervisorCombo.getValue() : (employee.length > 5 ? employee[5] : ""),
                employee.length > 6 ? employee[6] : "",   // hireDate (not editable in this dialog)
                employee.length > 7 ? employee[7] : ""    // maritalStatus (not editable in this dialog)
            };
            
            int index = table.getItems().indexOf(employee);
            if (index >= 0) {
                table.getItems().remove(index);
                table.getItems().add(0, updatedEmployee);
            }
            
            // Update in allEmployees list (move to top)
            int allIndex = allEmployees.indexOf(employee);
            if (allIndex >= 0) {
                allEmployees.remove(allIndex);
                allEmployees.add(0, updatedEmployee);
            }
            
            // Save all changes to database via service layer
            try {
                Integer supervisorId = null;
                String supervisorValue = supervisorCombo.getValue();
                if (supervisorValue != null && !supervisorValue.isEmpty())
                    supervisorId = supervisorIdMap.get(supervisorValue);
                String birthdayStr = null;
                if (dobField.getText() != null && !dobField.getText().isEmpty()) {
                    try { birthdayStr = java.time.LocalDate.parse(dobField.getText(),
                        java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")).toString();
                    } catch (Exception ignored) {}
                }
                java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
                data.put("firstName", firstName);   data.put("lastName", lastName);
                data.put("birthday", birthdayStr);  data.put("phone", phoneField.getText().trim());
                data.put("email", email);            data.put("gender", genderCombo.getValue());
                data.put("position", position);      data.put("department", department);
                data.put("status", statusCombo.getValue()); data.put("supervisorId", supervisorId);
                data.put("basicSalary",       basicSalary.isEmpty() ? 0.0 : Double.parseDouble(basicSalary));
                data.put("riceSubsidy",       riceSubsidy.isEmpty() ? 0.0 : Double.parseDouble(riceSubsidy));
                data.put("phoneAllowance",    phoneAllowance.isEmpty() ? 0.0 : Double.parseDouble(phoneAllowance));
                data.put("clothingAllowance", clothingAllowance.isEmpty() ? 0.0 : Double.parseDouble(clothingAllowance));
                data.put("streetNum", streetNumField.getText().trim());  data.put("streetName", streetNameField.getText().trim());
                data.put("roomNumber", roomNumberField.getText().trim()); data.put("floorNumber", floorNumberField.getText().trim());
                data.put("buildingName", buildingNameField.getText().trim()); data.put("barangay", barangayField.getText().trim());
                data.put("city", city); data.put("province", provinceField.getText().trim()); data.put("postalCode", postalCodeField.getText().trim());
                data.put("sss",        sssToFollow.isSelected()     ? null : sssField.getText().trim());
                data.put("philhealth", philToFollow.isSelected()    ? null : philhealthField.getText().trim());
                data.put("pagibig",    pagibigToFollow.isSelected() ? null : pagibigField.getText().trim());
                data.put("tin",        tinToFollow.isSelected()     ? null : tinField.getText().trim());
                com.motorph.payroll.service.DashboardDataService.updateEmployee(employeeId, data);
                if ("Regular".equalsIgnoreCase(statusCombo.getValue())) {
                    com.motorph.payroll.service.DashboardDataService.seedLeaveBalancesForEmployee(employeeId);
                }

            } catch (Exception ex) {
                showAlert("Database Error", "Could not update employee: " + ex.getMessage());
                System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                return;
            }
            
            showAlert("Success", "Employee " + employeeId + " has been updated successfully!");
            updateStage.close();
        });
        
        buttonBox.getChildren().addAll(cancelBtn, saveBtn);
        
        layout.getChildren().addAll(
            titleLabel,
            personalGrid,
            employmentInfoGrid,
            addressGrid,
            compGrid,
            govGrid,
            buttonBox
        );
        
        scrollPane.setContent(layout);
        
        Scene scene = new Scene(scrollPane);
        updateStage.setScene(scene);
        updateStage.show();
    }
    

    protected void openEmployeeProfileDialog(String employeeId) {
        openEmployeeProfileDialog(employeeId, true);
    }

    protected void openEmployeeProfileDialog(String employeeId, boolean showSalary) {
        Stage profileStage = new Stage();
        profileStage.initModality(Modality.APPLICATION_MODAL);
        profileStage.setTitle("Employee Profile - " + employeeId + " - MotorPH");
        profileStage.setWidth(900);
        profileStage.setHeight(830);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle("-fx-background: #f6f8fa;");

        VBox mainContainer = new VBox(16);
        mainContainer.setPadding(new Insets(24));
        mainContainer.setStyle("-fx-background-color: #f6f8fa;");

        // Header Section
        VBox headerBox = new VBox(12);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPrefWidth(815);
        headerBox.setMaxWidth(815);
        headerBox.setMinWidth(815);
        headerBox.setPadding(new Insets(20, 24, 20, 24));
        headerBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 6, 0, 0, 0); -fx-border-color: #d1d5db; -fx-border-width: 1; -fx-border-radius: 8;");

        Text profileTitle = new Text("Employee Profile");
        profileTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 24));
        profileTitle.setStyle("-fx-fill: #1f2937;");

        Label nameLabel = new Label("Loading...");
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 18));
        nameLabel.setStyle("-fx-fill: #374151;");

        Label idLabel = new Label("ID: " + employeeId);
        idLabel.setFont(Font.font("Segoe UI", 13));
        idLabel.setStyle("-fx-fill: #6b7280;");

        headerBox.getChildren().addAll(profileTitle, nameLabel, idLabel);

        // Content Columns - Fixed width distribution
        HBox columnsContainer = new HBox(20);
        columnsContainer.setPrefWidth(852);
        columnsContainer.setMaxWidth(852);
        columnsContainer.setMinWidth(852);

        VBox leftColumn = new VBox(20);
        leftColumn.setPrefWidth(416);
        leftColumn.setMaxWidth(416);
        leftColumn.setMinWidth(416);

        VBox rightColumn = new VBox(20);
        rightColumn.setPrefWidth(416);
        rightColumn.setMaxWidth(416);
        rightColumn.setMinWidth(416);
        
        // Load employee data via service layer
        java.util.Map<String, String> pd =
            com.motorph.payroll.service.DashboardDataService.getEmployeeFormDetails(employeeId);
        if (pd.isEmpty()) {
            showAlert("Error", "Employee not found in database.");
        } else {
            java.util.function.Function<String, String> def =
                (v) -> { String x = pd.getOrDefault(v, null); return (x == null || x.isBlank()) ? "—" : x; };

            String firstName = pd.getOrDefault("firstName", "");
            String lastName  = pd.getOrDefault("lastName", "");
            nameLabel.setText(firstName + " " + lastName);

            // Email: fall back to generated if not stored
            String emailDisplay = pd.getOrDefault("email", "");
            if (emailDisplay == null || emailDisplay.isBlank()) emailDisplay = employeeId + "@motorph.com";

            // Address: build from parts
            java.util.StringJoiner addrJoiner = new java.util.StringJoiner(", ");
            for (String part : new String[]{
                    pd.get("streetNum"), pd.get("streetName"), pd.get("barangay"),
                    pd.get("city"), pd.get("province")}) {
                if (part != null && !part.isBlank()) addrJoiner.add(part);
            }
            String address = addrJoiner.length() > 0 ? addrJoiner.toString() : "—";

            // Currency formatter
            java.util.function.Function<String, String> fmtCur = (v) -> {
                try { return "₱" + String.format("%,.2f", Double.parseDouble(v)); }
                catch (Exception ignored) { return "—"; }
            };

            // Leave credits
            String[] lc = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(employeeId);

            // For gov IDs: null means "To Follow" (not yet acquired), matching itobasis behaviour
            java.util.function.Function<String, String> govDef =
                (v) -> { String x = pd.getOrDefault(v, null); return (x == null || x.isBlank()) ? "To Follow" : x; };

            // LEFT COLUMN
            leftColumn.getChildren().addAll(
                createProfileSection("Personal Information", new String[][]{
                    {"Employee ID:", employeeId},
                    {"Full Name:", firstName + " " + lastName},
                    {"Date of Birth:", def.apply("birthday")},
                    {"Gender:", def.apply("gender")},
                    {"Marital Status:", def.apply("maritalStatus")}
                }),
                createProfileSection("Contact Information", new String[][]{
                    {"Email Address:", emailDisplay},
                    {"Phone Number:", def.apply("phone")},
                    {"Address:", address}
                }),
                createProfileSection("Government Identifiers", new String[][]{
                    {"Tax ID (TIN):", govDef.apply("tin")},
                    {"SSS Number:", govDef.apply("sss")},
                    {"PhilHealth:", govDef.apply("philhealth")},
                    {"Pag-IBIG (HDMF):", govDef.apply("pagibig")}
                })
            );

            // RIGHT COLUMN
            String supName = pd.getOrDefault("supervisorName", null);
            String salary  = pd.getOrDefault("basicSalary", null);
            rightColumn.getChildren().addAll(
                createProfileSection("Employment Information", new String[][]{
                    {"Department:", def.apply("department")},
                    {"Position:", def.apply("position")},
                    {"Date Hired:", def.apply("hireDate")},
                    {"Employment Status:", def.apply("status")},
                    {"Supervisor:", (supName != null && !supName.isBlank()) ? supName : "—"}
                }),
                (showSalary ? createProfileSection("Salary Information", new String[][]{
                    {"Basic Salary:", fmtCur.apply(salary)},
                    {"Rice Subsidy:", fmtCur.apply(pd.getOrDefault("riceSubsidy",""))},
                    {"Phone Allowance:", fmtCur.apply(pd.getOrDefault("phoneAllowance",""))},
                    {"Clothing Allowance:", fmtCur.apply(pd.getOrDefault("clothingAllowance",""))}
                }) : new VBox()),
                createProfileSection("Leave Information", new String[][]{
                    {"Total Leave Credits:", lc[0]},
                    {"Sick Leave:", lc[1]},
                    {"Vacation Leave:", lc[2]}
                })
            );
        }
        
        columnsContainer.getChildren().addAll(leftColumn, rightColumn);
        
        // Close button
        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-padding: 10 25; -fx-background-radius: 5;");
        closeBtn.setOnAction(e -> profileStage.close());
        
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.CENTER);
        closeBox.setPadding(new Insets(10, 0, 0, 0));
        
        mainContainer.getChildren().addAll(headerBox, columnsContainer, closeBox);
        scrollPane.setContent(mainContainer);
        
        Scene scene = new Scene(scrollPane);
        profileStage.setScene(scene);
        profileStage.show();
    }
    

    protected VBox createProfileSection(String title, String[][] fields) {
        VBox sectionBox = new VBox(12);
        sectionBox.setPadding(new Insets(16));
        sectionBox.setPrefWidth(376);
        sectionBox.setMaxWidth(376);
        sectionBox.setMinWidth(376);
        sectionBox.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 4, 0, 0, 0); -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 8;");
        
        Label sectionTitle = new Label(title);
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        sectionTitle.setTextFill(Color.web("#1f2937"));
        
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPrefWidth(344);
        
        int row = 0;
        for (String[] field : fields) {
            Label fieldLabel = new Label(field[0]);
            fieldLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 12));
            fieldLabel.setTextFill(Color.web("#374151"));
            fieldLabel.setPrefWidth(120);
            
            Label valueLabel = new Label(field[1]);
            valueLabel.setFont(Font.font("Segoe UI", 12));
            valueLabel.setTextFill(Color.web("#1f2937"));
            valueLabel.setStyle("-fx-background-color: #f9fafb; -fx-background-radius: 4; -fx-padding: 6 8; -fx-border-color: #e5e7eb; -fx-border-width: 1; -fx-border-radius: 4;");
            valueLabel.setPrefWidth(212);
            valueLabel.setWrapText(true);
            
            grid.add(fieldLabel, 0, row);
            grid.add(valueLabel, 1, row);
            row++;
        }
        
        sectionBox.getChildren().addAll(sectionTitle, grid);
        return sectionBox;
    }
    


    /**
     * Configuration for a mini stat card shown in the dashboard header.
     */
    protected static final class StatCardCfg {
        final String title, value, color;
        final AppIcons icon;
        final Runnable onClick;
        final java.util.function.Supplier<String> valueSupplier; // null = static value
        public StatCardCfg(String title, String value, AppIcons icon, String color, Runnable onClick) {
            this(title, value, icon, color, onClick, null);
        }
        public StatCardCfg(String title, String value, AppIcons icon, String color,
                    Runnable onClick, java.util.function.Supplier<String> valueSupplier) {
            this.title = title; this.value = value; this.icon = icon;
            this.color = color; this.onClick = onClick; this.valueSupplier = valueSupplier;
        }
    }

    /**
     * Configuration for a module card shown in the dashboard grid.
     */
    protected static final class ModuleCfg {
        public final AppIcons icon;
        public final String title, description, color;
        public final Runnable onClick;
        public ModuleCfg(AppIcons icon, String title, String description, String color, Runnable onClick) {
            this.icon = icon; this.title = title; this.description = description;
            this.color = color; this.onClick = onClick;
        }
    }

    /**
     * Template method: builds the unified role card dashboard layout.
     *
     * Layout:
     *   [Greeting Label   |  spacer  |  stat1  stat2  stat3 ]  ← headerWithStats
     *   [vertical spacer (30px)                              ]
     *   [ 3×2 module card GridPane  |  Recent History Panel ]  ← bottomRow
     *
     * @param subtitle    second line text under the greeting (e.g. "HR Department Dashboard")
     * @param stats       exactly 3 StatCardCfg objects for the top-right mini cards
     * @param modules     exactly 6 ModuleCfg objects arranged in a 3-column×2-row grid
     */
    protected VBox createRoleCardDashboard(String subtitle,
                                         java.util.List<StatCardCfg> stats,
                                         java.util.List<ModuleCfg> modules) {
        VBox dashboard = new VBox(25);
        dashboard.setPadding(new Insets(30, 40, 30, 40));
        dashboard.setStyle("-fx-background-color: #f8fafc;");
        dashboard.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        dashboard.setFillWidth(true);

        HBox headerWithStats = new HBox(20);
        headerWithStats.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headerWithStats, Priority.ALWAYS);

        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER_LEFT);
        int hourOfDay = LocalDateTime.now().getHour();
        String timeGreeting = hourOfDay < 12 ? "Good Morning"
                            : hourOfDay < 17 ? "Good Afternoon" : "Good Evening";
        Label greetLabel = new Label(timeGreeting + ", " + currentUser.getFullName().split(" ")[0] + "!");
        greetLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        greetLabel.setTextFill(Color.web("#0f172a"));
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setFont(Font.font("Segoe UI", 14));
        subtitleLabel.setTextFill(Color.web("#64748b"));
        header.getChildren().addAll(greetLabel, subtitleLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox statsRow = new HBox(15);
        statsRow.setAlignment(Pos.CENTER_RIGHT);
        java.util.List<javafx.scene.control.Label> _valLabels = new java.util.ArrayList<>();
        java.util.List<java.util.function.Supplier<String>> _suppliers = new java.util.ArrayList<>();
        for (StatCardCfg cfg : stats) {
            VBox statCard = createMiniStatCard(cfg.title, cfg.value, cfg.icon, cfg.color);
            statCard.setCursor(javafx.scene.Cursor.HAND);
            final Runnable action = cfg.onClick;
            statCard.setOnMouseClicked(e -> action.run());
            statsRow.getChildren().add(statCard);
            try {
                javafx.scene.control.Label vl = (javafx.scene.control.Label)
                    ((HBox) statCard.getChildren().get(0)).getChildren().get(1);
                _valLabels.add(vl);
            } catch (Exception _ex) { _valLabels.add(null); }
            _suppliers.add(cfg.valueSupplier);
        }
        if (_suppliers.stream().anyMatch(s -> s != null)) {
            final java.util.List<javafx.scene.control.Label> _lbl = _valLabels;
            final java.util.List<java.util.function.Supplier<String>> _sup = _suppliers;
            javafx.animation.Timeline _timer = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(30), _ev ->
                    new Thread(() -> {
                        for (int _i = 0; _i < _sup.size(); _i++) {
                            if (_sup.get(_i) != null && _lbl.get(_i) != null) {
                                final String _v = _sup.get(_i).get();
                                final javafx.scene.control.Label _l = _lbl.get(_i);
                                Platform.runLater(() -> _l.setText(_v));
                            }
                        }
                    }, "stat-card-refresh").start()
                ));
            _timer.setCycleCount(javafx.animation.Animation.INDEFINITE);
            _timer.play();
            dashboard.sceneProperty().addListener((_obs, _old, _new) -> {
                if (_new == null) _timer.stop();
            });
        }

        headerWithStats.getChildren().addAll(header, spacer, statsRow);

        Region verticalSpacer = new Region();
        verticalSpacer.setPrefHeight(30);
        verticalSpacer.setMaxHeight(30);

        HBox bottomRow = new HBox(30);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        VBox cardsContainer = new VBox();
        cardsContainer.setAlignment(Pos.CENTER_LEFT);

        GridPane cardGrid = new GridPane();
        cardGrid.setHgap(20);
        cardGrid.setVgap(20);
        cardGrid.setAlignment(Pos.CENTER_LEFT);

        int col = 0, row = 0;
        for (ModuleCfg cfg : modules) {
            VBox card = createModuleCard(cfg.icon, cfg.title, cfg.description, cfg.color);
            final Runnable action = cfg.onClick;
            card.setOnMouseClicked(e -> action.run());
            cardGrid.add(card, col, row);
            col++;
            if (col > 2) { col = 0; row++; }
        }

        cardsContainer.getChildren().add(cardGrid);

        VBox historyPanel = createRecentHistoryPanel();
        bottomRow.getChildren().addAll(cardsContainer, historyPanel);
        HBox.setHgrow(cardsContainer, Priority.ALWAYS);
        HBox.setHgrow(historyPanel, Priority.NEVER);

        VBox mainContent = new VBox(20);
        mainContent.setAlignment(Pos.CENTER);
        mainContent.getChildren().add(bottomRow);

        dashboard.getChildren().addAll(headerWithStats, verticalSpacer, mainContent);
        return dashboard;
    }

    /**
     * Create Finance Department Dashboard (card-based, no sidebar)
     */
    protected VBox createFinanceDepartmentDashboard() {
        double[] _ps = getMonthlyPayrollStats();
        String _gFmt = _ps[0] > 0 ? "₱" + fmtCompact(_ps[0]) : "—";
        String _dFmt = _ps[1] > 0 ? "₱" + fmtCompact(_ps[1]) : "—";
        String _nFmt = _ps[2] > 0 ? "₱" + fmtCompact(_ps[2]) : "—";
        java.util.List<StatCardCfg> stats = java.util.List.of(
            new StatCardCfg("Monthly Payroll", _gFmt, AppIcons.MONEY, "#3b82f6",
                () -> {
                    double[] s = getMonthlyPayrollStats();
                    String _mon = java.time.YearMonth.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy"));
                    Alert _a = new Alert(Alert.AlertType.CONFIRMATION);
                    _a.setTitle("Monthly Payroll \u2014 " + _mon);
                    _a.setHeaderText("Payroll Summary for " + _mon);
                    _a.setContentText(
                        "Gross Payroll    :  \u20b1" + String.format("%,.2f", s[0]) + "\n" +
                        "Total Deductions :  \u20b1" + String.format("%,.2f", s[1]) + "\n" +
                        "Net Payroll      :  \u20b1" + String.format("%,.2f", s[2]) + "\n\n" +
                        "Source: payroll_transaction table\n" +
                        "Period: current calendar month\n\n" +
                        (s[0] == 0
                            ? "\u26a0 No payroll data found for this month.\n" +
                              "  Run Payroll Processing to generate records.\n\n"
                            : "") +
                        "Open Payroll Processing?");
                    _a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    _a.showAndWait().ifPresent(_r -> {
                        if (_r == ButtonType.YES)
                            navigateInCurrentTab(createPayrollProcessingView());
                    });
                },
                () -> { double[] s = getMonthlyPayrollStats(); return s[0] > 0 ? "\u20b1" + fmtCompact(s[0]) : "\u2014"; }),
            new StatCardCfg("Tax Processed", _dFmt, AppIcons.GOVERNMENT, "#22c55e",
                () -> {
                    double[] s = getMonthlyPayrollStats();
                    String _mon = java.time.YearMonth.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy"));
                    Alert _a = new Alert(Alert.AlertType.CONFIRMATION);
                    _a.setTitle("Tax Processed \u2014 " + _mon);
                    _a.setHeaderText("Total Deductions for " + _mon);
                    _a.setContentText(
                        "Total Deductions :  \u20b1" + String.format("%,.2f", s[1]) + "\n\n" +
                        "Includes: SSS, PhilHealth, Pag-IBIG,\n" +
                        "  and Withholding Tax (BIR)\n\n" +
                        "\u26a0 Note: This figure reflects all statutory\n" +
                        "  deductions recorded in payroll_transaction.\n" +
                        "  It is NOT withholding tax alone.\n\n" +
                        (s[1] == 0
                            ? "\u26a0 No deduction data found for this month.\n" +
                              "  Run Payroll Processing first.\n\n"
                            : "") +
                        "Open Financial Reports?");
                    _a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    _a.showAndWait().ifPresent(_r -> {
                        if (_r == ButtonType.YES)
                            navigateInCurrentTab(createFinancialReportsView());
                    });
                },
                () -> { double[] s = getMonthlyPayrollStats(); return s[1] > 0 ? "\u20b1" + fmtCompact(s[1]) : "\u2014"; }),
            new StatCardCfg("Net Payroll", _nFmt, AppIcons.ANALYTICS, "#8b5cf6",
                () -> {
                    double[] s = getMonthlyPayrollStats();
                    String _mon = java.time.YearMonth.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy"));
                    Alert _a = new Alert(Alert.AlertType.CONFIRMATION);
                    _a.setTitle("Net Payroll \u2014 " + _mon);
                    _a.setHeaderText("Net Payroll Disbursement for " + _mon);
                    _a.setContentText(
                        "Net Payroll      :  \u20b1" + String.format("%,.2f", s[2]) + "\n" +
                        "Gross Payroll    :  \u20b1" + String.format("%,.2f", s[0]) + "\n" +
                        "Total Deductions :  \u20b1" + String.format("%,.2f", s[1]) + "\n\n" +
                        "Net = Gross \u2212 Deductions\n\n" +
                        (s[2] == 0
                            ? "\u26a0 No net payroll data found for this month.\n" +
                              "  Run Payroll Processing first.\n\n"
                            : "") +
                        "Open Financial Reports?");
                    _a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    _a.showAndWait().ifPresent(_r -> {
                        if (_r == ButtonType.YES)
                            navigateInCurrentTab(createFinancialReportsView());
                    });
                },
                () -> { double[] s = getMonthlyPayrollStats(); return s[2] > 0 ? "\u20b1" + fmtCompact(s[2]) : "\u2014"; })
        );
        java.util.List<ModuleCfg> modules = java.util.List.of(
            new ModuleCfg(AppIcons.MONEY,      "Payroll Processing",  "Calculate and process salaries",      "#3b82f6",
                () -> { addTransactionToHistory("Payroll Processing Accessed");  navigateInCurrentTab(createPayrollProcessingView());  }),
            new ModuleCfg(AppIcons.SETTINGS,   "Payroll Adjustments", "Correct and adjust payroll records",  "#22c55e",
                () -> { addTransactionToHistory("Payroll Adjustments Accessed"); navigateTo(createPayrollAdjustmentsView()); }),
            new ModuleCfg(AppIcons.ANALYTICS,  "Budget Planning",     "Department budget allocation",        "#d97706",
                () -> { addTransactionToHistory("Budget Planning Accessed");     navigateInCurrentTab(createBudgetPlanningView()); }),
            new ModuleCfg(AppIcons.DOCUMENT,   "Financial Reports",   "P&L, balance sheets",                "#8b5cf6",
                () -> { addTransactionToHistory("Financial Reports Accessed");   navigateInCurrentTab(createFinancialReportsView()); })
        );
        return createRoleCardDashboard("Financial Management & Payroll Processing", stats, modules);
    }

    /**
     * Create IT Department Dashboard (card-based, no sidebar)
     */
    protected VBox createITDepartmentDashboard() {
        int[] tc = getItTicketCounts();
        java.util.List<StatCardCfg> stats = java.util.List.of(
            new StatCardCfg("Open Tickets",   String.valueOf(tc[0]), AppIcons.TARGET,      "#ef4444",
                () -> navigateInCurrentTab(createITHelpDeskView("Open")),
                () -> String.valueOf(getItTicketCounts()[0])),
            new StatCardCfg("In Progress",    String.valueOf(tc[1]), AppIcons.TRENDING_UP, "#f59e0b",
                () -> navigateInCurrentTab(createITHelpDeskView("In Progress")),
                () -> String.valueOf(getItTicketCounts()[1])),
            new StatCardCfg("Resolved Today", String.valueOf(tc[2]), AppIcons.APPROVAL,    "#22c55e",
                () -> navigateInCurrentTab(createITHelpDeskView("Resolved")),
                () -> String.valueOf(getItTicketCounts()[2]))
        );
        java.util.List<ModuleCfg> modules = java.util.List.of(
            new ModuleCfg(AppIcons.TARGET,      "Help Desk",      "Manage support tickets",             "#3b82f6",
                () -> { addTransactionToHistory("Help Desk Accessed");       navigateInCurrentTab(createITHelpDeskView(null)); }),
            new ModuleCfg(AppIcons.SECURITY,    "Security",       "Account & credential management",    "#dc2626",
                () -> { addTransactionToHistory("Security Accessed");        navigateInCurrentTab(createITSecurityView()); }),
            new ModuleCfg(AppIcons.ANALYTICS,   "System Monitor", "Real-time system health & sessions", "#22c55e",
                () -> { addTransactionToHistory("System Monitor Accessed");  navigateInCurrentTab(createITSystemMonitorView()); }),
            new ModuleCfg(AppIcons.DATABASE,    "Database Admin", "Backup and optimization",            "#8b5cf6",
                () -> { addTransactionToHistory("Database Admin Accessed");  navigateInCurrentTab(createITDatabaseAdminView()); }),
            new ModuleCfg(AppIcons.SETTINGS,    "Maintenance",    "System updates and patches",         "#d97706",
                () -> { addTransactionToHistory("Maintenance Accessed");     navigateInCurrentTab(createSystemMaintenanceView()); })
        );
        VBox itDash = createRoleCardDashboard("System Administration & IT Support", stats, modules);
        try {
            HBox hRow  = (HBox) itDash.getChildren().get(0);
            HBox sRow  = (HBox) hRow.getChildren().get(2);
            Label lOpen = (Label)((HBox)((VBox) sRow.getChildren().get(0)).getChildren().get(0)).getChildren().get(1);
            Label lProg = (Label)((HBox)((VBox) sRow.getChildren().get(1)).getChildren().get(0)).getChildren().get(1);
            Label lRes  = (Label)((HBox)((VBox) sRow.getChildren().get(2)).getChildren().get(0)).getChildren().get(1);
            javafx.animation.Timeline dashTimer = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> {
                    int[] nt = getItTicketCounts();
                    lOpen.setText(String.valueOf(nt[0]));
                    lProg.setText(String.valueOf(nt[1]));
                    lRes.setText(String.valueOf(nt[2]));
                }));
            dashTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
            dashTimer.play();
            itDash.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) dashTimer.stop(); });
        } catch (Exception ignored) { System.err.println("Ignored exception: " + ignored.getMessage()); }
        return itDash;
    }

    /** Returns [gross, totalDeductions, net] payroll totals for the current calendar month. */
    protected double[] getMonthlyPayrollStats() {
        return DashboardDataService.getMonthlyPayrollStats();
    }

    /** Compact-formats a number: 2500000→"2.5M", 450000→"450K", 500→"500". */
    protected String fmtCompact(double v) {
        if (v >= 1_000_000) return String.format("%.1fM", v / 1_000_000);
        if (v >= 1_000)     return String.format("%.0fK", v / 1_000);
        return String.format("%.0f", v);
    }

    /** Returns [open, inProgress, resolvedToday] ticket counts from DB. */
    protected int[] getItTicketCounts() {
        return DashboardDataService.getItTicketCounts();
    }

    protected void ensureItTicketTable(java.sql.Connection conn) throws Exception {
        DashboardDataService.ensureItTicketTable(conn);
    }

    /**
     * IT Help Desk: full ticket management view for IT staff.
     * @param initialStatus pre-set status filter, or null for "All"
     */
    protected VBox createITHelpDeskView(String initialStatus) {
        VBox layout = new VBox(16);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color: #f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "IT Help Desk — Ticket Management", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        // --- Stats chips (refreshed on each data load) ---
        HBox statsBar = new HBox(12);
        statsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshItStats = () -> {
            int[] tc = getItTicketCounts();
            statsBar.getChildren().setAll(
                createItStatChip("Open",           String.valueOf(tc[0]), "#ef4444"),
                createItStatChip("In Progress",    String.valueOf(tc[1]), "#f59e0b"),
                createItStatChip("Resolved Today", String.valueOf(tc[2]), "#22c55e"));
        };
        refreshItStats.run();

        // --- Filter row ---
        HBox filterRow = new HBox(12);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(14));
        filterRow.setStyle("-fx-background-color: white; -fx-background-radius: 8;" +
            "-fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 8;");

        Label filterLbl = new Label("Filter:");
        filterLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All", "Open", "In Progress", "Resolved", "Closed");
        statusFilter.setValue(initialStatus != null ? initialStatus : "All");
        statusFilter.setPrefWidth(130);

        ComboBox<String> priorityFilter = new ComboBox<>();
        priorityFilter.getItems().addAll("All", "Critical", "High", "Medium", "Low");
        priorityFilter.setValue("All");
        priorityFilter.setPrefWidth(110);

        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.getItems().addAll("All", "Payroll System", "Password Reset",
            "Software Issue", "Hardware Issue", "Network", "Email", "Printer/Scanner", "Other");
        categoryFilter.setValue("All");
        categoryFilter.setPrefWidth(155);

        TextField searchField = new TextField();
        searchField.setPromptText("Search name or subject…");
        searchField.setPrefWidth(210);

        Button filterBtn = new Button("Apply");
        filterBtn.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; " +
            "-fx-font-weight: bold; -fx-padding: 7 16; -fx-background-radius: 6;");

        filterRow.getChildren().addAll(filterLbl, statusFilter, priorityFilter, categoryFilter, searchField, filterBtn);

        // --- Table ---
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<String[], String> colNo       = new TableColumn<>("Ticket No");
        TableColumn<String[], String> colName     = new TableColumn<>("Requester");
        TableColumn<String[], String> colCat      = new TableColumn<>("Category");
        TableColumn<String[], String> colPri      = new TableColumn<>("Priority");
        TableColumn<String[], String> colSubject  = new TableColumn<>("Subject");
        TableColumn<String[], String> colStatus   = new TableColumn<>("Status");
        TableColumn<String[], String> colCreated  = new TableColumn<>("Created");
        TableColumn<String[], String> colAction   = new TableColumn<>("Action");

        colNo.setCellValueFactory(d      -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        colName.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        colCat.setCellValueFactory(d     -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        colPri.setCellValueFactory(d     -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        colSubject.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        colStatus.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
        colCreated.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));

        colNo.setPrefWidth(110); colName.setPrefWidth(130); colCat.setPrefWidth(140);
        colPri.setPrefWidth(85); colSubject.setPrefWidth(230); colStatus.setPrefWidth(95);
        colCreated.setPrefWidth(120); colAction.setPrefWidth(80);

        colPri.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Critical".equals(v) ? "#b91c1c" : "High".equals(v) ? "#ef4444" : "Medium".equals(v) ? "#f59e0b" : "#22c55e";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        colStatus.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v) ? "#ef4444" : "In Progress".equals(v) ? "#f59e0b" : "Resolved".equals(v) ? "#22c55e" : "#6b7280";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        // Holder so colAction cell factory can reference loadData defined below
        Runnable[] refreshHolder = {null};

        colAction.setCellFactory(col -> new TableCell<String[], String>() {
            final Button btn = new Button("Update");
            { btn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;"); }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                setGraphic(btn);
                btn.setOnAction(e -> openTicketUpdateDialog(getTableView().getItems().get(getIndex()), getTableView(), () -> { if (refreshHolder[0] != null) refreshHolder[0].run(); }));
            }
        });

        table.getColumns().addAll(colNo, colName, colCat, colPri, colSubject, colStatus, colCreated, colAction);

        // --- Load data ---
        Runnable loadData = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService.getItTickets(
                statusFilter.getValue(), priorityFilter.getValue(),
                categoryFilter.getValue(), searchField.getText().trim());
            table.getItems().setAll(rows);
            if (rows.isEmpty()) table.setPlaceholder(new Label("No tickets found for the selected filters."));
            refreshItStats.run();
        };
        refreshHolder[0] = loadData;
        loadData.run();
        filterBtn.setOnAction(e -> loadData.run());
        searchField.setOnAction(e -> loadData.run());

        // --- Bottom bar ---
        HBox bottomBar = new HBox(10);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 16; -fx-background-radius:6;");
        refreshBtn.setOnAction(e -> loadData.run());
        bottomBar.getChildren().add(refreshBtn);

        // Auto-refresh table + stats bar every 10 seconds
        javafx.animation.Timeline helpDeskTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> loadData.run()));
        helpDeskTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        helpDeskTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) helpDeskTimer.stop(); });

        layout.getChildren().addAll(header, statsBar, filterRow, table, bottomBar);
        return layout;
    }

    protected HBox createItStatChip(String label, String value, String color) {
        HBox chip = new HBox(8);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setPadding(new Insets(8, 18, 8, 18));
        chip.setStyle("-fx-background-color:" + color + "18; -fx-background-radius:20;" +
            "-fx-border-color:" + color + "50; -fx-border-width:1; -fx-border-radius:20;");
        Label val = new Label(value);
        val.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        val.setTextFill(Color.web(color));
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", 12));
        lbl.setTextFill(Color.web("#64748b"));
        chip.getChildren().addAll(val, lbl);
        return chip;
    }

    protected void openTicketUpdateDialog(String[] row, TableView<String[]> table, Runnable onSaved) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Update Ticket — " + row[1]);
        dialog.setWidth(560);
        dialog.setHeight(580);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label titleLbl = new Label("Ticket: " + row[1]);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLbl.setTextFill(Color.web("#0f172a"));

        GridPane info = new GridPane();
        info.setHgap(12); info.setVgap(8);
        info.setPadding(new Insets(12));
        info.setStyle("-fx-background-color:white; -fx-background-radius:8;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
        addItInfoRow(info, 0, "Requester:", row[3] + " (ID: " + row[2] + ")");
        addItInfoRow(info, 1, "Category:",  row[4]);
        addItInfoRow(info, 2, "Priority:",  row[5]);
        addItInfoRow(info, 3, "Subject:",   row[6]);
        addItInfoRow(info, 4, "Created:",   row[8]);
        if (row[9] != null && !row[9].isEmpty()) addItInfoRow(info, 5, "Description:", row[9]);

        Label statusLbl = new Label("Status:");
        statusLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("Open", "In Progress", "Resolved", "Closed");
        statusBox.setValue(row[7]);
        statusBox.setPrefWidth(180);

        Label assignLbl = new Label("Assigned To:");
        assignLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        TextField assignField = new TextField(row[10] != null ? row[10] : "");
        assignField.setPromptText("IT staff name");

        Label resLbl = new Label("Resolution Notes:");
        resLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        TextArea resArea = new TextArea(row[11] != null ? row[11] : "");
        resArea.setPromptText("Describe how the issue was resolved…");
        resArea.setPrefRowCount(4);
        resArea.setWrapText(true);

        statusBox.setOnAction(e -> {
            boolean closing = "Resolved".equals(statusBox.getValue()) || "Closed".equals(statusBox.getValue());
            resArea.setPromptText(closing ? "Required: describe resolution…" : "Optional: add progress notes…");
        });

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button saveBtn = new Button("Save Changes");
        saveBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        saveBtn.setOnAction(e -> {
            String newStatus = statusBox.getValue();
            String resolution = resArea.getText().trim();
            boolean isClosing = "Resolved".equals(newStatus) || "Closed".equals(newStatus);
            if (isClosing && resolution.isEmpty()) {
                showAlert("Resolution Required",
                    "Please provide resolution notes when marking a ticket as " + newStatus + ".");
                return;
            }
            boolean ok = com.motorph.payroll.service.DashboardDataService.updateItTicket(
                Integer.parseInt(row[0]), newStatus,
                assignField.getText().trim(), resolution);
            if (ok) {
                row[7]  = newStatus;
                row[10] = assignField.getText().trim();
                row[11] = resolution;
                dialog.close();
                if (onSaved != null) onSaved.run();
                showAlert("Ticket Updated", "Ticket " + row[1] + " updated to \"" + newStatus + "\".");
            } else {
                showAlert("Error", "Could not update ticket.");
            }
        });

        buttons.getChildren().addAll(saveBtn, cancelBtn);
        layout.getChildren().addAll(titleLbl, info, statusLbl, statusBox, assignLbl, assignField, resLbl, resArea, buttons);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }

    private void addItInfoRow(GridPane grid, int row, String label, String value) {
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web("#64748b"));
        Label val = new Label(value != null ? value : "—");
        val.setFont(Font.font("Segoe UI", 12));
        val.setTextFill(Color.web("#0f172a"));
        val.setWrapText(true);
        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
        GridPane.setHgrow(val, Priority.ALWAYS);
    }

    /** IT System Monitor: real-time system health view. */
    protected VBox createITSystemMonitorView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "System Monitor", "#22c55e");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        boolean dbOk = testDbConnection();
        Runtime rt   = Runtime.getRuntime();
        long usedMb  = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long maxMb   = rt.maxMemory() / (1024 * 1024);
        int[] tc     = getItTicketCounts();

        VBox dbCard     = createSysMetricCard("Database Connection",
            dbOk ? "● Connected" : "● Disconnected",
            dbOk ? "#22c55e" : "#ef4444");
        VBox memCard    = createSysMetricCard("JVM Memory Usage",
            usedMb + " MB used  /  " + maxMb + " MB max", "#3b82f6");
        VBox empCard    = createSysMetricCard("Registered Employees",
            getActualEmployeeCount() + " accounts", "#8b5cf6");
        VBox ticketCard = createSysMetricCard("Ticket Summary",
            "Open: " + tc[0] + "    In Progress: " + tc[1] + "    Resolved Today: " + tc[2], "#f59e0b");
        VBox javaCard   = createSysMetricCard("Java Runtime",
            "Version " + System.getProperty("java.version") + "  —  " + System.getProperty("os.name"), "#64748b");

        HBox row1 = new HBox(16), row2 = new HBox(16);
        row1.setFillHeight(true); row2.setFillHeight(true);
        HBox.setHgrow(dbCard, Priority.ALWAYS); HBox.setHgrow(memCard,  Priority.ALWAYS);
        HBox.setHgrow(empCard,Priority.ALWAYS); HBox.setHgrow(ticketCard,Priority.ALWAYS);
        HBox.setHgrow(javaCard,Priority.ALWAYS);
        row1.getChildren().addAll(dbCard, memCard, empCard);
        row2.getChildren().addAll(ticketCard, javaCard);

        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 16; -fx-background-radius:6;");
        refreshBtn.setOnAction(e -> navigateInCurrentTab(createITSystemMonitorView()));

        layout.getChildren().addAll(header, row1, row2, refreshBtn);
        return layout;
    }

    protected VBox createSysMetricCard(String title, String value, String color) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:" + color + "50; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.07),8,0,0,2);");
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        titleLbl.setTextFill(Color.web("#64748b"));
        Label valueLbl = new Label(value);
        valueLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        valueLbl.setTextFill(Color.web(color));
        valueLbl.setWrapText(true);
        card.getChildren().addAll(titleLbl, valueLbl);
        return card;
    }

    protected boolean testDbConnection() {
        return com.motorph.payroll.service.DashboardDataService.testDbConnection();
    }

    /** IT Database Admin: table browser with analyze and optimize operations. */
    protected VBox createITDatabaseAdminView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Database Administration", "#8b5cf6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        // ── Stat cards ────────────────────────────────────────────────────────
        Label tableCountLbl = new Label("—");
        Label totalRowsLbl  = new Label("—");
        Label dbSizeLbl     = new Label("—");
        for (Label l : new Label[]{tableCountLbl, totalRowsLbl, dbSizeLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        HBox statsRow = new HBox(20,
            buildMaintStatCard("Total Tables",   tableCountLbl, "#8b5cf6"),
            buildMaintStatCard("Estimated Rows", totalRowsLbl,  "#3b82f6"),
            buildMaintStatCard("Database Size",  dbSizeLbl,     "#22c55e"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── Table browser ─────────────────────────────────────────────────────
        TableView<String[]> tableView = new TableView<>();
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableView.setPrefHeight(380);
        tableView.setStyle("-fx-background-color:white; -fx-background-radius:10;");
        tableView.setPlaceholder(new Label("No tables found."));

        TableColumn<String[], String> tNameCol   = new TableColumn<>("Table Name");
        TableColumn<String[], String> engineCol  = new TableColumn<>("Engine");
        TableColumn<String[], String> rowsCol    = new TableColumn<>("Rows");
        TableColumn<String[], String> sizeCol    = new TableColumn<>("Data Size");
        tNameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 && d.getValue()[0] != null ? d.getValue()[0] : ""));
        engineCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 && d.getValue()[1] != null ? d.getValue()[1] : ""));
        rowsCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 && d.getValue()[2] != null ? d.getValue()[2] : ""));
        sizeCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 3 && d.getValue()[3] != null ? d.getValue()[3] : ""));
        tableView.getColumns().addAll(tNameCol, engineCol, rowsCol, sizeCol);

        javafx.collections.ObservableList<String[]> tableData =
            javafx.collections.FXCollections.observableArrayList();
        tableView.setItems(tableData);

        // ── Action bar ────────────────────────────────────────────────────────
        Label selHint = new Label("\u2190 Select a table to run maintenance operations");
        selHint.setFont(Font.font("Segoe UI", 12));
        selHint.setTextFill(Color.web("#64748b"));

        Button analyzeBtn = new Button("Analyze Table");
        analyzeBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");
        Button optimizeBtn = new Button("Optimize Table");
        optimizeBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");
        Button analyzeAllBtn = new Button("Analyze All Tables");
        analyzeAllBtn.setStyle("-fx-background-color:#8b5cf6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");

        analyzeBtn.setDisable(true);
        optimizeBtn.setDisable(true);

        tableView.getSelectionModel().selectedItemProperty().addListener((obs, ov, sel) -> {
            boolean has = sel != null;
            analyzeBtn.setDisable(!has);
            optimizeBtn.setDisable(!has);
            selHint.setText(has ? "Selected: " + sel[0]
                : "\u2190 Select a table to run maintenance operations");
        });
        analyzeBtn.setOnAction(e -> {
            String[] sel = tableView.getSelectionModel().getSelectedItem();
            if (sel != null) runDbTableOp("ANALYZE", sel[0], selHint);
        });
        optimizeBtn.setOnAction(e -> {
            String[] sel = tableView.getSelectionModel().getSelectedItem();
            if (sel != null) runDbTableOp("OPTIMIZE", sel[0], selHint);
        });
        analyzeAllBtn.setOnAction(e -> {
            java.util.List<String[]> snapshot =
                new java.util.ArrayList<>(tableData);
            new Thread(() -> {
                int done = 0;
                for (String[] row : snapshot) {
                    try (java.sql.Connection c =
                            MySQLDatabaseConnection.getInstance().getNewConnection()) {
                        if (c != null)
                            c.createStatement().execute("ANALYZE TABLE `" + row[0] + "`");
                        done++;
                    } catch (Exception ex) {
                        System.err.println("Analyze error on " + row[0] + ": " + ex.getMessage());
                    }
                }
                final int finalDone = done;
                Platform.runLater(() -> {
                    Alert a = new Alert(Alert.AlertType.INFORMATION);
                    a.setTitle("Analyze Complete");
                    a.setHeaderText("Analyze All Tables");
                    a.setContentText(finalDone + " table" +
                        (finalDone == 1 ? "" : "s") + " analyzed successfully.");
                    a.showAndWait();
                });
            }, "analyze-all").start();
        });

        Region actSpacer = new Region();
        HBox.setHgrow(actSpacer, Priority.ALWAYS);
        HBox actionBar = new HBox(12, selHint, actSpacer, analyzeBtn, optimizeBtn, analyzeAllBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(12, 16, 12, 16));
        actionBar.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");

        // ── Background loader ─────────────────────────────────────────────────
        new Thread(() -> {
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            long totalRows = 0, totalSize = 0;
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    java.sql.ResultSet rs = c.prepareStatement(
                        "SELECT TABLE_NAME, ENGINE, " +
                        "COALESCE(TABLE_ROWS,0) AS tbl_rows, " +
                        "COALESCE(DATA_LENGTH+INDEX_LENGTH,0) AS tbl_size " +
                        "FROM INFORMATION_SCHEMA.TABLES " +
                        "WHERE TABLE_SCHEMA = DATABASE() " +
                        "ORDER BY TABLE_NAME").executeQuery();
                    while (rs.next()) {
                        long r = rs.getLong("tbl_rows");
                        long s = rs.getLong("tbl_size");
                        totalRows += r; totalSize += s;
                        rows.add(new String[]{
                            rs.getString("TABLE_NAME"),
                            rs.getString("ENGINE") != null ? rs.getString("ENGINE") : "\u2014",
                            String.format("%,d", r),
                            formatDbBytes(s)
                        });
                    }
                }
            } catch (Exception ex) {
                System.err.println("DB Admin loader error: " + ex.getMessage());
            }
            final java.util.List<String[]> fr = rows;
            final long fRows = totalRows, fSize = totalSize;
            Platform.runLater(() -> {
                tableData.setAll(fr);
                tableCountLbl.setText(String.valueOf(fr.size()));
                totalRowsLbl.setText(String.format("%,d", fRows));
                dbSizeLbl.setText(formatDbBytes(fSize));
            });
        }, "db-admin-loader").start();

        layout.getChildren().addAll(header, statsRow, tableView, actionBar);
        return layout;
    }

    private void runDbTableOp(String op, String tableName, Label statusLbl) {
        Platform.runLater(() ->
            statusLbl.setText("Running " + op + " on `" + tableName + "`..."));
        new Thread(() -> {
            String result = "OK";
            boolean validOp = "ANALYZE".equals(op) || "OPTIMIZE".equals(op) ||
                              "CHECK".equals(op) || "REPAIR".equals(op);
            boolean validTable = tableName != null &&
                                 tableName.matches("[a-zA-Z_][a-zA-Z0-9_]*");
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null && validOp && validTable) {
                    java.sql.ResultSet rs = c.createStatement()
                        .executeQuery(op + " TABLE `" + tableName + "`");
                    if (rs.next()) {
                        String msg = rs.getString("Msg_text");
                        if (msg != null) result = msg;
                    }
                }
            } catch (Exception ex) {
                result = "Error: " + ex.getMessage();
            }
            final String finalResult = result;
            Platform.runLater(() ->
                statusLbl.setText(op + " `" + tableName + "`: " + finalResult));
        }, "db-table-op").start();
    }

    private static String formatDbBytes(long bytes) {
        if (bytes < 1024L)              return bytes + " B";
        if (bytes < 1024L * 1024)       return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024)return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB",  bytes / (1024.0 * 1024 * 1024));
    }

    /** IT Security: full credential and account management with TabPane. */
    protected VBox createITSecurityView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Security Management — Account & Credential Control", "#dc2626");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        com.motorph.payroll.service.DashboardDataService.ensureUserCredentialsTable();

        javafx.scene.control.TabPane tabs = new javafx.scene.control.TabPane();
        tabs.setTabClosingPolicy(javafx.scene.control.TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        javafx.scene.control.Tab setupTab = new javafx.scene.control.Tab("New Hire Account Setup");
        setupTab.setContent(buildNewHireSetupPane());
        javafx.scene.control.Tab mgmtTab = new javafx.scene.control.Tab("Account Management");
        mgmtTab.setContent(buildAccountMgmtPane());
        tabs.getTabs().addAll(setupTab, mgmtTab);

        layout.getChildren().addAll(header, tabs);
        return layout;
    }

    protected void ensureUserCredentialsTable(java.sql.Connection conn) throws Exception {
        conn.createStatement().executeUpdate(
            "CREATE TABLE IF NOT EXISTS user_credentials (" +
            "  emp_id         VARCHAR(20)  PRIMARY KEY," +
            "  password       VARCHAR(200) NOT NULL DEFAULT 'Password@123'," +
            "  account_status VARCHAR(20)  NOT NULL DEFAULT 'Active'," +
            "  created_by     VARCHAR(100)," +
            "  created_at     DATETIME DEFAULT CURRENT_TIMESTAMP," +
            "  last_reset     DATETIME," +
            "  reset_by       VARCHAR(100)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    }

    /** Creates system_audit_log table if it does not yet exist. */
    protected void ensureSystemAuditLogTable(java.sql.Connection conn) throws Exception {
        conn.createStatement().executeUpdate(
            "CREATE TABLE IF NOT EXISTS system_audit_log (" +
            "  log_id       INT AUTO_INCREMENT PRIMARY KEY," +
            "  emp_id       VARCHAR(20)  NOT NULL," +
            "  action       VARCHAR(255) NOT NULL," +
            "  performed_at DATETIME DEFAULT CURRENT_TIMESTAMP" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    }

    /** Tab 1: employees without credentials. IT provisions their initial account here. */
    protected ScrollPane buildNewHireSetupPane() {
        VBox pane = new VBox(14);
        pane.setPadding(new Insets(16));

        Label info = new Label(
            "Employees listed below do not yet have a custom system account. " +
            "Click 'Create Account' to set an individual login password for the employee.");
        info.setFont(Font.font("Segoe UI", 13));
        info.setTextFill(Color.web("#64748b"));
        info.setWrapText(true);


        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(360);

        TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
        TableColumn<String[], String> cName = new TableColumn<>("Full Name");
        TableColumn<String[], String> cDept = new TableColumn<>("Department");
        TableColumn<String[], String> cRole = new TableColumn<>("Position");
        TableColumn<String[], String> cAct  = new TableColumn<>("Action");

        cId.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cDept.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cRole.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cId.setPrefWidth(100); cName.setPrefWidth(190); cDept.setPrefWidth(160);
        cRole.setPrefWidth(180); cAct.setPrefWidth(130);

        cAct.setCellFactory(col -> new TableCell<String[], String>() {
            final Button btn = new Button("Create Account");
            { btn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 12; -fx-background-radius:4;"); }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                setGraphic(btn);
                btn.setOnAction(e -> {
                    String[] row = getTableView().getItems().get(getIndex());
                    openCreateAccountDialog(row, () -> getTableView().getItems().remove(row));
                });
            }
        });
        table.getColumns().addAll(cId, cName, cDept, cRole, cAct);

        java.util.List<String[]> noCredRows = com.motorph.payroll.service.DashboardDataService.getEmployeesWithoutCredentials();
        table.getItems().setAll(noCredRows);
        if (noCredRows.isEmpty())
            table.setPlaceholder(new Label("All employees have custom system credentials configured."));

        pane.getChildren().addAll(info, table);
        ScrollPane sp = new ScrollPane(pane);
        sp.setFitToWidth(true); sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }

    /** Tab 2: all accounts. IT can reset passwords and enable/disable accounts. */
    protected ScrollPane buildAccountMgmtPane() {
        VBox pane = new VBox(14);
        pane.setPadding(new Insets(16));

        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.setPadding(new Insets(10));
        filterRow.setStyle("-fx-background-color:white; -fx-background-radius:8;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All", "Custom Account", "Default Password");
        statusFilter.setValue("All"); statusFilter.setPrefWidth(160);
        TextField search = new TextField();
        search.setPromptText("Search employee…"); search.setPrefWidth(200);
        Button filterBtn = new Button("Apply");
        filterBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-padding:7 16; -fx-background-radius:6;");
        filterRow.getChildren().addAll(new Label("Filter:"), statusFilter, search, filterBtn);

        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(420);

        TableColumn<String[], String> cId      = new TableColumn<>("Emp ID");
        TableColumn<String[], String> cName    = new TableColumn<>("Full Name");
        TableColumn<String[], String> cDept    = new TableColumn<>("Department");
        TableColumn<String[], String> cAcct    = new TableColumn<>("Account Type");
        TableColumn<String[], String> cStatus  = new TableColumn<>("Status");
        TableColumn<String[], String> cCreated = new TableColumn<>("Provisioned");
        TableColumn<String[], String> cAct     = new TableColumn<>("Actions");

        cId.setCellValueFactory(d      -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cName.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cDept.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cAcct.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cStatus.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cCreated.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        cId.setPrefWidth(85); cName.setPrefWidth(155); cDept.setPrefWidth(140);
        cAcct.setPrefWidth(110); cStatus.setPrefWidth(85); cCreated.setPrefWidth(110); cAct.setPrefWidth(155);

        cAcct.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v); setStyle("-fx-text-fill:" + ("Custom".equals(v) ? "#3b82f6" : "#94a3b8") +
                    "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cStatus.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v); setStyle("-fx-text-fill:" + ("Disabled".equals(v) ? "#ef4444" : "#22c55e") +
                    "; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cAct.setCellFactory(col -> new TableCell<String[], String>() {
            final Button resetBtn  = new Button("Reset PW");
            final Button toggleBtn = new Button();
            final HBox box = new HBox(5, resetBtn, toggleBtn);
            {
                resetBtn.setStyle("-fx-background-color:#f59e0b; -fx-text-fill:white; -fx-font-size:10; -fx-padding:4 8; -fx-background-radius:4;");
                toggleBtn.setStyle("-fx-text-fill:white; -fx-font-size:10; -fx-padding:4 8; -fx-background-radius:4;");
            }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                String[] row = getTableView().getItems().get(getIndex());
                boolean hasCustom  = "Custom".equals(row[4]);
                boolean isDisabled = "Disabled".equals(row[5]);
                resetBtn.setVisible(hasCustom); resetBtn.setManaged(hasCustom);
                toggleBtn.setText(isDisabled ? "Enable" : "Disable");
                toggleBtn.setStyle("-fx-background-color:" + (isDisabled ? "#22c55e" : "#ef4444") +
                    "; -fx-text-fill:white; -fx-font-size:10; -fx-padding:4 8; -fx-background-radius:4;");
                toggleBtn.setDisable(!hasCustom);
                toggleBtn.setOpacity(hasCustom ? 1.0 : 0.4);
                resetBtn.setOnAction(e -> openResetPasswordDialog(row[0], row[1], getTableView()));
                toggleBtn.setOnAction(e -> {
                    if (!hasCustom) return;
                    String newSt = isDisabled ? "Active" : "Disabled";
                    if (com.motorph.payroll.service.DashboardDataService.toggleAccountStatus(row[0], newSt)) {
                        row[5] = newSt;
                        getTableView().refresh();
                        showAlert("Account Updated", row[1] + "'s account is now " + newSt + ".");
                    } else {
                        showAlert("Error", "Could not update account status.");
                    }
                });
                setGraphic(box);
            }
        });
        table.getColumns().addAll(cId, cName, cDept, cAcct, cStatus, cCreated, cAct);

        Runnable loadData = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService.getAccountManagementData(
                statusFilter.getValue(), search.getText().trim());
            table.getItems().setAll(rows);
            if (rows.isEmpty()) table.setPlaceholder(new Label("No accounts found."));
        };
        loadData.run();
        filterBtn.setOnAction(e -> loadData.run());
        search.setOnAction(e -> loadData.run());

        HBox requestBar = new HBox();
        requestBar.setAlignment(Pos.CENTER_RIGHT);
        requestBar.setPadding(new Insets(8, 0, 0, 0));
        Button requestAccessBtn = new Button("Request Elevated Access");
        requestAccessBtn.setStyle("-fx-background-color:#dc2626; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 16; -fx-background-radius:6;");
        requestAccessBtn.setOnAction(e -> openSubmitAccessRequestDialog(loadData::run));
        requestBar.getChildren().add(requestAccessBtn);

        pane.getChildren().addAll(filterRow, table, requestBar);
        ScrollPane sp = new ScrollPane(pane);
        sp.setFitToWidth(true); sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }

    protected void openCreateAccountDialog(String[] empRow, Runnable onSuccess) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Create Account — " + empRow[1]);
        dialog.setWidth(480); dialog.setHeight(460);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label("Create System Account");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        title.setTextFill(Color.web("#0f172a"));

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(12); infoGrid.setVgap(8);
        infoGrid.setPadding(new Insets(12));
        infoGrid.setStyle("-fx-background-color:white; -fx-background-radius:8;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
        addItInfoRow(infoGrid, 0, "Employee ID:", empRow[0]);
        addItInfoRow(infoGrid, 1, "Name:",        empRow[1]);
        addItInfoRow(infoGrid, 2, "Department:",  empRow[2]);
        addItInfoRow(infoGrid, 3, "Position:",    empRow[3]);

        Label usernoteLabel = new Label("Login username: " + empRow[0] + "  (employee ID — cannot be changed)");
        usernoteLabel.setFont(Font.font("Segoe UI", 12));
        usernoteLabel.setStyle("-fx-font-style:italic;");
        usernoteLabel.setTextFill(Color.web("#64748b"));

        Label pwLbl = new Label("Initial Password:");
        pwLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField pwField = new PasswordField();
        pwField.setPromptText("Minimum 6 characters");

        Label confirmLbl = new Label("Confirm Password:");
        confirmLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Re-enter password");

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button createBtn = new Button("Create Account");
        createBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        createBtn.setOnAction(e -> {
            String pw = pwField.getText().trim(), confirm = confirmField.getText().trim();
            if (pw.length() < 6) { showAlert("Invalid Password", "Password must be at least 6 characters."); return; }
            if (!pw.equals(confirm)) { showAlert("Password Mismatch", "Passwords do not match."); return; }
            if (com.motorph.payroll.service.DashboardDataService.createUserAccount(
                    empRow[0], empRow[1], pw, currentUser.getFullName())) {
                dialog.close();
                onSuccess.run();
                showAlert("Account Created",
                    "System account created for " + empRow[1] + ".\n" +
                    "Username: " + empRow[0] + "\n" +
                    "Communicate the initial password to the employee securely.");
            } else {
                showAlert("Error", "Could not create account.");
            }
        });

        buttons.getChildren().addAll(createBtn, cancelBtn);
        layout.getChildren().addAll(title, infoGrid, usernoteLabel, pwLbl, pwField, confirmLbl, confirmField, buttons);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }

    protected void openResetPasswordDialog(String empId, String empName, TableView<String[]> table) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Reset Password — " + empName);
        dialog.setWidth(420); dialog.setHeight(300);

        VBox layout = new VBox(12);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label("Reset Password: " + empName);
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#0f172a"));

        Label pwLbl = new Label("New Password:");
        pwLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField pwField = new PasswordField();
        pwField.setPromptText("Minimum 6 characters");

        Label confirmLbl = new Label("Confirm Password:");
        confirmLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Re-enter new password");

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button resetBtn = new Button("Reset Password");
        resetBtn.setStyle("-fx-background-color:#f59e0b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        resetBtn.setOnAction(e -> {
            String pw = pwField.getText().trim(), confirm = confirmField.getText().trim();
            if (pw.length() < 6) { showAlert("Invalid Password", "Password must be at least 6 characters."); return; }
            if (!pw.equals(confirm)) { showAlert("Password Mismatch", "Passwords do not match."); return; }
            if (com.motorph.payroll.service.DashboardDataService.resetUserPassword(empId, pw, currentUser.getFullName())) {
                table.refresh(); dialog.close();
                showAlert("Password Reset", "Password for " + empName + " has been reset.");
            } else {
                showAlert("Not Found", "No custom account found. Provision one first via 'New Hire Account Setup'.");
            }
        });

        buttons.getChildren().addAll(resetBtn, cancelBtn);
        layout.getChildren().addAll(title, pwLbl, pwField, confirmLbl, confirmField, buttons);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }

    /**
     * Generic IT "Coming Soon" feature preview: shows overview and planned features.
     */
    protected VBox createItFeaturePreviewView(String moduleTitle, String description,
                                            String color, String[][] features) {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", moduleTitle, color);
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        Label badge = new Label("Coming Soon");
        badge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        badge.setTextFill(Color.web("#d97706"));
        badge.setPadding(new Insets(4, 14, 4, 14));
        badge.setStyle("-fx-background-color:#fef3c7; -fx-background-radius:20;" +
            "-fx-border-color:#fbbf24; -fx-border-width:1; -fx-border-radius:20;");
        HBox badgeRow = new HBox(badge);
        badgeRow.setAlignment(Pos.CENTER_LEFT);

        VBox descCard = new VBox(8);
        descCard.setPadding(new Insets(18));
        descCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:" + color + "50; -fx-border-width:1; -fx-border-radius:10;");
        Label descTitle = new Label("Module Overview");
        descTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        descTitle.setTextFill(Color.web(color));
        Label descLbl = new Label(description);
        descLbl.setFont(Font.font("Segoe UI", 13));
        descLbl.setTextFill(Color.web("#334155"));
        descLbl.setWrapText(true);
        descCard.getChildren().addAll(descTitle, descLbl);

        VBox featCard = new VBox(10);
        featCard.setPadding(new Insets(18));
        featCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");
        Label featTitle = new Label("Planned Features");
        featTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        featTitle.setTextFill(Color.web("#0f172a"));
        featCard.getChildren().add(featTitle);

        for (String[] feat : features) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.TOP_LEFT);
            row.setPadding(new Insets(10, 14, 10, 14));
            row.setStyle("-fx-background-color:#f8fafc; -fx-background-radius:8;" +
                "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:8;");
            Label dot = new Label("●");
            dot.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            dot.setTextFill(Color.web(color));
            VBox textBox = new VBox(3);
            Label fName = new Label(feat[0]);
            fName.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
            fName.setTextFill(Color.web("#0f172a"));
            Label fDesc = new Label(feat[1]);
            fDesc.setFont(Font.font("Segoe UI", 12));
            fDesc.setTextFill(Color.web("#64748b"));
            fDesc.setWrapText(true);
            textBox.getChildren().addAll(fName, fDesc);
            HBox.setHgrow(textBox, Priority.ALWAYS);
            row.getChildren().addAll(dot, textBox);
            featCard.getChildren().add(row);
        }

        layout.getChildren().addAll(header, badgeRow, descCard, featCard);
        return layout;
    }

    /** HR Employee Relations: grievances, disciplinary actions, recognition cases. */
    protected VBox createHREmployeeRelationsView() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Employee Relations", "#3b82f6");
        // back button wired by navigateTo() caller

        // ── Stat cards ────────────────────────────────────────────────────────
        Label openLbl      = new Label("—");
        Label discLbl      = new Label("—");
        Label recogLbl     = new Label("—");
        Label payDispLbl   = new Label("—");
        Label resolvedLbl  = new Label("—");
        for (Label l : new Label[]{openLbl, discLbl, recogLbl, payDispLbl, resolvedLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        HBox statsRow = new HBox(20,
            buildMaintStatCard("Open Grievances",      openLbl,     "#ef4444"),
            buildMaintStatCard("Disciplinary Actions", discLbl,     "#f59e0b"),
            buildMaintStatCard("Recognitions",         recogLbl,    "#22c55e"),
            buildMaintStatCard("Pay Disputes",         payDispLbl,  "#8b5cf6"),
            buildMaintStatCard("Resolved This Month",  resolvedLbl, "#3b82f6"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── Filter bar ────────────────────────────────────────────────────────
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("All Types","Grievance","Disciplinary","Recognition","General Concern","Pay Dispute");
        typeBox.setValue("All Types"); typeBox.setPrefWidth(170);

        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("All Statuses","Open","In Progress","Resolved","Closed");
        statusBox.setValue("All Statuses"); statusBox.setPrefWidth(150);

        TextField searchFld = new TextField();
        searchFld.setPromptText("Search by employee name or ID…"); searchFld.setPrefWidth(240);

        Button logBtn = new Button("+ Log New Case");
        logBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");

        Region fs = new Region(); HBox.setHgrow(fs, Priority.ALWAYS);
        HBox filterBar = new HBox(10, searchFld, typeBox, statusBox, fs, logBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        // ── Table ─────────────────────────────────────────────────────────────
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(420);
        table.setStyle("-fx-background-color:white; -fx-background-radius:10;");
        table.setPlaceholder(new Label("No cases found."));

        TableColumn<String[], String> cId      = new TableColumn<>("Case #");
        TableColumn<String[], String> cEmp     = new TableColumn<>("Employee");
        TableColumn<String[], String> cType    = new TableColumn<>("Type");
        TableColumn<String[], String> cSubj    = new TableColumn<>("Subject");
        TableColumn<String[], String> cSev     = new TableColumn<>("Severity");
        TableColumn<String[], String> cStatus  = new TableColumn<>("Status");
        TableColumn<String[], String> cDate    = new TableColumn<>("Logged Date");

        cId.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 ? d.getValue()[0] : ""));
        cEmp.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 ? d.getValue()[1] : ""));
        cType.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 ? d.getValue()[2] : ""));
        cSubj.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 3 ? d.getValue()[3] : ""));
        cSev.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 4 ? d.getValue()[4] : ""));
        cStatus.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 5 ? d.getValue()[5] : ""));
        cDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 6 ? d.getValue()[6] : ""));

        cType.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Grievance".equals(v) ? "#ef4444" : "Disciplinary".equals(v) ? "#f59e0b"
                    : "Recognition".equals(v) ? "#22c55e" : "#3b82f6";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold;");
            }
        });
        cStatus.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v) ? "#ef4444" : "In Progress".equals(v) ? "#f59e0b"
                    : ("Resolved".equals(v) || "Closed".equals(v)) ? "#22c55e" : "#94a3b8";
                setText(v); setStyle("-fx-text-fill:" + c + "; -fx-font-weight:bold;");
            }
        });
        table.getColumns().addAll(cId, cEmp, cType, cSubj, cSev, cStatus, cDate);

        javafx.collections.ObservableList<String[]> master =
            javafx.collections.FXCollections.observableArrayList();
        javafx.collections.transformation.FilteredList<String[]> filtered =
            new javafx.collections.transformation.FilteredList<>(master, p -> true);
        javafx.collections.transformation.SortedList<String[]> sorted =
            new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        Label countLbl = new Label("");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        Runnable applyFilter = () -> {
            String q    = searchFld.getText() == null ? "" : searchFld.getText().toLowerCase().trim();
            String type = typeBox.getValue();
            String stat = statusBox.getValue();
            filtered.setPredicate(r -> {
                boolean mq = q.isEmpty()
                    || (r.length > 1 && r[1] != null && r[1].toLowerCase().contains(q))
                    || (r.length > 0 && r[0] != null && r[0].toLowerCase().contains(q));
                boolean mt = "All Types".equals(type)    || (r.length > 2 && type.equals(r[2]));
                boolean ms = "All Statuses".equals(stat) || (r.length > 5 && stat.equals(r[5]));
                return mq && mt && ms;
            });
            countLbl.setText("Showing " + filtered.size() + " of " + master.size() + " cases");
        };
        searchFld.textProperty().addListener((o, ov, nv) -> applyFilter.run());
        typeBox.valueProperty().addListener((o, ov, nv) -> applyFilter.run());
        statusBox.valueProperty().addListener((o, ov, nv) -> applyFilter.run());

        // ── Data loader ───────────────────────────────────────────────────────
        Runnable[] reloadRef = {null};
        reloadRef[0] = () -> new Thread(() -> {
            ensureEmployeeRelationsTable();
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    // Load employee_relations cases
                    java.sql.ResultSet rs = c.createStatement().executeQuery(
                        "SELECT er.er_id, " +
                        "CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                        "er.er_type, er.subject, " +
                        "COALESCE(er.severity,'—') AS severity, " +
                        "er.status, " +
                        "DATE_FORMAT(er.logged_date,'%Y-%m-%d') AS logged_date, " +
                        "er.description, er.action_taken, er.emp_id " +
                        "FROM employee_relations er " +
                        "JOIN employee e ON er.emp_id = e.emp_id " +
                        "ORDER BY er.logged_date DESC, er.er_id DESC");
                    while (rs.next()) rows.add(new String[]{
                        String.valueOf(rs.getInt("er_id")),
                        rs.getString("emp_name"),
                        rs.getString("er_type"),
                        rs.getString("subject"),
                        rs.getString("severity"),
                        rs.getString("status"),
                        rs.getString("logged_date"),
                        rs.getString("description"),
                        rs.getString("action_taken"),
                        rs.getString("emp_id")
                    });
                    
                    // Load payslip_dispute cases
                    java.sql.ResultSet rs2 = c.createStatement().executeQuery(
                        "SELECT pd.dispute_id, " +
                        "CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                        "pd.payslip_no, pd.reason, pd.status, " +
                        "DATE_FORMAT(pd.submitted_at,'%Y-%m-%d') AS submitted_at, " +
                        "pd.attachments, pd.emp_id " +
                        "FROM payslip_dispute pd " +
                        "JOIN employee e ON pd.emp_id = e.emp_id " +
                        "ORDER BY pd.submitted_at DESC, pd.dispute_id DESC");
                    while (rs2.next()) rows.add(new String[]{
                        "PD-" + rs2.getInt("dispute_id"),
                        rs2.getString("emp_name"),
                        "Pay Dispute",
                        "Payslip: " + rs2.getString("payslip_no"),
                        "—",
                        rs2.getString("status"),
                        rs2.getString("submitted_at"),
                        rs2.getString("reason"),
                        rs2.getString("attachments"),
                        rs2.getString("emp_id")
                    });
                }
            } catch (Exception ex) {
                System.err.println("ER load error: " + ex.getMessage());
            }
            final java.util.List<String[]> fr = rows;
            Platform.runLater(() -> {
                master.setAll(fr);
                applyFilter.run();
                long open  = fr.stream().filter(r -> r.length > 5 && "Open".equals(r[5])).count();
                long disc  = fr.stream().filter(r -> r.length > 2 && "Disciplinary".equals(r[2])).count();
                long recog = fr.stream().filter(r -> r.length > 2 && "Recognition".equals(r[2])).count();
                long payDisp = fr.stream().filter(r -> r.length > 2 && "Pay Dispute".equals(r[2])).count();
                java.time.LocalDate now = java.time.LocalDate.now();
                String thisMonth = now.getYear() + "-" +
                    String.format("%02d", now.getMonthValue());
                long res = fr.stream().filter(r -> r.length > 6 && r[6] != null
                    && r[6].startsWith(thisMonth)
                    && ("Resolved".equals(r[5]) || "Closed".equals(r[5]))).count();
                openLbl.setText(String.valueOf(open));
                discLbl.setText(String.valueOf(disc));
                recogLbl.setText(String.valueOf(recog));
                payDispLbl.setText(String.valueOf(payDisp));
                resolvedLbl.setText(String.valueOf(res));
            });
        }, "er-loader").start();
        reloadRef[0].run();

        // ── View/Update on row double-click ───────────────────────────────────
        table.setOnMouseClicked(ev -> {
            if (ev.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null) {
                String[] row = table.getSelectionModel().getSelectedItem();
                if (row.length > 2 && "Pay Dispute".equals(row[2])) {
                    showPayDisputeDialog(row, reloadRef[0]);
                } else {
                    showERCaseDialog(row, false, reloadRef[0]);
                }
            }
        });

        // ── Log New Case ──────────────────────────────────────────────────────
        logBtn.setOnAction(e -> showERCaseDialog(null, true, reloadRef[0]));

        layout.getChildren().addAll(header, statsRow, filterBar, table, countLbl);
        return layout;
    }

    private void showERCaseDialog(String[] row, boolean isNew, Runnable reload) {
        boolean editable = isNew || !"Closed".equals(row[5]);
        Stage dlg = new Stage();
        dlg.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dlg.setTitle(isNew ? "Log New ER Case" : "ER Case #" + row[0]);
        dlg.setWidth(520); dlg.setHeight(560);

        VBox root = new VBox(10);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label(isNew ? "Log New Employee Relations Case"
            : "Case #" + row[0] + " — " + (row.length > 1 ? row[1] : ""));
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#1e293b"));

        // Employee ID
        TextField empIdFld = new TextField(isNew ? "" : (row.length > 9 ? row[9] : ""));
        empIdFld.setPromptText("Employee ID (e.g. EMP001)");
        empIdFld.setEditable(isNew);

        ComboBox<String> typeFld = new ComboBox<>();
        typeFld.getItems().addAll("Grievance","Disciplinary","Recognition","General Concern","Pay Dispute");
        typeFld.setValue(isNew ? "Grievance" : (row.length > 2 ? row[2] : "Grievance"));

        TextField subjFld = new TextField(isNew ? "" : (row.length > 3 ? row[3] : ""));
        subjFld.setPromptText("Subject / Title");

        ComboBox<String> sevFld = new ComboBox<>();
        sevFld.getItems().addAll("—","Low","Medium","High","Critical");
        String sevVal = isNew ? "Medium" : (row.length > 4 ? row[4] : "—");
        sevFld.setValue(sevVal != null ? sevVal : "—");

        ComboBox<String> statusFld = new ComboBox<>();
        statusFld.getItems().addAll("Open","In Progress","Resolved","Closed");
        statusFld.setValue(isNew ? "Open" : (row.length > 5 ? row[5] : "Open"));

        TextArea descFld = new TextArea(isNew ? "" : (row.length > 7 ? row[7] : ""));
        descFld.setPromptText("Description / Details of the case…");
        descFld.setPrefRowCount(3); descFld.setWrapText(true);

        TextArea actionFld = new TextArea(isNew ? "" : (row.length > 8 ? row[8] : ""));
        actionFld.setPromptText("Action taken / Resolution notes…");
        actionFld.setPrefRowCount(3); actionFld.setWrapText(true);

        for (javafx.scene.control.Control ctrl : new javafx.scene.control.Control[]{
                empIdFld, typeFld, subjFld, sevFld, statusFld, descFld, actionFld})
            ctrl.setMaxWidth(Double.MAX_VALUE);

        if (!editable) {
            for (javafx.scene.control.Control ctrl : new javafx.scene.control.Control[]{
                    typeFld, subjFld, sevFld, statusFld, descFld, actionFld})
                ctrl.setDisable(true);
        }

        Button saveBtn = new Button(isNew ? "Log Case" : "Save Changes");
        saveBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        cancelBtn.setOnAction(e -> dlg.close());

        if (!editable) saveBtn.setDisable(true);

        saveBtn.setOnAction(e -> {
            String empId   = empIdFld.getText().trim();
            String type    = typeFld.getValue();
            String subj    = subjFld.getText().trim();
            String sev     = sevFld.getValue();
            String status  = statusFld.getValue();
            String desc    = descFld.getText().trim();
            String action  = actionFld.getText().trim();
            if (empId.isEmpty() || subj.isEmpty()) {
                showAlert("Required Fields", "Employee ID and Subject are required.");
                return;
            }
            new Thread(() -> {
                try (java.sql.Connection c =
                        MySQLDatabaseConnection.getInstance().getNewConnection()) {
                    if (c != null) {
                        if (isNew) {
                            java.sql.PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO employee_relations " +
                                "(emp_id, er_type, subject, severity, status, description, " +
                                "action_taken, logged_by, logged_date) " +
                                "VALUES (?,?,?,?,?,?,?,?,CURDATE())");
                            ps.setString(1, empId);   ps.setString(2, type);
                            ps.setString(3, subj);    ps.setString(4, "—".equals(sev) ? null : sev);
                            ps.setString(5, status);  ps.setString(6, desc.isEmpty() ? null : desc);
                            ps.setString(7, action.isEmpty() ? null : action);
                            ps.setString(8, currentUser.getEmployeeId());
                            ps.executeUpdate();
                        } else {
                            java.sql.PreparedStatement ps = c.prepareStatement(
                                "UPDATE employee_relations SET er_type=?, subject=?, " +
                                "severity=?, status=?, description=?, action_taken=?, " +
                                "resolution_date=CASE WHEN ? IN ('Resolved','Closed') " +
                                "  THEN CURDATE() ELSE resolution_date END " +
                                "WHERE er_id=?");
                            ps.setString(1, type);   ps.setString(2, subj);
                            ps.setString(3, "—".equals(sev) ? null : sev);
                            ps.setString(4, status); ps.setString(5, desc.isEmpty() ? null : desc);
                            ps.setString(6, action.isEmpty() ? null : action);
                            ps.setString(7, status); ps.setString(8, row[0]);
                            ps.executeUpdate();
                        }
                    }
                } catch (Exception ex) {
                    System.err.println("ER save error: " + ex.getMessage());
                }
                Platform.runLater(() -> { dlg.close(); reload.run(); });
            }, "er-save").start();
        });

        HBox btnRow = new HBox(10, saveBtn, cancelBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title,
            new Label("Employee ID:"), empIdFld,
            new Label("Case Type:"), typeFld,
            new Label("Subject:"), subjFld,
            new Label("Severity:"), sevFld,
            new Label("Status:"), statusFld,
            new Label("Description:"), descFld,
            new Label("Action Taken / Resolution:"), actionFld,
            btnRow);

        ScrollPane sp = new ScrollPane(root);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f8fafc;");
        dlg.setScene(new javafx.scene.Scene(sp, 520, 560));
        dlg.showAndWait();
    }

    private void showPayDisputeDialog(String[] row, Runnable reload) {
        Stage dlg = new Stage();
        dlg.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dlg.setTitle("Pay Dispute #" + row[0]);
        dlg.setWidth(550); dlg.setHeight(480);

        VBox root = new VBox(10);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:#f8fafc;");

        Label title = new Label("Pay Dispute #" + row[0] + " — " + (row.length > 1 ? row[1] : ""));
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#1e293b"));

        // Case ID (read-only)
        TextField caseIdFld = new TextField(row[0]);
        caseIdFld.setEditable(false);
        caseIdFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Employee Name (read-only)
        TextField empNameFld = new TextField(row.length > 1 ? row[1] : "");
        empNameFld.setEditable(false);
        empNameFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Payslip Reference (read-only)
        TextField payslipFld = new TextField(row.length > 3 ? row[3] : "");
        payslipFld.setEditable(false);
        payslipFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Status (editable)
        ComboBox<String> statusFld = new ComboBox<>();
        statusFld.getItems().addAll("Pending","Under Review","Resolved","Rejected");
        statusFld.setValue(row.length > 5 ? row[5] : "Pending");

        // Reason (read-only)
        TextArea reasonFld = new TextArea(row.length > 7 ? row[7] : "");
        reasonFld.setEditable(false);
        reasonFld.setPromptText("Reason for dispute...");
        reasonFld.setPrefRowCount(3); reasonFld.setWrapText(true);
        reasonFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // Attachments (read-only)
        TextField attachFld = new TextField(row.length > 8 ? row[8] : "None");
        attachFld.setEditable(false);
        attachFld.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#64748b;");

        // HR Action/Resolution (editable)
        TextArea actionFld = new TextArea("");
        actionFld.setPromptText("HR action taken / resolution notes...");
        actionFld.setPrefRowCount(3); actionFld.setWrapText(true);

        for (javafx.scene.control.Control ctrl : new javafx.scene.control.Control[]{
                caseIdFld, empNameFld, payslipFld, statusFld, reasonFld, attachFld, actionFld})
            ctrl.setMaxWidth(Double.MAX_VALUE);

        Button saveBtn = new Button("Save Status Update");
        saveBtn.setStyle("-fx-background-color:#8b5cf6; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:8 24; -fx-background-radius:6; -fx-cursor:hand;");
        cancelBtn.setOnAction(e -> dlg.close());

        saveBtn.setOnAction(e -> {
            String status = statusFld.getValue();
            String action = actionFld.getText().trim();
            new Thread(() -> {
                try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
                    if (c != null) {
                        // Extract dispute_id from "PD-1" format
                        String disputeIdStr = row[0].replace("PD-", "");
                        int disputeId = Integer.parseInt(disputeIdStr);
                        java.sql.PreparedStatement ps = c.prepareStatement(
                            "UPDATE payslip_dispute SET status=?, resolution_notes=?, " +
                            "resolution_date=CASE WHEN ? IN ('Resolved','Rejected') " +
                            "  THEN CURDATE() ELSE resolution_date END " +
                            "WHERE dispute_id=?");
                        ps.setString(1, status);
                        ps.setString(2, action.isEmpty() ? null : action);
                        ps.setString(3, status);
                        ps.setInt(4, disputeId);
                        ps.executeUpdate();
                    }
                } catch (Exception ex) {
                    System.err.println("Pay dispute save error: " + ex.getMessage());
                }
                Platform.runLater(() -> { dlg.close(); reload.run(); });
            }, "pay-dispute-save").start();
        });

        HBox btnRow = new HBox(10, saveBtn, cancelBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title,
            new Label("Case ID:"), caseIdFld,
            new Label("Employee:"), empNameFld,
            new Label("Payslip:"), payslipFld,
            new Label("Status:"), statusFld,
            new Label("Reason:"), reasonFld,
            new Label("Attachments:"), attachFld,
            new Label("HR Action / Resolution:"), actionFld,
            btnRow);

        ScrollPane sp = new ScrollPane(root);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:#f8fafc;");
        dlg.setScene(new javafx.scene.Scene(sp, 550, 480));
        dlg.showAndWait();
    }

    private void ensureEmployeeRelationsTable() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            c.createStatement().execute(
                "CREATE TABLE IF NOT EXISTS employee_relations (" +
                "  er_id          INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id         VARCHAR(20) NOT NULL," +
                "  er_type        VARCHAR(30) NOT NULL," +
                "  subject        VARCHAR(255) NOT NULL," +
                "  severity       VARCHAR(20)," +
                "  status         VARCHAR(20) DEFAULT 'Open'," +
                "  description    TEXT," +
                "  action_taken   TEXT," +
                "  logged_by      VARCHAR(20)," +
                "  logged_date    DATE DEFAULT (CURDATE())," +
                "  resolution_date DATE," +
                "  updated_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ")");
        } catch (Exception ex) {
            System.err.println("ensureEmployeeRelationsTable error: " + ex.getMessage());
        }
    }

    /**
     * Admin Dashboard: full system access across all departments.
     * HR: Employee Management (full CRUD), Attendance, Leave.
     * Finance: Payroll Processing, Adjustments, Reports.
     * IT: Help Desk, Security & Accounts, System Maintenance.
     * Reports: Department Reports, Management Overview, Audit Trail.
     */
    protected VBox createAdminDashboard() {
        int[] _bs0 = com.motorph.payroll.service.DashboardDataService.getBatchedAdminStats();
        int totalEmp = _bs0[0], onLeaveToday = _bs0[1], openTickets = _bs0[2], deptCount = _bs0[3];

        VBox layout = new VBox(24);
        layout.setPadding(new Insets(30, 40, 30, 40));
        layout.setStyle("-fx-background-color:#f8fafc;");
        layout.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        layout.setFillWidth(true);

        HBox headerRow = new HBox(20);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        VBox greetBox = new VBox(7);
        int hr = LocalDateTime.now().getHour();
        String tod = hr < 12 ? "Good Morning" : hr < 17 ? "Good Afternoon" : "Good Evening";
        Label greetLbl = new Label(tod + ", " + currentUser.getFullName().split(" ")[0] + "!");
        greetLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        greetLbl.setTextFill(Color.web("#0f172a"));
        Label adminBadgeLbl = new Label("⚡  System Administrator  •  Full Access");
        adminBadgeLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        adminBadgeLbl.setTextFill(Color.web("#b91c1c"));
        adminBadgeLbl.setStyle("-fx-background-color:#fef2f2; -fx-padding:5 14; -fx-background-radius:20;" +
            "-fx-border-color:#fca5a5; -fx-border-width:1; -fx-border-radius:20;");
        greetBox.getChildren().addAll(greetLbl, adminBadgeLbl);

        Region hSpacer = new Region(); HBox.setHgrow(hSpacer, Priority.ALWAYS);

        HBox statsRow = new HBox(14);
        statsRow.setAlignment(Pos.CENTER_RIGHT);
        VBox sc1 = createMiniStatCard("Employees",     String.valueOf(totalEmp),    AppIcons.TEAM,       "#008080");
        VBox sc2 = createMiniStatCard("On Leave Today", String.valueOf(onLeaveToday), AppIcons.LEAVE,    "#f59e0b");
        VBox sc3 = createMiniStatCard("Open Tickets",  String.valueOf(openTickets), AppIcons.TARGET,     "#ef4444");
        VBox sc4 = createMiniStatCard("Departments",   String.valueOf(deptCount),   AppIcons.ANALYTICS,  "#8b5cf6");
        sc1.setCursor(javafx.scene.Cursor.HAND);
        sc1.setOnMouseClicked(e -> navigateAdminTo(createEmployeeManagementCardWithBack()));
        sc2.setCursor(javafx.scene.Cursor.HAND);
        sc2.setOnMouseClicked(e -> navigateAdminTo(createHRLeaveManagementView()));
        sc3.setCursor(javafx.scene.Cursor.HAND);
        sc3.setOnMouseClicked(e -> navigateAdminTo(createITHelpDeskView("Open")));
        sc4.setCursor(javafx.scene.Cursor.HAND);
        sc4.setOnMouseClicked(e -> navigateAdminTo(createManagementDepartmentReportsView()));
        statsRow.getChildren().addAll(sc1, sc2, sc3, sc4);
        try {
            javafx.scene.control.Label _eL = (javafx.scene.control.Label)((HBox)sc1.getChildren().get(0)).getChildren().get(1);
            javafx.scene.control.Label _lL = (javafx.scene.control.Label)((HBox)sc2.getChildren().get(0)).getChildren().get(1);
            javafx.scene.control.Label _tL = (javafx.scene.control.Label)((HBox)sc3.getChildren().get(0)).getChildren().get(1);
            javafx.scene.control.Label _dL = (javafx.scene.control.Label)((HBox)sc4.getChildren().get(0)).getChildren().get(1);
            javafx.animation.Timeline _at = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(30), _ev ->
                    new Thread(() -> {
                        int[] _bs=com.motorph.payroll.service.DashboardDataService.getBatchedAdminStats();
                        int _e=_bs[0], _l=_bs[1], _t=_bs[2], _d=_bs[3];
                        Platform.runLater(() -> {
                            _eL.setText(String.valueOf(_e)); _lL.setText(String.valueOf(_l));
                            _tL.setText(String.valueOf(_t)); _dL.setText(String.valueOf(_d));
                        });
                    }, "admin-stat-refresh").start()
                ));
            _at.setCycleCount(javafx.animation.Animation.INDEFINITE);
            _at.play();
            layout.sceneProperty().addListener((_ob,_ov,_nv) -> { if (_nv==null) _at.stop(); });
        } catch (Exception _ignored) { System.err.println("Ignored exception: " + _ignored.getMessage()); }

        headerRow.getChildren().addAll(greetBox, hSpacer, statsRow);

        HBox mainRow = new HBox(30);
        mainRow.setAlignment(Pos.TOP_LEFT);

        VBox sectionsCol = new VBox(20);
        HBox.setHgrow(sectionsCol, Priority.ALWAYS);

        sectionsCol.getChildren().addAll(
            createAdminSection("HR & People", "#008080", java.util.List.of(
                new ModuleCfg(AppIcons.TEAM,       "Employee Management",
                    "Add, edit, delete, and view employees",        "#008080",
                    () -> { addTransactionToHistory("Employee Management Accessed");
                            navigateAdminTo(createEmployeeManagementCardWithBack()); }),
                new ModuleCfg(AppIcons.ATTENDANCE, "Attendance Tracking",
                    "View and manage all employee attendance",        "#22c55e",
                    () -> { addTransactionToHistory("Attendance Tracking Accessed");
                            navigateAdminTo(createHRAttendanceTrackingView()); }),
                new ModuleCfg(AppIcons.LEAVE,      "Leave Management",
                    "Approve and manage all leave requests",          "#d97706",
                    () -> { addTransactionToHistory("Leave Management Accessed");
                            navigateAdminTo(createHRLeaveManagementView()); })
            )),
            createAdminSection("Finance & Payroll", "#3b82f6", java.util.List.of(
                new ModuleCfg(AppIcons.MONEY,     "Payroll Processing",
                    "Calculate and disburse employee salaries",       "#3b82f6",
                    () -> { addTransactionToHistory("Payroll Processing Accessed");
                            navigateAdminTo(createPayrollProcessingView()); }),
                new ModuleCfg(AppIcons.SETTINGS,  "Payroll Adjustments",
                    "Correct and adjust payroll records",             "#22c55e",
                    () -> { addTransactionToHistory("Payroll Adjustments Accessed");
                            navigateTo(createPayrollAdjustmentsView()); }),
                new ModuleCfg(AppIcons.DOCUMENT,  "Financial Reports",
                    "P&L, balance sheets, financial summaries",       "#8b5cf6",
                    () -> { addTransactionToHistory("Financial Reports Accessed");
                            navigateAdminTo(createFinancialReportsView()); })
            )),
            createAdminSection("IT & System", "#dc2626", java.util.List.of(
                new ModuleCfg(AppIcons.TARGET,    "IT Help Desk",
                    "Manage and resolve all support tickets",         "#3b82f6",
                    () -> { addTransactionToHistory("Help Desk Accessed");
                            navigateAdminTo(createITHelpDeskView(null)); }),
                new ModuleCfg(AppIcons.SECURITY,  "Security & Accounts",
                    "User accounts, credentials, and access control", "#dc2626",
                    () -> { addTransactionToHistory("Security Accessed");
                            navigateAdminTo(createITSecurityView()); }),
                new ModuleCfg(AppIcons.SETTINGS,  "System Maintenance",
                    "System updates, patches, and health checks",     "#d97706",
                    () -> { addTransactionToHistory("System Maintenance Accessed");
                            navigateAdminTo(createSystemMaintenanceView()); })
            )),
            createAdminSection("Reports & Analytics", "#8b5cf6", java.util.List.of(
                new ModuleCfg(AppIcons.ANALYTICS, "Department Reports",
                    "Headcount, attendance, leave & productivity",    "#8b5cf6",
                    () -> { addTransactionToHistory("Department Reports Accessed");
                            navigateAdminTo(createManagementDepartmentReportsView()); }),
                new ModuleCfg(AppIcons.TEAM,      "Employee Directory",
                    "Full directory — name, role, dept, salary",      "#008080",
                    () -> { addTransactionToHistory("Employee Directory Accessed");
                            navigateAdminTo(createUnifiedEmployeeDirectoryView("admin")); }),
                new ModuleCfg(AppIcons.DOCUMENT,  "Audit Trail",
                    "System-wide activity and change logs",           "#64748b",
                    () -> { addTransactionToHistory("Audit Trail Accessed");
                            navigateAdminTo(createAuditTrailView()); })
            ))
        );

        VBox activityPanel = createAdminActivityPanel();
        mainRow.getChildren().addAll(sectionsCol, activityPanel);
        HBox.setHgrow(activityPanel, Priority.NEVER);
        VBox.setVgrow(activityPanel, Priority.NEVER); // Constrain height to match content

        layout.getChildren().addAll(headerRow, mainRow);

        ScrollPane outerScroll = new ScrollPane(layout);
        outerScroll.setFitToWidth(true);
        outerScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        outerScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        outerScroll.setStyle("-fx-background-color:#f8fafc; -fx-background:#f8fafc;");
        outerScroll.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        VBox wrapper = new VBox(outerScroll);
        VBox.setVgrow(outerScroll, Priority.ALWAYS);
        wrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return wrapper;
    }

    /**
     * Full-height activity log panel for the Admin dashboard.
     * Reads ALL employees' actions from system_audit_log (DB-backed),
     * ordered most-recent-first. Auto-refreshes every 20 seconds.
     */
    protected VBox createAdminActivityPanel() {
        VBox panel = new VBox(0);
        panel.setPrefWidth(300);
        panel.setMaxWidth(300);
        panel.setMinWidth(300);
        panel.setMaxHeight(400); // Constrain height to align with stat cards area
        panel.setStyle(
            "-fx-background-color:white; -fx-background-radius:12;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:12;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.07),8,0,0,3);");

        HBox headerBar = new HBox(10);
        headerBar.setAlignment(Pos.CENTER_LEFT);
        headerBar.setPadding(new Insets(16, 18, 14, 18));
        headerBar.setStyle("-fx-background-color:#0f172a; -fx-background-radius:12 12 0 0;");
        Label titleLbl = new Label("Employee Activity Log");
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        titleLbl.setTextFill(Color.WHITE);
        Region hSp = new Region(); HBox.setHgrow(hSp, Priority.ALWAYS);
        Label countBadge = new Label("loading…");
        countBadge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        countBadge.setTextFill(Color.web("#0f172a"));
        countBadge.setStyle("-fx-background-color:#94a3b8; -fx-padding:2 8; -fx-background-radius:10;");
        headerBar.getChildren().addAll(titleLbl, hSp, countBadge);

        VBox itemsBox = new VBox(0);
        itemsBox.setFillWidth(true);

        DateTimeFormatter dbFmt   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter dispFmt = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm:ss a");

        // Background loader: queries DB, rebuilds itemsBox on FX thread
        Runnable loadRows = () -> new Thread(() -> {
            java.util.List<String[]> rows =
                com.motorph.payroll.service.DashboardDataService.getAuditLog(50);

            final java.util.List<String[]> finalRows = rows;
            Platform.runLater(() -> {
                itemsBox.getChildren().clear();
                if (finalRows.isEmpty()) {
                    Label empty = new Label("No activity recorded yet.");
                    empty.setFont(Font.font("Segoe UI", 12));
                    empty.setTextFill(Color.web("#94a3b8"));
                    empty.setPadding(new Insets(24, 16, 24, 16));
                    itemsBox.getChildren().add(empty);
                    countBadge.setText("0 entries");
                    return;
                }
                countBadge.setText(finalRows.size() + " entries");
                for (int i = 0; i < finalRows.size(); i++) {
                    String[] r = finalRows.get(i);
                    String empId   = r[0];
                    String empName = r[1];
                    String action  = r[2];
                    String tsDisplay;
                    try {
                        tsDisplay = LocalDateTime.parse(r[3], dbFmt).format(dispFmt);
                    } catch (Exception ex) { tsDisplay = r[3]; }

                    boolean even = (i % 2 == 0);
                    HBox row = new HBox(12);
                    row.setAlignment(Pos.TOP_LEFT);
                    row.setPadding(new Insets(10, 14, 10, 14));
                    row.setStyle("-fx-background-color:" + (even ? "#f8fafc" : "white") + ";");

                    StackPane dot = new StackPane();
                    dot.setMinSize(9, 9); dot.setMaxSize(9, 9);
                    dot.setStyle("-fx-background-color:" + getTransactionColor(action) + "; -fx-background-radius:5;");
                    VBox.setMargin(dot, new Insets(4, 0, 0, 0));

                    VBox txt = new VBox(3);
                    HBox.setHgrow(txt, Priority.ALWAYS);

                    Label whoLbl = new Label(empId + "  ·  " + empName);
                    whoLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
                    whoLbl.setTextFill(Color.web("#334155"));
                    whoLbl.setWrapText(true);
                    whoLbl.setMaxWidth(220);

                    Label actLbl = new Label(action);
                    actLbl.setFont(Font.font("Segoe UI", 12));
                    actLbl.setTextFill(Color.web("#1e293b"));
                    actLbl.setWrapText(true);
                    actLbl.setMaxWidth(220);

                    Label tsLbl = new Label(tsDisplay);
                    tsLbl.setFont(Font.font("Segoe UI", 10));
                    tsLbl.setTextFill(Color.web("#94a3b8"));

                    txt.getChildren().addAll(whoLbl, actLbl, tsLbl);
                    row.getChildren().addAll(dot, txt);
                    itemsBox.getChildren().add(row);

                    if (i < finalRows.size() - 1) {
                        Region div = new Region();
                        div.setPrefHeight(1);
                        div.setMaxWidth(Double.MAX_VALUE);
                        div.setStyle("-fx-background-color:#f1f5f9;");
                        itemsBox.getChildren().add(div);
                    }
                }
            });
        }, "audit-log-loader").start();

        loadRows.run();

        // Auto-refresh every 20 seconds
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(20),
                ev -> loadRows.run()));
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();

        // Stop timeline when panel leaves the scene (user navigated away)
        panel.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) timeline.stop();
            else timeline.play();
        });

        ScrollPane scroll = new ScrollPane(itemsBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background:transparent; -fx-background-color:transparent;");
        scroll.setMinHeight(200);
        scroll.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button refreshBtn = new Button("View All Logs");
        refreshBtn.setMaxWidth(Double.MAX_VALUE);
        refreshBtn.setStyle(
            "-fx-background-color:#f1f5f9; -fx-text-fill:#3b82f6; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;");
        refreshBtn.setOnMouseEntered(ev -> refreshBtn.setStyle(
            "-fx-background-color:#dbeafe; -fx-text-fill:#1d4ed8; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;"));
        refreshBtn.setOnMouseExited(ev -> refreshBtn.setStyle(
            "-fx-background-color:#f1f5f9; -fx-text-fill:#3b82f6; -fx-font-weight:bold;" +
            "-fx-padding:11 0; -fx-background-radius:0 0 12 12; -fx-cursor:hand;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1 0 0 0;"));
        refreshBtn.setOnAction(ev -> navigateTo(createAuditTrailView()));

        panel.getChildren().addAll(headerBar, scroll, refreshBtn);
        return panel;
    }

    /**
     * Full-page Audit Trail view: shows all system_audit_log entries with
     * live search/filter controls and a refresh button.
     * Called from the "Audit Trail" module card and the "View All Logs" button.
     */
    protected VBox createAuditTrailView() {
        VBox layout = new VBox(16);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");
        layout.setFillWidth(true);
        VBox.setVgrow(layout, Priority.ALWAYS);

        HBox header = createStandardHeader("Back to Dashboard", "Audit Trail — System Activity Log", "#64748b");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        java.util.List<String[]> allRows =
            com.motorph.payroll.service.DashboardDataService.getAuditLog(500);

        long todayCount = allRows.stream()
            .filter(r -> r[3] != null && r[3].startsWith(LocalDate.now().toString()))
            .count();
        long uniqueUsers = allRows.stream().map(r -> r[0]).distinct().count();

        VBox c1 = createSysMetricCard("Total Entries",    String.valueOf(allRows.size()), "#64748b");
        VBox c2 = createSysMetricCard("Unique Users",     String.valueOf(uniqueUsers),   "#3b82f6");
        VBox c3 = createSysMetricCard("Today's Activity", String.valueOf(todayCount),    "#22c55e");
        HBox.setHgrow(c1, Priority.ALWAYS);
        HBox.setHgrow(c2, Priority.ALWAYS);
        HBox.setHgrow(c3, Priority.ALWAYS);
        HBox statsRow = new HBox(16, c1, c2, c3);
        statsRow.setFillHeight(true);

        TextField searchField = new TextField();
        searchField.setPromptText("Search by employee ID, name, or action\u2026");
        searchField.setStyle("-fx-background-radius:6; -fx-border-color:#e2e8f0; -fx-border-radius:6; -fx-padding:8 12; -fx-font-size:13;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        DatePicker fromPicker = new DatePicker();
        fromPicker.setPromptText("From date");
        fromPicker.setPrefWidth(145);

        DatePicker toPicker = new DatePicker();
        toPicker.setPromptText("To date");
        toPicker.setPrefWidth(145);

        Button clearBtn = new Button("\u2715 Clear Filters");
        clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b; -fx-font-weight:bold;" +
            "-fx-padding:8 14; -fx-background-radius:6; -fx-cursor:hand;");
        clearBtn.setOnMouseEntered(ev -> clearBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:8 14; -fx-background-radius:6; -fx-cursor:hand;"));
        clearBtn.setOnMouseExited(ev -> clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b;" +
            "-fx-font-weight:bold; -fx-padding:8 14; -fx-background-radius:6; -fx-cursor:hand;"));

        HBox filterBar = new HBox(12, searchField, fromPicker, toPicker, clearBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(14, 18, 14, 18));
        filterBar.setStyle(
            "-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle(
            "-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-focus-color:transparent; -fx-faint-focus-color:transparent;");
        table.setPlaceholder(new Label("No audit log entries match the current filters."));
        VBox.setVgrow(table, Priority.ALWAYS);

        DateTimeFormatter dbFmt   = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter dispFmt = DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm:ss a");

        TableColumn<String[], String> tsCol = new TableColumn<>("Timestamp");
        tsCol.setMinWidth(200);
        tsCol.setCellValueFactory(d -> {
            try {
                return new javafx.beans.property.SimpleStringProperty(
                    LocalDateTime.parse(d.getValue()[3], dbFmt).format(dispFmt));
            } catch (Exception ex) {
                return new javafx.beans.property.SimpleStringProperty(
                    d.getValue().length > 3 ? d.getValue()[3] : "");
            }
        });

        TableColumn<String[], String> idCol = new TableColumn<>("Emp ID");
        idCol.setMinWidth(70); idCol.setMaxWidth(100);
        idCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 ? d.getValue()[0] : ""));

        TableColumn<String[], String> nameCol = new TableColumn<>("Employee Name");
        nameCol.setMinWidth(160);
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 ? d.getValue()[1] : ""));

        TableColumn<String[], String> actionCol = new TableColumn<>("Action / Event");
        actionCol.setMinWidth(250);
        actionCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 ? d.getValue()[2] : ""));
        actionCol.setCellFactory(col -> new javafx.scene.control.TableCell<String[], String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle("-fx-text-fill:" + getTransactionColor(item) + "; -fx-font-weight:bold;");
            }
        });

        table.getColumns().add(tsCol);
        table.getColumns().add(idCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(actionCol);

        // Industry-standard JavaFX filter pattern: FilteredList + SortedList
        // FilteredList holds a predicate that gates which rows the table sees.
        // SortedList wraps it so column-header sorting also works.
        javafx.collections.ObservableList<String[]> masterData =
            javafx.collections.FXCollections.observableArrayList(allRows);
        javafx.collections.transformation.FilteredList<String[]> filteredData =
            new javafx.collections.transformation.FilteredList<>(masterData, p -> true);
        javafx.collections.transformation.SortedList<String[]> sortedData =
            new javafx.collections.transformation.SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedData);

        Label countLbl = new Label("Showing " + allRows.size() + " of " + allRows.size() + " entries");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        // Single predicate-update method — the only place filtering logic lives.
        Runnable applyFilter = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
            LocalDate from = fromPicker.getValue();
            LocalDate to   = toPicker.getValue();
            if (q.isEmpty() && from == null && to == null) {
                filteredData.setPredicate(p -> true);
            } else {
                filteredData.setPredicate(r -> {
                    boolean matchText = q.isEmpty()
                        || (r.length > 0 && r[0] != null && r[0].toLowerCase().contains(q))
                        || (r.length > 1 && r[1] != null && r[1].toLowerCase().contains(q))
                        || (r.length > 2 && r[2] != null && r[2].toLowerCase().contains(q));
                    String dateStr = (r.length > 3 && r[3] != null && r[3].length() >= 10)
                        ? r[3].substring(0, 10) : "";
                    boolean matchFrom = from == null || (!dateStr.isEmpty() && dateStr.compareTo(from.toString()) >= 0);
                    boolean matchTo   = to   == null || (!dateStr.isEmpty() && dateStr.compareTo(to.toString())   <= 0);
                    return matchText && matchFrom && matchTo;
                });
            }
            countLbl.setText("Showing " + filteredData.size() + " of " + masterData.size() + " entries");
        };

        searchField.textProperty().addListener((obs, ov, nv) -> applyFilter.run());
        fromPicker.valueProperty().addListener((obs, ov, nv) -> applyFilter.run());
        toPicker.valueProperty().addListener((obs, ov, nv) -> applyFilter.run());

        // Clear: reset controls, then force predicate back to "show all".
        // The explicit setPredicate call is the key — it guarantees a clean state
        // regardless of what the individual property listeners did while we were
        // clearing the controls one by one.
        clearBtn.setOnAction(e -> {
            searchField.clear();
            fromPicker.setValue(null);
            toPicker.setValue(null);
            filteredData.setPredicate(p -> true);
            countLbl.setText("Showing " + masterData.size() + " of " + masterData.size() + " entries");
        });

        // Refresh: reload data from DB on a background thread, then update the
        // master list in place so the current filter/sort state is preserved.
        Button refreshBtn = new Button("\u27f3  Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6; -fx-cursor:hand;");
        refreshBtn.setOnMouseEntered(ev -> refreshBtn.setStyle("-fx-background-color:#475569; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 20; -fx-background-radius:6; -fx-cursor:hand;"));
        refreshBtn.setOnMouseExited(ev -> refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 20; -fx-background-radius:6; -fx-cursor:hand;"));
        refreshBtn.setOnAction(e -> {
            refreshBtn.setDisable(true);
            refreshBtn.setText("Loading\u2026");
            new Thread(() -> {
                java.util.List<String[]> fresh =
                    com.motorph.payroll.service.DashboardDataService.getAuditLog(500);
                Platform.runLater(() -> {
                    masterData.setAll(fresh);
                    applyFilter.run();
                    refreshBtn.setDisable(false);
                    refreshBtn.setText("\u27f3  Refresh");
                });
            }, "audit-log-refresh").start();
        });

        Region bSpacer = new Region();
        HBox.setHgrow(bSpacer, Priority.ALWAYS);
        HBox bottomBar = new HBox(12, countLbl, bSpacer, refreshBtn);
        bottomBar.setAlignment(Pos.CENTER_LEFT);

        layout.getChildren().addAll(header, statsRow, filterBar, table, bottomBar);
        return layout;
    }

    /** Admin System Maintenance: DB status, system health metrics and maintenance actions. */
    protected VBox createSystemMaintenanceView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "System Maintenance", "#d97706");
        Button smBackBtn = (Button) header.getChildren().get(0);
        smBackBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        // ── Async-loaded stat cards ──────────────────────────────────────────
        Label dbValLbl   = new Label("—");
        Label empValLbl  = new Label("—");
        Label logValLbl  = new Label("—");
        Label tickValLbl = new Label("—");
        for (Label l : new Label[]{dbValLbl, empValLbl, logValLbl, tickValLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));

        HBox statsRow = new HBox(20,
            buildMaintStatCard("Database Status",    dbValLbl,   "#22c55e"),
            buildMaintStatCard("Total Employees",    empValLbl,  "#3b82f6"),
            buildMaintStatCard("Audit Log Entries",  logValLbl,  "#d97706"),
            buildMaintStatCard("Open IT Tickets",    tickValLbl, "#ef4444"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── System info + DB info (side-by-side) ─────────────────────────────
        Runtime rt = Runtime.getRuntime();
        long usedMB = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long maxMB  = rt.maxMemory() / (1024 * 1024);
        VBox sysCard = buildMaintInfoCard("System Information", "#d97706", new String[][]{
            {"Application",      "MotorPH Payroll System v1.0.0"},
            {"Java Version",     System.getProperty("java.version")},
            {"Operating System", System.getProperty("os.name") + " " + System.getProperty("os.version")},
            {"Heap Memory",      usedMB + " MB used / " + maxMB + " MB max"},
            {"CPU Cores",        String.valueOf(rt.availableProcessors())}
        });
        VBox dbCard = buildMaintInfoCard("Database Information", "#3b82f6", new String[][]{
            {"Database Engine",  "MySQL"},
            {"Schema",           "payrollsystemdatabase_test"},
            {"Connection Mode",  "Per-operation (isolated connections)"},
            {"Schema Auto-init", "Enabled"},
            {"Snapshot Time",    LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm"))}
        });
        HBox infoRow = new HBox(20, sysCard, dbCard);
        infoRow.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(sysCard, Priority.ALWAYS);
        HBox.setHgrow(dbCard,  Priority.ALWAYS);

        // ── Maintenance actions ───────────────────────────────────────────────
        Label actTitle = new Label("Maintenance Actions");
        actTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        actTitle.setTextFill(Color.web("#0f172a"));

        // Action 1 — Test DB connection
        HBox testRow = buildMaintActionRow(
            "Test Database Connection",
            "Verify the application can reach the database server",
            "#3b82f6",
            ev -> {
                java.sql.Connection tc =
                    MySQLDatabaseConnection.getInstance().getNewConnection();
                boolean ok = tc != null;
                if (tc != null) try { tc.close(); } catch (Exception ignore) {}
                Alert a = new Alert(ok ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR);
                a.setTitle("Database Connection Test");
                a.setHeaderText(ok ? "Connection Successful" : "Connection Failed");
                a.setContentText(ok
                    ? "The database is reachable and responding normally."
                    : "Could not connect to the database. Verify db.properties and ensure MySQL is running.");
                a.showAndWait();
            });

        // Action 2 — Purge old audit logs
        HBox purgeRow = buildMaintActionRow(
            "Purge Audit Logs Older Than 90 Days",
            "Permanently removes stale system audit entries to reclaim space",
            "#ef4444",
            ev -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirm Purge");
                confirm.setHeaderText("Purge Old Audit Logs?");
                confirm.setContentText(
                    "All audit log entries older than 90 days will be permanently deleted.\n" +
                    "This action cannot be undone.");
                confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
                confirm.showAndWait().ifPresent(btn -> {
                    if (btn == ButtonType.OK) {
                        new Thread(() -> {
                            int deleted = 0;
                            try (java.sql.Connection c =
                                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                                if (c != null)
                                    deleted = c.createStatement().executeUpdate(
                                        "DELETE FROM system_audit_log " +
                                        "WHERE performed_at < DATE_SUB(NOW(), INTERVAL 90 DAY)");
                            } catch (Exception ex) {
                                System.err.println("Audit purge error: " + ex.getMessage());
                            }
                            final int d = deleted;
                            Platform.runLater(() -> {
                                Alert done = new Alert(Alert.AlertType.INFORMATION);
                                done.setTitle("Purge Complete");
                                done.setHeaderText("Audit Log Purge Complete");
                                done.setContentText(d + " old log " +
                                    (d == 1 ? "entry has" : "entries have") + " been removed.");
                                done.showAndWait();
                            });
                        }, "audit-purge").start();
                    }
                });
            });

        // Action 3 — Open audit trail
        HBox auditRow = buildMaintActionRow(
            "View Full Audit Trail",
            "Open the complete system-wide activity and change log",
            "#64748b",
            ev -> navigateTo(createAuditTrailView()));

        Region sep1 = new Region(); sep1.setPrefHeight(1);
        sep1.setMaxWidth(Double.MAX_VALUE); sep1.setStyle("-fx-background-color:#e2e8f0;");
        Region sep2 = new Region(); sep2.setPrefHeight(1);
        sep2.setMaxWidth(Double.MAX_VALUE); sep2.setStyle("-fx-background-color:#e2e8f0;");

        VBox actionsCard = new VBox(8);
        actionsCard.setPadding(new Insets(18));
        actionsCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");
        actionsCard.getChildren().addAll(actTitle, testRow, sep1, purgeRow, sep2, auditRow);

        // ── Background data loader ────────────────────────────────────────────
        new Thread(() -> {
            boolean isDbOk = false;
            try (java.sql.Connection tc =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                isDbOk = tc != null;
            } catch (Exception ignored) {}

            int empCount  = getActualEmployeeCount();
            int openTicks = getItTicketCounts()[0];
            int auditCount = 0;
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    java.sql.ResultSet rs =
                        c.createStatement().executeQuery("SELECT COUNT(*) FROM system_audit_log");
                    if (rs.next()) auditCount = rs.getInt(1);
                }
            } catch (Exception ignored) {}

            final boolean db  = isDbOk;
            final int emp     = empCount;
            final int audit   = auditCount;
            final int tickets = openTicks;
            Platform.runLater(() -> {
                dbValLbl.setText(db ? "Connected" : "Error");
                dbValLbl.setTextFill(Color.web(db ? "#22c55e" : "#ef4444"));
                empValLbl.setText(String.valueOf(emp));
                logValLbl.setText(String.valueOf(audit));
                tickValLbl.setText(String.valueOf(tickets));
            });
        }, "sys-maint-loader").start();

        layout.getChildren().addAll(header, statsRow, infoRow, actionsCard);
        return layout;
    }

    private VBox buildMaintStatCard(String title, Label valueLbl, String color) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16, 20, 16, 20));
        card.setMinWidth(160);
        card.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:" + color + "40; -fx-border-width:1.5; -fx-border-radius:10;");
        valueLbl.setTextFill(Color.web(color));
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", 12));
        titleLbl.setTextFill(Color.web("#64748b"));
        titleLbl.setWrapText(true);
        card.getChildren().addAll(valueLbl, titleLbl);
        return card;
    }

    private VBox buildMaintInfoCard(String heading, String color, String[][] rows) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#e2e8f0; -fx-border-width:1; -fx-border-radius:10;");
        Label h = new Label(heading);
        h.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        h.setTextFill(Color.web(color));
        card.getChildren().add(h);
        for (String[] r : rows) {
            HBox row = new HBox(10);
            row.setPadding(new Insets(6, 10, 6, 10));
            row.setStyle("-fx-background-color:#f8fafc; -fx-background-radius:6;");
            Label key = new Label(r[0] + ":");
            key.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
            key.setTextFill(Color.web("#475569"));
            key.setMinWidth(155);
            Label val = new Label(r[1]);
            val.setFont(Font.font("Segoe UI", 12));
            val.setTextFill(Color.web("#0f172a"));
            val.setWrapText(true);
            HBox.setHgrow(val, Priority.ALWAYS);
            row.getChildren().addAll(key, val);
            card.getChildren().add(row);
        }
        return card;
    }

    private HBox buildMaintActionRow(String title, String desc, String color,
                                     javafx.event.EventHandler<javafx.event.ActionEvent> action) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 4, 8, 4));
        VBox text = new VBox(3);
        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        t.setTextFill(Color.web("#0f172a"));
        Label d = new Label(desc);
        d.setFont(Font.font("Segoe UI", 12));
        d.setTextFill(Color.web("#64748b"));
        text.getChildren().addAll(t, d);
        HBox.setHgrow(text, Priority.ALWAYS);
        Button btn = new Button("Run");
        btn.setStyle("-fx-background-color:" + color + "; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;");
        btn.setOnMouseEntered(ev -> btn.setStyle("-fx-background-color:" + color +
            "cc; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;"));
        btn.setOnMouseExited(ev -> btn.setStyle("-fx-background-color:" + color +
            "; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:8 18; -fx-background-radius:6; -fx-cursor:hand;"));
        btn.setOnAction(action);
        row.getChildren().addAll(text, btn);
        return row;
    }

    /**
     * Builds a colored section block for the Admin dashboard.
     * Shows a pill-styled header row followed by an HBox of module cards.
     */
    protected VBox createAdminSection(String title, String color, java.util.List<ModuleCfg> modules) {
        VBox section = new VBox(12);

        HBox sectionHeader = new HBox(8);
        sectionHeader.setAlignment(Pos.CENTER_LEFT);
        Label dot = new Label("●");
        dot.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        dot.setTextFill(Color.web(color));
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLbl.setTextFill(Color.web("#0f172a"));
        Region sep = new Region();
        sep.setPrefHeight(1); sep.setMaxWidth(Double.MAX_VALUE);
        sep.setStyle("-fx-background-color:" + color + "30;");
        HBox.setHgrow(sep, Priority.ALWAYS);
        sectionHeader.getChildren().addAll(dot, titleLbl, sep);

        HBox cardsRow = new HBox(20);
        cardsRow.setAlignment(Pos.CENTER_LEFT);
        for (ModuleCfg cfg : modules) {
            VBox card = createModuleCard(cfg.icon, cfg.title, cfg.description, cfg.color);
            final Runnable action = cfg.onClick;
            card.setOnMouseClicked(e -> action.run());
            cardsRow.getChildren().add(card);
        }

        section.getChildren().addAll(sectionHeader, cardsRow);
        return section;
    }

    /**
     * Navigate to a sub-view from the Admin Dashboard, patching its back
     * button to return to the Admin Dashboard.
     */
    /** @deprecated Use navigateTo(VBox): delegates to unified polymorphic navigator. */
    protected void navigateAdminTo(VBox view) {
        navigateTo(view);
    }

    /** Returns total number of departments from the department table. */
    protected int getDepartmentCount() {
        return DashboardDataService.getDepartmentCount();
    }

    /**
     * Create Management Dashboard for Managers, Directors, Team Leads, and Supervisors.
     * Focuses on team/department oversight: attendance, leave approvals, performance.
     */
    protected VBox createManagementDashboard() {
        int teamSize       = getActualEmployeeCount();
        int pendingLeaves  = getPendingLeaveCount();
        int onLeaveToday   = getEmployeesOnLeaveToday();

        java.util.List<StatCardCfg> stats = java.util.List.of(
            new StatCardCfg("Team Members",      String.valueOf(teamSize),      AppIcons.TEAM,     "#008080",
                () -> navigateMgmtView(createHRAttendanceTrackingView()),
                () -> String.valueOf(getActualEmployeeCount())),
            new StatCardCfg("Pending Approvals", String.valueOf(pendingLeaves), AppIcons.APPROVAL, "#f59e0b",
                () -> navigateMgmtView(createHRLeaveManagementView()),
                () -> String.valueOf(getPendingLeaveCount())),
            new StatCardCfg("On Leave Today",    String.valueOf(onLeaveToday),  AppIcons.LEAVE,    "#ef4444",
                () -> navigateMgmtView(createHRLeaveManagementView()),
                () -> String.valueOf(getEmployeesOnLeaveToday()))
        );

        java.util.List<ModuleCfg> modules = java.util.List.of(
            new ModuleCfg(AppIcons.ATTENDANCE, "Team Attendance",
                "Daily attendance & time records",       "#008080",
                () -> { addTransactionToHistory("Team Attendance Accessed");
                        navigateMgmtView(createHRAttendanceTrackingView()); }),
            new ModuleCfg(AppIcons.APPROVAL,   "Leave Approvals",
                "Review & approve leave requests",       "#f59e0b",
                () -> { addTransactionToHistory("Leave Approvals Accessed");
                        navigateMgmtView(createHRLeaveManagementView()); }),
            new ModuleCfg(AppIcons.TEAM,       "Employee Directory",
                "View employee records (read-only)",     "#3b82f6",
                () -> { addTransactionToHistory("Employee Directory Accessed");
                        navigateInCurrentTab(createUnifiedEmployeeDirectoryView("management")); }),
            new ModuleCfg(AppIcons.ANALYTICS,  "Department Reports",
                "Headcount, attendance & leave reports", "#8b5cf6",
                () -> { addTransactionToHistory("Department Reports Accessed");
                        navigateMgmtView(createManagementDepartmentReportsView()); }),
            new ModuleCfg(AppIcons.TARGET,     "Performance Review",
                "Team goals and appraisal tracking",    "#22c55e",
                () -> { addTransactionToHistory("Performance Review Accessed");
                        navigateMgmtView(createPerformanceReviewView()); }),
            new ModuleCfg(AppIcons.HELP,       "Help & Support",
                "Access help and submit IT tickets",    "#64748b",
                () -> { addTransactionToHistory("Help Accessed");
                        navigateInCurrentTab(createManagementHelpView()); })
        );

        return createRoleCardDashboard("Team & Department Oversight", stats, modules);
    }

    /**
     * Navigate to a sub-view from the Management Dashboard, patching its back
     * button to return to the Management Dashboard instead of the HR Dashboard.
     */
    /** @deprecated Use navigateTo(VBox) instead. */
    protected void navigateMgmtView(VBox view) {
        navigateTo(view);
    }

    /** Management: Performance Review — team appraisals per quarter. */
    protected VBox createPerformanceReviewView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Performance Review", "#22c55e");

        // ── Stat cards ────────────────────────────────────────────────────────
        Label reviewedLbl  = new Label("—");
        Label pendingLbl   = new Label("—");
        Label totalLbl     = new Label("—");
        Label excellentLbl = new Label("—");
        for (Label l : new Label[]{reviewedLbl, pendingLbl, totalLbl, excellentLbl})
            l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        HBox statsRow = new HBox(20,
            buildMaintStatCard("Reviewed This Period", reviewedLbl,  "#22c55e"),
            buildMaintStatCard("Pending Reviews",      pendingLbl,   "#f59e0b"),
            buildMaintStatCard("Total Employees",      totalLbl,     "#3b82f6"),
            buildMaintStatCard("Excellent Ratings",    excellentLbl, "#8b5cf6"));
        statsRow.setAlignment(Pos.CENTER_LEFT);

        // ── Period selector ───────────────────────────────────────────────────
        java.time.LocalDate today = java.time.LocalDate.now();
        int yr  = today.getYear();
        int qtr = (today.getMonthValue() - 1) / 3 + 1;
        java.util.List<String> periodOpts = new java.util.ArrayList<>();
        for (int y = yr - 1; y <= yr + 1; y++)
            for (int q = 1; q <= 4; q++)
                periodOpts.add("Q" + q + " " + y);
        ComboBox<String> periodBox = new ComboBox<>();
        periodBox.getItems().addAll(periodOpts);
        periodBox.setValue("Q" + qtr + " " + yr);
        periodBox.setPrefWidth(120);

        TextField searchFld = new TextField();
        searchFld.setPromptText("Search by name or ID...");
        searchFld.setPrefWidth(220);

        ComboBox<String> deptBox = new ComboBox<>();
        deptBox.getItems().add("All Departments");
        deptBox.setValue("All Departments");
        deptBox.setPrefWidth(180);

        // ── Table ─────────────────────────────────────────────────────────────
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(420);
        table.setStyle("-fx-background-color:white; -fx-background-radius:10;");
        table.setPlaceholder(new Label("No employees found."));

        TableColumn<String[], String> idCol     = new TableColumn<>("ID");
        TableColumn<String[], String> nameCol   = new TableColumn<>("Employee Name");
        TableColumn<String[], String> posCol    = new TableColumn<>("Position");
        TableColumn<String[], String> deptCol   = new TableColumn<>("Department");
        TableColumn<String[], String> ratingCol = new TableColumn<>("Rating");
        TableColumn<String[], String> statusCol = new TableColumn<>("Status");
        idCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 0 && d.getValue()[0] != null ? d.getValue()[0] : ""));
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 1 && d.getValue()[1] != null ? d.getValue()[1] : ""));
        posCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 2 && d.getValue()[2] != null ? d.getValue()[2] : ""));
        deptCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 3 && d.getValue()[3] != null ? d.getValue()[3] : ""));
        ratingCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 4 && d.getValue()[4] != null ? d.getValue()[4] : "—"));
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
            d.getValue().length > 5 && d.getValue()[5] != null ? d.getValue()[5] : "Pending"));
        statusCol.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                setText(v);
                setStyle("Reviewed".equals(v)
                    ? "-fx-text-fill:#22c55e; -fx-font-weight:bold;"
                    : "-fx-text-fill:#f59e0b; -fx-font-weight:bold;");
            }
        });
        table.getColumns().addAll(idCol, nameCol, posCol, deptCol, ratingCol, statusCol);

        javafx.collections.ObservableList<String[]> masterData =
            javafx.collections.FXCollections.observableArrayList();
        javafx.collections.transformation.FilteredList<String[]> filtered =
            new javafx.collections.transformation.FilteredList<>(masterData, p -> true);
        javafx.collections.transformation.SortedList<String[]> sorted =
            new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        Label countLbl = new Label("0 employees");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        Runnable applyFilter = () -> {
            String q    = searchFld.getText() == null ? "" : searchFld.getText().toLowerCase().trim();
            String dept = deptBox.getValue();
            boolean allDepts = dept == null || "All Departments".equals(dept);
            filtered.setPredicate(r -> {
                boolean matchSearch = q.isEmpty()
                    || (r.length > 0 && r[0] != null && r[0].toLowerCase().contains(q))
                    || (r.length > 1 && r[1] != null && r[1].toLowerCase().contains(q));
                boolean matchDept = allDepts
                    || (r.length > 3 && r[3] != null && r[3].equals(dept));
                return matchSearch && matchDept;
            });
            countLbl.setText("Showing " + filtered.size() + " of " + masterData.size() + " employees");
        };
        searchFld.textProperty().addListener((obs, ov, nv) -> applyFilter.run());
        deptBox.valueProperty().addListener((obs, ov, nv) -> applyFilter.run());

        // ── Data loader ───────────────────────────────────────────────────────
        Runnable[] reloadRef = {null};
        reloadRef[0] = () -> {
            String period = periodBox.getValue();
            if (period == null) return;
            new Thread(() -> {
                ensurePerformanceReviewsTable();
                java.util.List<String[]> rows = new java.util.ArrayList<>();
                try (java.sql.Connection c =
                        MySQLDatabaseConnection.getInstance().getNewConnection()) {
                    if (c != null) {
                        java.sql.PreparedStatement ps = c.prepareStatement(
                            "SELECT e.emp_id, " +
                            "CONCAT(e.first_name,' ',e.last_name) AS emp_name, " +
                            "COALESCE(jp.position_name,'') AS pos, " +
                            "COALESCE(d.department_name,'') AS dept, " +
                            "COALESCE(pr.overall_rating,'—') AS rating, " +
                            "CASE WHEN pr.review_id IS NOT NULL " +
                            "  THEN 'Reviewed' ELSE 'Pending' END AS status " +
                            "FROM employee e " +
                            "LEFT JOIN job_position jp ON e.position_id = jp.position_id " +
                            "LEFT JOIN department d ON e.department_id = d.department_id " +
                            "LEFT JOIN performance_reviews pr " +
                            "  ON e.emp_id = pr.emp_id AND pr.review_period = ? " +
                            "ORDER BY e.last_name");
                        ps.setString(1, period);
                        java.sql.ResultSet rs = ps.executeQuery();
                        while (rs.next()) rows.add(new String[]{
                            rs.getString("emp_id"), rs.getString("emp_name"),
                            rs.getString("pos"),    rs.getString("dept"),
                            rs.getString("rating"), rs.getString("status")
                        });
                    }
                } catch (Exception ex) {
                    System.err.println("Error loading performance reviews: " + ex.getMessage());
                }
                final java.util.List<String[]> finalRows = rows;
                Platform.runLater(() -> {
                    masterData.setAll(finalRows);
                    applyFilter.run();
                    long rev = finalRows.stream()
                        .filter(r -> r.length > 5 && "Reviewed".equals(r[5])).count();
                    long exc = finalRows.stream()
                        .filter(r -> r.length > 4 && "Excellent".equals(r[4])).count();
                    reviewedLbl.setText(String.valueOf(rev));
                    pendingLbl.setText(String.valueOf(finalRows.size() - rev));
                    totalLbl.setText(String.valueOf(finalRows.size()));
                    excellentLbl.setText(String.valueOf(exc));
                });
            }, "perf-review-loader").start();
        };
        periodBox.valueProperty().addListener((obs, ov, nv) -> reloadRef[0].run());

        // ── Load departments + auto-select the reviewer's own department ──────
        new Thread(() -> {
            java.util.List<String> depts = new java.util.ArrayList<>();
            depts.add("All Departments");
            String userDept = null;
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    java.sql.ResultSet rd = c.createStatement().executeQuery(
                        "SELECT department_name FROM department ORDER BY department_name");
                    while (rd.next()) depts.add(rd.getString(1));
                    java.sql.PreparedStatement ps = c.prepareStatement(
                        "SELECT d.department_name FROM employee e " +
                        "JOIN department d ON e.department_id = d.department_id " +
                        "WHERE e.emp_id = ?");
                    ps.setString(1, currentUser.getEmployeeId());
                    java.sql.ResultSet ru = ps.executeQuery();
                    if (ru.next()) userDept = ru.getString(1);
                }
            } catch (Exception ignored) {}
            final java.util.List<String> finalDepts = depts;
            final String finalUserDept = userDept;
            Platform.runLater(() -> {
                deptBox.getItems().setAll(finalDepts);
                deptBox.setValue(finalUserDept != null && finalDepts.contains(finalUserDept)
                    ? finalUserDept : "All Departments");
            });
        }, "dept-loader").start();

        // ── Write / Edit Review button ─────────────────────────────────────────
        Button writeBtn = new Button("\u270e  Write / Edit Review");
        writeBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;");
        writeBtn.setOnMouseEntered(ev -> writeBtn.setStyle(
            "-fx-background-color:#16a34a; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;"));
        writeBtn.setOnMouseExited(ev -> writeBtn.setStyle(
            "-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;"));
        writeBtn.setOnAction(ev -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                showAlert("Select Employee",
                    "Please click an employee row in the table first.");
                return;
            }
            boolean isEdit = sel.length > 5 && "Reviewed".equals(sel[5]);
            showPerformanceReviewDialog(sel[0], sel[1],
                periodBox.getValue(), isEdit, reloadRef[0]);
        });

        Label pLbl = new Label("Period:");
        pLbl.setFont(Font.font("Segoe UI", 13));
        pLbl.setTextFill(Color.web("#334155"));
        Label dLbl = new Label("Department:");
        dLbl.setFont(Font.font("Segoe UI", 13));
        dLbl.setTextFill(Color.web("#334155"));
        Region fSpacer = new Region();
        HBox.setHgrow(fSpacer, Priority.ALWAYS);
        HBox filterBar = new HBox(12, searchFld, fSpacer, dLbl, deptBox, pLbl, periodBox, writeBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        layout.getChildren().addAll(header, statsRow, filterBar, table, countLbl);
        reloadRef[0].run();
        return layout;
    }

    private void ensurePerformanceReviewsTable() {
        try (java.sql.Connection c = MySQLDatabaseConnection.getInstance().getNewConnection()) {
            if (c == null) return;
            c.createStatement().executeUpdate(
                "CREATE TABLE IF NOT EXISTS performance_reviews (" +
                "  review_id          INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id             VARCHAR(20) NOT NULL," +
                "  reviewer_id        VARCHAR(20)," +
                "  review_period      VARCHAR(20)," +
                "  overall_rating     VARCHAR(30)," +
                "  attendance_score   INT DEFAULT 0," +
                "  productivity_score INT DEFAULT 0," +
                "  teamwork_score     INT DEFAULT 0," +
                "  comments           TEXT," +
                "  goals              TEXT," +
                "  review_status      VARCHAR(20) DEFAULT 'Submitted'," +
                "  reviewed_at        DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uq_emp_period (emp_id, review_period)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        } catch (Exception ignored) {}
    }

    private void showPerformanceReviewDialog(String empId, String empName,
                                              String period, boolean isEdit,
                                              Runnable reload) {
        ComboBox<String> ratingBox = new ComboBox<>();
        ratingBox.getItems().addAll("Excellent", "Good", "Satisfactory",
            "Needs Improvement", "Unsatisfactory");
        ratingBox.setPromptText("Select rating");
        ratingBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Integer> attBox  = new ComboBox<>();
        ComboBox<Integer> prodBox = new ComboBox<>();
        ComboBox<Integer> teamBox = new ComboBox<>();
        attBox.getItems().addAll(1, 2, 3, 4, 5);  attBox.setMaxWidth(Double.MAX_VALUE);
        prodBox.getItems().addAll(1, 2, 3, 4, 5); prodBox.setMaxWidth(Double.MAX_VALUE);
        teamBox.getItems().addAll(1, 2, 3, 4, 5); teamBox.setMaxWidth(Double.MAX_VALUE);

        TextArea commentArea = new TextArea();
        commentArea.setPromptText("Performance observations and comments...");
        commentArea.setPrefRowCount(3); commentArea.setWrapText(true);
        TextArea goalsArea = new TextArea();
        goalsArea.setPromptText("Goals and expectations for next period...");
        goalsArea.setPrefRowCount(3); goalsArea.setWrapText(true);

        if (isEdit) {
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    java.sql.PreparedStatement ps = c.prepareStatement(
                        "SELECT overall_rating, attendance_score, productivity_score, " +
                        "teamwork_score, comments, goals " +
                        "FROM performance_reviews WHERE emp_id=? AND review_period=?");
                    ps.setString(1, empId); ps.setString(2, period);
                    java.sql.ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        ratingBox.setValue(rs.getString("overall_rating"));
                        int a = rs.getInt("attendance_score");
                        int p = rs.getInt("productivity_score");
                        int t = rs.getInt("teamwork_score");
                        if (a > 0) attBox.setValue(a);
                        if (p > 0) prodBox.setValue(p);
                        if (t > 0) teamBox.setValue(t);
                        String cm = rs.getString("comments");
                        String gl = rs.getString("goals");
                        if (cm != null) commentArea.setText(cm);
                        if (gl != null) goalsArea.setText(gl);
                    }
                }
            } catch (Exception ignored) {}
        }

        GridPane form = new GridPane();
        form.setHgap(14); form.setVgap(10);
        String[] fLabels = {"Overall Rating *", "Attendance (1–5)",
            "Productivity (1–5)", "Teamwork (1–5)", "Comments", "Goals"};
        javafx.scene.Node[] fFields = {ratingBox, attBox, prodBox, teamBox,
            commentArea, goalsArea};
        for (int i = 0; i < fLabels.length; i++) {
            Label lbl = new Label(fLabels[i]);
            lbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
            lbl.setTextFill(Color.web("#475569"));
            form.add(lbl, 0, i);
            form.add(fFields[i], 1, i);
            GridPane.setHgrow(fFields[i], Priority.ALWAYS);
        }
        javafx.scene.layout.ColumnConstraints labelCol =
            new javafx.scene.layout.ColumnConstraints(130);
        javafx.scene.layout.ColumnConstraints fieldCol =
            new javafx.scene.layout.ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labelCol, fieldCol);

        Button submitBtn = new Button(isEdit ? "Update Review" : "Submit Review");
        submitBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white;" +
            "-fx-font-weight:bold; -fx-padding:9 22; -fx-background-radius:6; -fx-cursor:hand;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color:#e2e8f0; -fx-text-fill:#334155;" +
            "-fx-font-weight:bold; -fx-padding:9 18; -fx-background-radius:6; -fx-cursor:hand;");

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle((isEdit ? "Edit" : "New") +
            " Review \u2014 " + empName + "  (" + period + ")");
        dialog.setResizable(false);
        cancelBtn.setOnAction(e -> dialog.close());
        submitBtn.setOnAction(e -> {
            if (ratingBox.getValue() == null) {
                showAlert("Required", "Please select an overall rating.");
                return;
            }
            final String rating  = ratingBox.getValue();
            final int    att     = attBox.getValue()  != null ? attBox.getValue()  : 0;
            final int    prod    = prodBox.getValue() != null ? prodBox.getValue() : 0;
            final int    team    = teamBox.getValue() != null ? teamBox.getValue() : 0;
            final String comment = commentArea.getText();
            final String goals   = goalsArea.getText();
            new Thread(() -> {
                try (java.sql.Connection c =
                        MySQLDatabaseConnection.getInstance().getNewConnection()) {
                    if (c != null) {
                        String sql = isEdit
                            ? "UPDATE performance_reviews SET overall_rating=?," +
                              " attendance_score=?, productivity_score=?, teamwork_score=?," +
                              " comments=?, goals=?, reviewer_id=?, reviewed_at=NOW()" +
                              " WHERE emp_id=? AND review_period=?"
                            : "INSERT INTO performance_reviews" +
                              " (overall_rating, attendance_score, productivity_score," +
                              "  teamwork_score, comments, goals, reviewer_id, emp_id," +
                              "  review_period) VALUES (?,?,?,?,?,?,?,?,?)";
                        java.sql.PreparedStatement ps = c.prepareStatement(sql);
                        ps.setString(1, rating);
                        ps.setInt(2, att); ps.setInt(3, prod); ps.setInt(4, team);
                        ps.setString(5, comment); ps.setString(6, goals);
                        ps.setString(7, currentUser.getEmployeeId());
                        ps.setString(8, empId); ps.setString(9, period);
                        ps.executeUpdate();
                    }
                } catch (Exception ex) {
                    System.err.println("Error saving review: " + ex.getMessage());
                }
                Platform.runLater(() -> { dialog.close(); reload.run(); });
            }, "review-save").start();
        });

        Region btnSpacer = new Region(); HBox.setHgrow(btnSpacer, Priority.ALWAYS);
        HBox btnRow = new HBox(10, btnSpacer, cancelBtn, submitBtn);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        Label dlgTitle = new Label((isEdit ? "Edit" : "New") + " Performance Review");
        dlgTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        dlgTitle.setTextFill(Color.web("#22c55e"));
        Label empInfo = new Label(
            "Employee: " + empName + "  (ID: " + empId + ")   \u2022   Period: " + period);
        empInfo.setFont(Font.font("Segoe UI", 12));
        empInfo.setTextFill(Color.web("#64748b"));

        VBox root = new VBox(14, dlgTitle, empInfo, form, btnRow);
        root.setPadding(new Insets(24, 28, 24, 28));
        root.setStyle("-fx-background-color:#f8fafc;");
        root.setPrefWidth(500);
        dialog.setScene(new Scene(root));
        dialog.showAndWait();
    }

    /** Returns count of employees who have clocked in today (attendance_record.date = CURDATE()). */
    protected int getEmployeesPresentToday() {
        return DashboardDataService.getEmployeesPresentToday();
    }

    /** Returns count of employees who clocked in late today (late_minutes > 0). */
    protected int getEmployeesLateToday() {
        return DashboardDataService.getEmployeesLateToday();
    }

    /** Returns count of leave requests with status = 'Pending' from the DB. */
    protected int getPendingLeaveCount() {
        return DashboardDataService.getPendingLeaveCount();
    }

    /**
     * Create the main stakeholder dashboard with department cards
     */
    protected VBox createStakeholderDashboard() {
        VBox dashboard = new VBox(25);
        dashboard.setPadding(new Insets(30, 40, 30, 40));
        dashboard.setStyle("-fx-background-color: #f8fafc;");
        dashboard.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        dashboard.setFillWidth(true);

        VBox header = new VBox(8);
        Label titleLabel = new Label("MotorPH Stakeholder Dashboard");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        titleLabel.setTextFill(Color.web("#0f172a"));
        Label subtitleLabel = new Label("Select a department to access management modules");
        subtitleLabel.setFont(Font.font("Segoe UI", 14));
        subtitleLabel.setTextFill(Color.web("#64748b"));
        header.getChildren().addAll(titleLabel, subtitleLabel);

        HBox statsRow = new HBox(15);
        statsRow.setAlignment(Pos.CENTER_LEFT);
        statsRow.getChildren().addAll(
            createQuickStat("Total Employees", "50", "#008080"),
            createQuickStat("Departments", "5", "#3b82f6"),
            createQuickStat("Active Modules", "24", "#22c55e")
        );

        // Department cards grid - 3 columns
        GridPane cardGrid = new GridPane();
        cardGrid.setHgap(20);
        cardGrid.setVgap(20);
        cardGrid.setPadding(new Insets(10, 0, 10, 0));

        StakeholderCard[] cards = {
            new StakeholderCard(AppIcons.TEAM, "HR Department", "Human Resources",
                "Manage employee records, attendance, leave, and performance evaluations",
                Color.rgb(0, 128, 128), "HR"),
            new StakeholderCard(AppIcons.MONEY, "Finance Department", "Financial Management",
                "Oversee payroll processing, tax calculations, budgets, and financial reports",
                Color.rgb(59, 130, 246), "FINANCE"),
            new StakeholderCard(AppIcons.PROFILE, "Employee Portal", "Self-Service",
                "Access payslips, manage attendance, request leave, and view benefits",
                Color.rgb(34, 197, 94), "EMPLOYEES"),
            new StakeholderCard(AppIcons.SECURITY, "IT Department", "System Administration",
                "Manage system security, integrations, database, and technical support",
                Color.rgb(139, 92, 246), "IT"),
            new StakeholderCard(AppIcons.ANALYTICS, "Executive Dashboard", "Leadership View",
                "High-level business analytics, KPIs, and strategic decision support",
                Color.rgb(234, 179, 8), "EXECUTIVE")
        };

        // Add cards to grid (2 rows, 3 columns with last cell empty)
        int col = 0, row = 0;
        for (StakeholderCard card : cards) {
            VBox cardBox = createStakeholderCard(card);
            cardGrid.add(cardBox, col, row);
            col++;
            if (col > 2) {
                col = 0;
                row++;
            }
        }

        Label recentLabel = new Label("Recent System Activity");
        recentLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        recentLabel.setTextFill(Color.web("#334155"));

        VBox activityPanel = createActivityPanel();

        dashboard.getChildren().addAll(header, statsRow, cardGrid, recentLabel, activityPanel);
        VBox.setVgrow(cardGrid, Priority.ALWAYS);

        return dashboard;
    }

    /**
     * Create quick stat pill for dashboard header
     */
    private HBox createQuickStat(String label, String value, String color) {
        HBox stat = new HBox(8);
        stat.setAlignment(Pos.CENTER_LEFT);
        stat.setPadding(new Insets(10, 16, 10, 16));
        stat.setStyle("-fx-background-color: white; -fx-background-radius: 8;" +
                     "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 6, 0, 0, 2);");

        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        valueLabel.setTextFill(Color.web(color));

        Label textLabel = new Label(label);
        textLabel.setFont(Font.font("Segoe UI", 12));
        textLabel.setTextFill(Color.web("#64748b"));

        stat.getChildren().addAll(valueLabel, textLabel);
        return stat;
    }

    /**
     * Create activity panel for dashboard bottom section
     */
    private VBox createActivityPanel() {
        VBox panel = new VBox(0);
        panel.setStyle("-fx-background-color: white; -fx-background-radius: 10;" +
                      "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 8, 0, 0, 3);");
        panel.setMaxWidth(800);

        String[][] activities = {
            {"Payroll processed", "Finance Department processed March 2025 payroll", "2 hours ago", "#008080"},
            {"New hire onboarded", "HR added Juan Dela Cruz to IT Department", "5 hours ago", "#22c55e"},
            {"Leave approved", "Manager approved 3-day leave request", "1 day ago", "#3b82f6"},
            {"System backup", "IT completed nightly database backup", "1 day ago", "#8b5cf6"}
        };

        for (int i = 0; i < activities.length; i++) {
            HBox row = new HBox(15);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(14, 20, 14, 20));
            if (i < activities.length - 1) {
                row.setStyle("-fx-border-color: transparent transparent #f1f5f9 transparent; -fx-border-width: 0 0 1 0;");
            }

            Label dot = new Label("●");
            dot.setFont(Font.font("Segoe UI", 10));
            dot.setTextFill(Color.web(activities[i][3]));
            dot.setMinWidth(14);

            VBox textBox = new VBox(3);
            Label actionLabel = new Label(activities[i][0]);
            actionLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            actionLabel.setTextFill(Color.web("#1e293b"));

            Label descLabel = new Label(activities[i][1]);
            descLabel.setFont(Font.font("Segoe UI", 11));
            descLabel.setTextFill(Color.web("#64748b"));

            Label timeLabel = new Label(activities[i][2]);
            timeLabel.setFont(Font.font("Segoe UI", 10));
            timeLabel.setTextFill(Color.web("#94a3b8"));

            textBox.getChildren().addAll(actionLabel, descLabel, timeLabel);

            HBox spacer = new HBox();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            row.getChildren().addAll(dot, textBox, spacer);
            panel.getChildren().add(row);
        }

        return panel;
    }

    /**
     * Stakeholder card data class for department-level cards
     */
    protected static class StakeholderCard {
        private final AppIcons icon;
        private final String title;
        private final String subtitle;
        private final String description;
        private final Color color;
        private final String departmentCode;

        public StakeholderCard(AppIcons icon, String title, String subtitle, String description, Color color, String departmentCode) {
            this.icon = icon;
            this.title = title;
            this.subtitle = subtitle;
            this.description = description;
            this.color = color;
            this.departmentCode = departmentCode;
        }

        public AppIcons getIcon() { return icon; }
        public String getTitle() { return title; }
        public String getSubtitle() { return subtitle; }
        public String getDescription() { return description; }
        public Color getColor() { return color; }
        public String getDepartmentCode() { return departmentCode; }
    }
        /**
     * Module card data class
     */
    protected static class ModuleCard {
        private final AppIcons icon;
        private final String title;
        private final String description;
        private final String details;
        private final Color color;

        public ModuleCard(AppIcons icon, String title, String description, String details, Color color) {
            this.icon = icon;
            this.title = title;
            this.description = description;
            this.details = details;
            this.color = color;
        }
        
        public AppIcons getIcon() { return icon; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getDetails() { return details; }
        public Color getColor() { return color; }
    }
    
    /**
     * Show Password Management Dialog
     */
    private void showPasswordManagementDialog() {
        try {
            Stage passwordStage = new Stage();
            passwordStage.initStyle(StageStyle.DECORATED); // enables OS minimize button
            passwordStage.setTitle("Password Management - MotorPH");
            passwordStage.setWidth(450);
            passwordStage.setHeight(550);
            passwordStage.setResizable(false);

            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setFitToWidth(true);
            scrollPane.setStyle("-fx-background-color: #f8f9fa;");

            VBox layout = new VBox(12);
            layout.setPadding(new Insets(20));
            layout.setAlignment(Pos.TOP_CENTER);
            layout.setStyle("-fx-background-color: #f8f9fa;");

            Label titleLabel = new Label("Password Management");
            titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
            titleLabel.setTextFill(Color.web("#2c3e50"));

            Label subtitleLabel = new Label("Reset your account password");
            subtitleLabel.setFont(Font.font("Segoe UI", 13));
            subtitleLabel.setTextFill(Color.web("#6c757d"));

            Label employeeLabel = new Label("Employee: " + currentUser.getFullName()
                + "  (ID: " + currentUser.getUsername() + ")");
            employeeLabel.setFont(Font.font("Segoe UI", 12));
            employeeLabel.setTextFill(Color.web("#495057"));

            Separator separator = new Separator();
            separator.setStyle("-fx-background-color: #dee2e6;");
            VBox.setMargin(separator, new Insets(10, 0, 10, 0));

            Label currentPwdLabel = new Label("Current Password:");
            currentPwdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            PasswordField currentPwdField = new PasswordField();
            currentPwdField.setPromptText("Enter your current password");
            currentPwdField.setPrefWidth(350);
            currentPwdField.setStyle("-fx-background-color: white; -fx-border-color: #ced4da; "
                + "-fx-border-radius: 5; -fx-padding: 8;");

            Label newPwdLabel = new Label("New Password:");
            newPwdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            PasswordField newPwdField = new PasswordField();
            newPwdField.setPromptText("Min 8 chars, uppercase, lowercase, number, special char");
            newPwdField.setPrefWidth(350);
            newPwdField.setStyle("-fx-background-color: white; -fx-border-color: #ced4da; "
                + "-fx-border-radius: 5; -fx-padding: 8;");

            Label confirmPwdLabel = new Label("Confirm New Password:");
            confirmPwdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            PasswordField confirmPwdField = new PasswordField();
            confirmPwdField.setPromptText("Re-enter new password");
            confirmPwdField.setPrefWidth(350);
            confirmPwdField.setStyle("-fx-background-color: white; -fx-border-color: #ced4da; "
                + "-fx-border-radius: 5; -fx-padding: 8;");

            Label noteLabel = new Label("New password must be at least 8 characters and include an uppercase letter, lowercase letter, number, and special character (e.g. Password@123).");
            noteLabel.setFont(Font.font("Segoe UI", 11));
            noteLabel.setTextFill(Color.web("#6c757d"));
            noteLabel.setWrapText(true);

            HBox buttonBox = new HBox(15);
            buttonBox.setAlignment(Pos.CENTER);
            buttonBox.setPadding(new Insets(20, 0, 10, 0));

            Button resetBtn = new Button("Reset Password");
            resetBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            resetBtn.setMinWidth(140);
            resetBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            resetBtn.setOnMouseEntered(e -> resetBtn.setStyle("-fx-background-color: #218838; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            resetBtn.setOnMouseExited(e -> resetBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            Button cancelBtn = new Button("Cancel");
            cancelBtn.setFont(Font.font("Segoe UI", 13));
            cancelBtn.setMinWidth(100);
            cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;");
            cancelBtn.setOnMouseEntered(e -> cancelBtn.setStyle("-fx-background-color: #5a6268; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));
            cancelBtn.setOnMouseExited(e -> cancelBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; "
                + "-fx-padding: 10 25; -fx-border-radius: 5; -fx-background-radius: 5;"));

            resetBtn.setOnAction(e -> {
                String currentPwd = currentPwdField.getText();
                String newPwd     = newPwdField.getText();
                String confirmPwd = confirmPwdField.getText();

                if (currentPwd.isEmpty() || newPwd.isEmpty() || confirmPwd.isEmpty()) {
                    showAlert("Error", "Please fill in all password fields.");
                    return;
                }

                // Verify current password
                com.motorph.payroll.model.auth.User verified =
                    com.motorph.payroll.service.impl.AuthenticationServiceImpl.getInstance()
                        .authenticate(currentUser.getEmployeeId(), currentPwd);
                if (verified == null) {
                    showAlert("Error", "Current password is incorrect.");
                    return;
                }

                // Enforce complexity on new password
                if (!com.motorph.payroll.service.impl.AuthenticationServiceImpl.meetsComplexity(newPwd)) {
                    showAlert("Error", "New password must be at least 8 characters and include an uppercase letter, lowercase letter, number, and special character.");
                    return;
                }
                if (!newPwd.equals(confirmPwd)) {
                    showAlert("Error", "New password and confirmation do not match.");
                    return;
                }

                // Save to DB with BCrypt hash
                String empId = currentUser.getEmployeeId();
                boolean saved = com.motorph.payroll.service.DashboardDataService
                    .resetUserPassword(empId, newPwd, empId);
                if (!saved) {
                    // No custom credential row yet - create one
                    saved = com.motorph.payroll.service.DashboardDataService
                        .createUserAccount(empId, currentUser.getFullName(), newPwd, empId);
                }

                if (saved) {
                    currentUser.setPassword(newPwd); // keep in-memory session in sync
                    addTransactionToHistory("Password Changed");
                    showAlert("Success",
                        "Password has been reset successfully!\n\nPlease use your new password for future logins.");
                    passwordStage.close();
                } else {
                    showAlert("Error", "Could not save the new password. Please contact IT support.");
                }
            });

            cancelBtn.setOnAction(e -> {
                addTransactionToHistory("Password Change Cancelled");
                passwordStage.close();
            });

            buttonBox.getChildren().addAll(resetBtn, cancelBtn);

            layout.getChildren().addAll(
                titleLabel,
                subtitleLabel,
                employeeLabel,
                separator,
                currentPwdLabel, currentPwdField,
                newPwdLabel,     newPwdField,
                confirmPwdLabel, confirmPwdField,
                noteLabel,
                buttonBox
            );

            scrollPane.setContent(layout);
            passwordStage.setScene(new Scene(scrollPane));
            passwordStage.centerOnScreen();
            passwordStage.show();

        } catch (Exception e) {
            showAlert("Error", "Could not open Password Management: " + e.getMessage());
            System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    
    /** Employee Help module: submit IT support tickets and track personal ticket history. */
    private VBox createEmployeeHelpView() {
        String empId   = currentUser.getEmployeeId();
        String empName = currentUser.getFullName();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("← Back", "Help & Support Centre", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateBackToEmployeeSelfService());

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color:transparent;");

        // ═══════════════════════════════════════════════════════════════
        // TAB 1 — IT Support
        // ═══════════════════════════════════════════════════════════════
        VBox itTab = new VBox(14);
        itTab.setPadding(new Insets(16, 0, 0, 0));

        HBox itStatsBar = new HBox(14);
        itStatsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshItStats = () -> {
            itStatsBar.getChildren().clear();
            int[] sc = com.motorph.payroll.service.DashboardDataService.getItTicketStats(empId);
            itStatsBar.getChildren().addAll(
                createItStatChip("My Open",         String.valueOf(sc[0]), "#ef4444"),
                createItStatChip("In Progress",     String.valueOf(sc[1]), "#f59e0b"),
                createItStatChip("Resolved/Closed", String.valueOf(sc[2]), "#22c55e"));
        };
        refreshItStats.run();

        VBox itFormCard = new VBox(12);
        itFormCard.setPadding(new Insets(20));
        itFormCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#bfdbfe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        Label itFormTitle = new Label("Submit New IT Support Ticket");
        itFormTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        itFormTitle.setTextFill(Color.web("#1e40af"));

        GridPane itGrid = new GridPane();
        itGrid.setHgap(14); itGrid.setVgap(10);

        Label catLbl = new Label("Category:");
        catLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> catBox = new ComboBox<>();
        catBox.getItems().addAll("Payroll System","Password Reset","Software Issue",
            "Hardware Issue","Network","Email","Printer/Scanner","Other");
        catBox.setValue("Other"); catBox.setPrefWidth(200);

        Label priLbl = new Label("Priority:");
        priLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> priBox = new ComboBox<>();
        priBox.getItems().addAll("Critical","High","Medium","Low");
        priBox.setValue("Medium"); priBox.setPrefWidth(120);

        Label subjLbl = new Label("Subject:");
        subjLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField itSubjField = new TextField();
        itSubjField.setPromptText("Brief description of the issue…");
        GridPane.setColumnSpan(itSubjField, 3); GridPane.setHgrow(itSubjField, Priority.ALWAYS);

        Label descLbl = new Label("Description:");
        descLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextArea itDescArea = new TextArea();
        itDescArea.setPromptText("Error messages, steps to reproduce, affected system…");
        itDescArea.setPrefRowCount(3); itDescArea.setWrapText(true);
        GridPane.setColumnSpan(itDescArea, 3); GridPane.setHgrow(itDescArea, Priority.ALWAYS);

        itGrid.add(catLbl,   0, 0); itGrid.add(catBox,      1, 0);
        itGrid.add(priLbl,   2, 0); itGrid.add(priBox,      3, 0);
        itGrid.add(subjLbl,  0, 1); itGrid.add(itSubjField, 1, 1);
        itGrid.add(descLbl,  0, 2); itGrid.add(itDescArea,  1, 2);

        Button itClearBtn = new Button("Clear");
        itClearBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-padding:8 16; -fx-background-radius:6;");
        itClearBtn.setOnAction(e -> { catBox.setValue("Other"); priBox.setValue("Medium"); itSubjField.clear(); itDescArea.clear(); });
        Button itSubmitBtn = new Button("Submit IT Ticket");
        itSubmitBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:9 24; -fx-background-radius:6;");
        HBox itSubmitBar = new HBox(10, itClearBtn, itSubmitBtn);
        itSubmitBar.setAlignment(Pos.CENTER_RIGHT);
        itFormCard.getChildren().addAll(itFormTitle, itGrid, itSubmitBar);

        Label itHistLbl = new Label("My IT Ticket History");
        itHistLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        itHistLbl.setTextFill(Color.web("#0f172a"));
        ComboBox<String> itStatusFilter = new ComboBox<>();
        itStatusFilter.getItems().addAll("All","Open","In Progress","Resolved","Closed");
        itStatusFilter.setValue("All"); itStatusFilter.setPrefWidth(130);
        Button itRefreshBtn = new Button("⟳ Refresh");
        itRefreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        HBox itFilterRow = new HBox(10, new Label("Filter:"), itStatusFilter, itRefreshBtn);
        itFilterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> itTable = new TableView<>();
        itTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        itTable.setStyle("-fx-border-color:#dee2e6; -fx-border-radius:5; -fx-focus-color:transparent;");
        itTable.setPrefHeight(260);

        TableColumn<String[], String> cNo   = new TableColumn<>("Ticket No");
        TableColumn<String[], String> cCat  = new TableColumn<>("Category");
        TableColumn<String[], String> cPri  = new TableColumn<>("Priority");
        TableColumn<String[], String> cSubj = new TableColumn<>("Subject");
        TableColumn<String[], String> cStat = new TableColumn<>("Status");
        TableColumn<String[], String> cDate = new TableColumn<>("Submitted");
        TableColumn<String[], String> cRes  = new TableColumn<>("Resolution");
        cNo.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cCat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cPri.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cSubj.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cStat.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cRes.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
        cPri.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Critical".equals(v)?"#b91c1c":"High".equals(v)?"#ef4444":"Medium".equals(v)?"#f59e0b":"#22c55e";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v)?"#ef4444":"In Progress".equals(v)?"#f59e0b":
                    ("Resolved".equals(v)||"Closed".equals(v))?"#22c55e":"#6b7280";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        itTable.getColumns().addAll(cNo, cCat, cPri, cSubj, cStat, cDate, cRes);

        Runnable loadItHistory = () -> {
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                .getEmployeeItTicketHistory(empId, itStatusFilter.getValue());
            itTable.getItems().setAll(rows);
            if (rows.isEmpty()) itTable.setPlaceholder(new Label("No tickets yet — submit your first ticket above."));
            refreshItStats.run();
        };
        loadItHistory.run();
        itRefreshBtn.setOnAction(e -> loadItHistory.run());
        itStatusFilter.setOnAction(e -> loadItHistory.run());
        itSubmitBtn.setOnAction(e -> {
            String subject = itSubjField.getText().trim();
            if (subject.isEmpty()) { showAlert("Required", "Please enter a subject."); return; }
            String ticketNo = com.motorph.payroll.service.DashboardDataService.submitItTicket(
                empId, empName, "Individual", null, catBox.getValue(),
                priBox.getValue(), subject, itDescArea.getText().trim());
            if (ticketNo != null) {
                itClearBtn.fire(); loadItHistory.run();
                showAlert("Ticket Submitted",
                    ticketNo + " submitted.\nOur IT team will review it shortly.");
            } else { showAlert("Error", "Could not submit ticket. Please try again."); }
        });

        itTab.getChildren().addAll(itStatsBar, itFormCard, itHistLbl, itFilterRow, itTable);
        Tab tab1 = new Tab("🖥  IT Support", itTab);

        // ═══════════════════════════════════════════════════════════════
        // TAB 2 — HR & Employee Relations
        // ═══════════════════════════════════════════════════════════════
        VBox hrTab = new VBox(14);
        hrTab.setPadding(new Insets(16, 0, 0, 0));

        Label hrInfo = new Label(
            "Use this form to file a Grievance, raise a General Concern, " +
            "or submit a Recognition Nomination for a colleague. " +
            "Your submission will be reviewed by HR in confidence.");
        hrInfo.setWrapText(true);
        hrInfo.setFont(Font.font("Segoe UI", 12));
        hrInfo.setStyle("-fx-text-fill:#0369a1; -fx-background-color:#e0f2fe;" +
            "-fx-padding:10 14; -fx-background-radius:8;");

        HBox hrStatsBar = new HBox(14);
        hrStatsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable[] hrStatsReload = {null};
        hrStatsReload[0] = () -> new Thread(() -> {
            long open = 0, inProg = 0, resolved = 0;
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    java.sql.PreparedStatement ps = c.prepareStatement(
                        "SELECT status, COUNT(*) AS cnt FROM employee_relations " +
                        "WHERE emp_id=? GROUP BY status");
                    ps.setString(1, empId);
                    java.sql.ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        String s = rs.getString("status");
                        long n   = rs.getLong("cnt");
                        if ("Open".equals(s))                              open     = n;
                        else if ("In Progress".equals(s))                  inProg   = n;
                        else if ("Resolved".equals(s)||"Closed".equals(s)) resolved += n;
                    }
                }
            } catch (Exception ignored) {}
            final long fo = open, fi = inProg, fr = resolved;
            Platform.runLater(() -> {
                hrStatsBar.getChildren().setAll(
                    createItStatChip("My Open",         String.valueOf(fo), "#ef4444"),
                    createItStatChip("In Progress",     String.valueOf(fi), "#f59e0b"),
                    createItStatChip("Resolved/Closed", String.valueOf(fr), "#22c55e"));
            });
        }, "hr-er-stats").start();
        hrStatsReload[0].run();

        VBox hrFormCard = new VBox(12);
        hrFormCard.setPadding(new Insets(20));
        hrFormCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#bbf7d0; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        Label hrFormTitle = new Label("Submit HR / Employee Relations Case");
        hrFormTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        hrFormTitle.setTextFill(Color.web("#166534"));

        GridPane hrGrid = new GridPane();
        hrGrid.setHgap(14); hrGrid.setVgap(10);

        Label hrTypeLbl = new Label("Case Type:");
        hrTypeLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> hrTypeBox = new ComboBox<>();
        hrTypeBox.getItems().addAll(
            "Grievance",
            "General Concern",
            "Recognition Nomination",
            "Workplace Safety / Incident",
            "Benefits / Payroll Concern");
        hrTypeBox.setValue("Grievance"); hrTypeBox.setPrefWidth(230);

        Label hrSevLbl = new Label("Severity:");
        hrSevLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> hrSevBox = new ComboBox<>();
        hrSevBox.getItems().addAll("Low","Medium","High","Critical");
        hrSevBox.setValue("Medium"); hrSevBox.setPrefWidth(120);
        hrTypeBox.valueProperty().addListener((o, ov, nv) -> {
            boolean hidesSev = "Recognition Nomination".equals(nv) || "General Concern".equals(nv);
            hrSevLbl.setVisible(!hidesSev); hrSevBox.setVisible(!hidesSev);
        });

        Label hrSubjLbl = new Label("Subject:");
        hrSubjLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField hrSubjField = new TextField();
        hrSubjField.setPromptText("Brief title of your concern or nomination…");
        GridPane.setColumnSpan(hrSubjField, 3); GridPane.setHgrow(hrSubjField, Priority.ALWAYS);

        Label hrDescLbl = new Label("Details:");
        hrDescLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextArea hrDescArea = new TextArea();
        hrDescArea.setPromptText("Describe the situation, incident, or nomination in detail…");
        hrDescArea.setPrefRowCount(4); hrDescArea.setWrapText(true);
        GridPane.setColumnSpan(hrDescArea, 3); GridPane.setHgrow(hrDescArea, Priority.ALWAYS);

        hrGrid.add(hrTypeLbl,  0, 0); hrGrid.add(hrTypeBox,   1, 0);
        hrGrid.add(hrSevLbl,   2, 0); hrGrid.add(hrSevBox,    3, 0);
        hrGrid.add(hrSubjLbl,  0, 1); hrGrid.add(hrSubjField, 1, 1);
        hrGrid.add(hrDescLbl,  0, 2); hrGrid.add(hrDescArea,  1, 2);

        Button hrClearBtn = new Button("Clear");
        hrClearBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-padding:8 16; -fx-background-radius:6;");
        hrClearBtn.setOnAction(e -> { hrTypeBox.setValue("Grievance"); hrSevBox.setValue("Medium"); hrSubjField.clear(); hrDescArea.clear(); });
        Button hrSubmitBtn = new Button("Submit to HR");
        hrSubmitBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:9 24; -fx-background-radius:6;");
        HBox hrSubmitBar = new HBox(10, hrClearBtn, hrSubmitBtn);
        hrSubmitBar.setAlignment(Pos.CENTER_RIGHT);
        hrFormCard.getChildren().addAll(hrFormTitle, hrGrid, hrSubmitBar);

        Label hrHistLbl = new Label("My HR Case History");
        hrHistLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        hrHistLbl.setTextFill(Color.web("#0f172a"));
        ComboBox<String> hrStatusFilter = new ComboBox<>();
        hrStatusFilter.getItems().addAll("All","Open","In Progress","Resolved","Closed");
        hrStatusFilter.setValue("All"); hrStatusFilter.setPrefWidth(130);
        Button hrRefreshBtn = new Button("⟳ Refresh");
        hrRefreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        HBox hrFilterRow = new HBox(10, new Label("Filter:"), hrStatusFilter, hrRefreshBtn);
        hrFilterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> hrTable = new TableView<>();
        hrTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        hrTable.setStyle("-fx-border-color:#dee2e6; -fx-border-radius:5; -fx-focus-color:transparent;");
        hrTable.setPrefHeight(260);
        hrTable.setPlaceholder(new Label("No cases filed yet."));

        TableColumn<String[], String> hrCId   = new TableColumn<>("Case #");
        TableColumn<String[], String> hrCType = new TableColumn<>("Type");
        TableColumn<String[], String> hrCSubj = new TableColumn<>("Subject");
        TableColumn<String[], String> hrCSev  = new TableColumn<>("Severity");
        TableColumn<String[], String> hrCStat = new TableColumn<>("Status");
        TableColumn<String[], String> hrCDate = new TableColumn<>("Filed Date");
        TableColumn<String[], String> hrCNote = new TableColumn<>("HR Action / Notes");
        hrCId.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        hrCType.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        hrCSubj.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        hrCSev.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        hrCStat.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        hrCDate.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        hrCNote.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        hrCStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty); if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v)?"#ef4444":"In Progress".equals(v)?"#f59e0b":
                    ("Resolved".equals(v)||"Closed".equals(v))?"#22c55e":"#94a3b8";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
            }
        });
        hrTable.getColumns().addAll(hrCId, hrCType, hrCSubj, hrCSev, hrCStat, hrCDate, hrCNote);

        Runnable[] loadHrHistRef = {null};
        loadHrHistRef[0] = () -> new Thread(() -> {
            ensureEmployeeRelationsTable();
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            try (java.sql.Connection c =
                    MySQLDatabaseConnection.getInstance().getNewConnection()) {
                if (c != null) {
                    boolean filterStatus = !"All".equals(hrStatusFilter.getValue());
                    String statusWhere = filterStatus ? " AND er.status=?" : "";
                    java.sql.PreparedStatement hrPs = c.prepareStatement(
                        "SELECT er_id, er_type, subject, " +
                        "COALESCE(severity,'—'), status, " +
                        "DATE_FORMAT(logged_date,'%Y-%m-%d'), " +
                        "COALESCE(action_taken,'—') " +
                        "FROM employee_relations WHERE emp_id=?" +
                        statusWhere + " ORDER BY logged_date DESC, er_id DESC");
                    hrPs.setString(1, empId);
                    if (filterStatus) hrPs.setString(2, hrStatusFilter.getValue());
                    java.sql.ResultSet rs = hrPs.executeQuery();
                    while (rs.next()) rows.add(new String[]{
                        String.valueOf(rs.getInt(1)), rs.getString(2),
                        rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getString(6), rs.getString(7)
                    });
                }
            } catch (Exception ex) {
                System.err.println("HR tab load error: " + ex.getMessage());
            }
            final java.util.List<String[]> fr = rows;
            Platform.runLater(() -> {
                hrTable.getItems().setAll(fr);
                if (fr.isEmpty()) hrTable.setPlaceholder(new Label("No cases filed yet."));
                hrStatsReload[0].run();
            });
        }, "hr-hist-loader").start();
        loadHrHistRef[0].run();
        hrRefreshBtn.setOnAction(e -> loadHrHistRef[0].run());
        hrStatusFilter.setOnAction(e -> loadHrHistRef[0].run());

        hrSubmitBtn.setOnAction(e -> {
            String subject = hrSubjField.getText().trim();
            String type    = hrTypeBox.getValue();
            String sev     = hrSevBox.isVisible() ? hrSevBox.getValue() : null;
            String desc    = hrDescArea.getText().trim();
            if (subject.isEmpty()) { showAlert("Required", "Please enter a subject."); return; }
            new Thread(() -> {
                try (java.sql.Connection c =
                        MySQLDatabaseConnection.getInstance().getNewConnection()) {
                    if (c != null) {
                        java.sql.PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO employee_relations " +
                            "(emp_id, er_type, subject, severity, status, description, logged_by, logged_date) " +
                            "VALUES (?,?,?,?,?,?,?,CURDATE())");
                        ps.setString(1, empId);  ps.setString(2, type);
                        ps.setString(3, subject); ps.setString(4, sev);
                        ps.setString(5, "Open"); ps.setString(6, desc.isEmpty() ? null : desc);
                        ps.setString(7, empId);
                        ps.executeUpdate();
                    }
                } catch (Exception ex) {
                    System.err.println("HR submit error: " + ex.getMessage());
                }
                Platform.runLater(() -> {
                    hrClearBtn.fire();
                    loadHrHistRef[0].run();
                    showAlert("Case Submitted",
                        "Your " + type + " has been submitted to HR.\n\n" +
                        "HR will review your case in confidence and respond as soon as possible.\n" +
                        "Track the status in your case history below.");
                });
            }, "hr-er-submit").start();
        });

        hrTab.getChildren().addAll(hrInfo, hrStatsBar, hrFormCard, hrHistLbl, hrFilterRow, hrTable);
        Tab tab2 = new Tab("📋  HR & Employee Relations", hrTab);

        tabs.getTabs().addAll(tab1, tab2);

        // Auto-refresh IT history every 10 seconds
        javafx.animation.Timeline empHelpTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10),
                ev -> { loadItHistory.run(); loadHrHistRef[0].run(); }));
        empHelpTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        empHelpTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) empHelpTimer.stop(); });

        layout.getChildren().addAll(header, tabs);
        return layout;
    }

    /**
     * Management Help & Support view: submit Individual or Team/Group IT tickets,
     * track ticket history, and view key escalation contacts.
     */
    protected VBox createManagementHelpView() {
        String empId   = currentUser.getEmployeeId();
        String empName = currentUser.getFullName();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("← Back", "Help & Support — Management Portal", "#008080");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        HBox statsBar = new HBox(14);
        statsBar.setAlignment(Pos.CENTER_LEFT);
        Runnable refreshStats = () -> {
            statsBar.getChildren().clear();
            int[] sc = com.motorph.payroll.service.DashboardDataService.getItTicketStats(empId);
            statsBar.getChildren().addAll(
                createItStatChip("My Open",         String.valueOf(sc[0]), "#ef4444"),
                createItStatChip("In Progress",     String.valueOf(sc[1]), "#f59e0b"),
                createItStatChip("Resolved/Closed", String.valueOf(sc[2]), "#22c55e"),
                createItStatChip("Team Open",       String.valueOf(sc[3]), "#3b82f6"));
        };
        refreshStats.run();

        VBox contactsCard = new VBox(10);
        contactsCard.setPadding(new Insets(14, 20, 14, 20));
        contactsCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#d1fae5; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");
        Label contactsTitle = new Label("Quick Escalation Contacts");
        contactsTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        contactsTitle.setTextFill(Color.web("#065f46"));
        HBox contactsRow = new HBox(40);
        contactsRow.setAlignment(Pos.CENTER_LEFT);
        contactsRow.getChildren().addAll(
            createContactItem("HR Department",    "hr@motorph.com",      "(02) 8123-4567"),
            createContactItem("IT Support",       "support@motorph.com", "(02) 8765-4321"),
            createContactItem("Finance / Payroll","finance@motorph.com", "(02) 8234-5678"),
            createContactItem("Business Hours",   "Mon–Fri: 8AM – 6PM", "Sat: 9AM – 3PM")
        );
        contactsCard.getChildren().addAll(contactsTitle, contactsRow);

        VBox formCard = new VBox(12);
        formCard.setPadding(new Insets(20));
        formCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#bfdbfe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);");

        Label formTitle = new Label("Submit Support Ticket");
        formTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        formTitle.setTextFill(Color.web("#1e40af"));

        GridPane formGrid = new GridPane();
        formGrid.setHgap(14); formGrid.setVgap(10);

        Label scopeLbl = new Label("Scope:");
        scopeLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> scopeBox = new ComboBox<>();
        scopeBox.getItems().addAll("Individual", "Team / Group");
        scopeBox.setValue("Individual"); scopeBox.setPrefWidth(160);

        Label deptLbl = new Label("Department:");
        deptLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> deptBox = new ComboBox<>();
        deptBox.setPrefWidth(200);
        deptBox.setDisable(true); deptBox.setOpacity(0.4);
        java.util.List<String> depts = com.motorph.payroll.service.DashboardDataService.getDepartmentsFromEmployeeTable();
        if (!depts.isEmpty()) deptBox.getItems().addAll(depts);
        if (deptBox.getItems().isEmpty())
            deptBox.getItems().addAll("Human Resources","IT","Finance","Operations","Marketing");
        deptBox.setValue(deptBox.getItems().get(0));

        scopeBox.setOnAction(e -> {
            boolean isTeam = "Team / Group".equals(scopeBox.getValue());
            deptBox.setDisable(!isTeam);
            deptBox.setOpacity(isTeam ? 1.0 : 0.4);
            formTitle.setText(isTeam ? "Submit Team / Group Ticket" : "Submit Support Ticket");
        });

        Label catLbl = new Label("Category:");
        catLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> catBox = new ComboBox<>();
        catBox.getItems().addAll("System Access Request","Report Access","Payroll System",
            "Software Issue","Hardware Issue","Network","Password Reset",
            "Escalation","Budget System","Email","Other");
        catBox.setValue("System Access Request"); catBox.setPrefWidth(200);

        Label priLbl = new Label("Priority:");
        priLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> priBox = new ComboBox<>();
        priBox.getItems().addAll("Critical","High","Medium","Low");
        priBox.setValue("High"); priBox.setPrefWidth(120);

        Label subjLbl = new Label("Subject:");
        subjLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField subjField = new TextField();
        subjField.setPromptText("Brief description of the issue or request…");
        GridPane.setColumnSpan(subjField, 3); GridPane.setHgrow(subjField, Priority.ALWAYS);

        Label descLbl = new Label("Description:");
        descLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextArea descArea = new TextArea();
        descArea.setPromptText("Provide details — affected systems, urgency, business impact, affected team members…");
        descArea.setPrefRowCount(3); descArea.setWrapText(true);
        GridPane.setColumnSpan(descArea, 3); GridPane.setHgrow(descArea, Priority.ALWAYS);

        formGrid.add(scopeLbl, 0, 0); formGrid.add(scopeBox,  1, 0);
        formGrid.add(deptLbl,  2, 0); formGrid.add(deptBox,   3, 0);
        formGrid.add(catLbl,   0, 1); formGrid.add(catBox,    1, 1);
        formGrid.add(priLbl,   2, 1); formGrid.add(priBox,    3, 1);
        formGrid.add(subjLbl,  0, 2); formGrid.add(subjField, 1, 2);
        formGrid.add(descLbl,  0, 3); formGrid.add(descArea,  1, 3);

        HBox submitBar = new HBox(10);
        submitBar.setAlignment(Pos.CENTER_RIGHT);
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-padding:8 16; -fx-background-radius:6;");
        clearBtn.setOnAction(e -> {
            scopeBox.setValue("Individual");
            deptBox.setDisable(true); deptBox.setOpacity(0.4);
            catBox.setValue("System Access Request"); priBox.setValue("High");
            subjField.clear(); descArea.clear();
            formTitle.setText("Submit Support Ticket");
        });
        Button submitBtn = new Button("Submit Ticket");
        submitBtn.setStyle("-fx-background-color:#008080; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:9 24; -fx-background-radius:6;");
        submitBar.getChildren().addAll(clearBtn, submitBtn);
        formCard.getChildren().addAll(formTitle, formGrid, submitBar);

        Label histLbl = new Label("My Ticket History");
        histLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        histLbl.setTextFill(Color.web("#0f172a"));

        HBox filterRow = new HBox(10);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        Label filterLbl = new Label("Status:");
        filterLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All","Open","In Progress","Resolved","Closed");
        statusFilter.setValue("All"); statusFilter.setPrefWidth(120);
        Label scopeFilterLbl = new Label("Scope:");
        scopeFilterLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> scopeFilter = new ComboBox<>();
        scopeFilter.getItems().addAll("All","Individual","Team / Group");
        scopeFilter.setValue("All"); scopeFilter.setPrefWidth(130);
        Button refreshBtn = new Button("⟳ Refresh");
        refreshBtn.setStyle("-fx-background-color:#64748b; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:7 14; -fx-background-radius:6;");
        filterRow.getChildren().addAll(filterLbl, statusFilter, scopeFilterLbl, scopeFilter, refreshBtn);

        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(260);

        TableColumn<String[], String> cNo    = new TableColumn<>("Ticket No");
        TableColumn<String[], String> cScope = new TableColumn<>("Scope");
        TableColumn<String[], String> cDept  = new TableColumn<>("Department");
        TableColumn<String[], String> cCat   = new TableColumn<>("Category");
        TableColumn<String[], String> cPri   = new TableColumn<>("Priority");
        TableColumn<String[], String> cSubj  = new TableColumn<>("Subject");
        TableColumn<String[], String> cStat  = new TableColumn<>("Status");
        TableColumn<String[], String> cDate  = new TableColumn<>("Submitted");
        TableColumn<String[], String> cRes   = new TableColumn<>("Resolution");

        cNo.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cScope.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cCat.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cPri.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cSubj.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        cDate.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
        cRes.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[8]));

        cScope.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                boolean isTeam = "Team".equals(v) || v.contains("Team");
                setText(v);
                setStyle(isTeam
                    ? "-fx-text-fill:#1d4ed8; -fx-font-weight:bold; -fx-alignment:CENTER;"
                    : "-fx-text-fill:#6b7280; -fx-alignment:CENTER;");
            }
        });
        cPri.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Critical".equals(v)?"#b91c1c":"High".equals(v)?"#ef4444":"Medium".equals(v)?"#f59e0b":"#22c55e";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        cStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = "Open".equals(v)?"#ef4444":"In Progress".equals(v)?"#f59e0b":
                    ("Resolved".equals(v)||"Closed".equals(v))?"#22c55e":"#6b7280";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold; -fx-alignment:CENTER;");
            }
        });
        table.getColumns().addAll(cNo, cScope, cDept, cCat, cPri, cSubj, cStat, cDate, cRes);

        Runnable loadHistory = () -> {
            try {
                String sv = statusFilter.getValue();
                String sc = scopeFilter.getValue();
                java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService
                    .getItTicketHistory(empId, sv, sc);
                table.getItems().setAll(rows);
                if (rows.isEmpty())
                    table.setPlaceholder(new Label("No tickets found. Submit your first ticket above."));
            } catch (Exception ex) {
                table.setPlaceholder(new Label("Could not load history: " + ex.getMessage()));
            }
            refreshStats.run();
        };
        loadHistory.run();
        refreshBtn.setOnAction(e -> loadHistory.run());
        statusFilter.setOnAction(e -> loadHistory.run());
        scopeFilter.setOnAction(e -> loadHistory.run());

        // Submit action: supports both Individual and Team scopes
        submitBtn.setOnAction(e -> {
            String scope       = scopeBox.getValue().contains("Team") ? "Team" : "Individual";
            String dept        = "Team".equals(scope) ? deptBox.getValue() : null;
            String category    = catBox.getValue();
            String priority    = priBox.getValue();
            String subject     = subjField.getText().trim();
            String description = descArea.getText().trim();
            if (subject.isEmpty()) {
                showAlert("Subject Required", "Please enter a subject for your support ticket.");
                return;
            }
            String ticketNo = com.motorph.payroll.service.DashboardDataService
                .submitItTicket(empId, empName, scope, dept, category, priority, subject,
                    description.isEmpty() ? null : description);
            if (ticketNo != null) {
                clearBtn.fire();
                loadHistory.run();
                showAlert("Ticket Submitted",
                    ticketNo + " submitted successfully.\n\n" +
                    ("Team".equals(scope)
                        ? "Group ticket for " + dept + " sent to IT team."
                        : "Our IT team will review it shortly.") +
                    "\nTrack status in the ticket history below.");
            } else {
                showAlert("Error", "Could not submit ticket. Please try again.");
            }
        });

        javafx.animation.Timeline mgmtHelpTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), ev -> loadHistory.run()));
        mgmtHelpTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        mgmtHelpTimer.play();
        layout.sceneProperty().addListener((obs, os, ns) -> { if (ns == null) mgmtHelpTimer.stop(); });

        layout.getChildren().addAll(header, statsBar, contactsCard, formCard, histLbl, filterRow, table);
        return layout;
    }

    /**
     * Unified Employee Directory View - adapts based on user role
     * Admin: Full access with salary info and management actions
     * Management: Read-only access without salary info
     */
    protected VBox createUnifiedEmployeeDirectoryView(String userRole) {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        String titleColor = userRole.equals("admin") ? "#008080" : "#3b82f6";
        HBox header = createStandardHeader("← Back", "Employee Directory", titleColor);
        Button backBtn = (Button) header.getChildren().get(0);
        
        // Polymorphic back: returns to whichever role's dashboard launched this view
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        HBox toolBar = new HBox(10);
        toolBar.setAlignment(Pos.CENTER_LEFT);
        toolBar.setPadding(new Insets(14, 20, 14, 20));
        toolBar.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#dbeafe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by name, ID, position, department, or status…");
        searchField.setPrefWidth(380);
        searchField.setStyle("-fx-border-color:#e2e8f0; -fx-border-radius:6; -fx-padding:9;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b;" +
            "-fx-padding:9 20; -fx-background-radius:6;");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("👁  View Details");
        viewBtn.setStyle("-fx-background-color:#2563eb; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        viewBtn.setDisable(true);

        if (userRole.equals("management")) {
            Label readOnlyBadge = new Label("View Only");
            readOnlyBadge.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
            readOnlyBadge.setTextFill(Color.web("#64748b"));
            readOnlyBadge.setStyle("-fx-background-color:#f1f5f9; -fx-padding:5 10; -fx-background-radius:20;" +
                "-fx-border-color:#cbd5e1; -fx-border-width:1; -fx-border-radius:20;");
            toolBar.getChildren().addAll(searchField, searchBtn, clearBtn, spacer, viewBtn, readOnlyBadge);
        } else {
            toolBar.getChildren().addAll(searchField, searchBtn, clearBtn, spacer, viewBtn);
        }

        // Employee table - columns vary by role
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(500);
        table.setPlaceholder(new Label("Loading employees…"));

        if (userRole.equals("admin")) {
            TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
            TableColumn<String[], String> cName = new TableColumn<>("Full Name");
            TableColumn<String[], String> cPos  = new TableColumn<>("Position");
            TableColumn<String[], String> cDept = new TableColumn<>("Department");
            TableColumn<String[], String> cStat = new TableColumn<>("Status");
            TableColumn<String[], String> cHire = new TableColumn<>("Date Hired");
            TableColumn<String[], String> cPhone = new TableColumn<>("Phone");
            TableColumn<String[], String> cSal  = new TableColumn<>("Salary");

            cId.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
            cName.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
            cPos.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
            cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
            cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
            cHire.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
            cPhone.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
            cSal.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));

            cStat.setCellFactory(col -> new TableCell<String[], String>() {
                @Override protected void updateItem(String v, boolean empty) {
                    super.updateItem(v, empty);
                    if (empty || v == null) { setText(null); setStyle(""); return; }
                    String c = v.toLowerCase().contains("active") ? "#16a34a"
                        : v.toLowerCase().contains("inactive") || v.toLowerCase().contains("terminated") ? "#dc2626" : "#f59e0b";
                    setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
                }
            });
            table.getColumns().addAll(cId, cName, cPos, cDept, cStat, cHire, cPhone, cSal);
        } else {
            TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
            TableColumn<String[], String> cName = new TableColumn<>("Full Name");
            TableColumn<String[], String> cPos  = new TableColumn<>("Position");
            TableColumn<String[], String> cDept = new TableColumn<>("Department");
            TableColumn<String[], String> cStat = new TableColumn<>("Status");
            TableColumn<String[], String> cHire = new TableColumn<>("Date Hired");
            TableColumn<String[], String> cPhone = new TableColumn<>("Phone");

            cId.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
            cName.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
            cPos.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
            cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
            cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
            cHire.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
            cPhone.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));

            cStat.setCellFactory(col -> new TableCell<String[], String>() {
                @Override protected void updateItem(String v, boolean empty) {
                    super.updateItem(v, empty);
                    if (empty || v == null) { setText(null); setStyle(""); return; }
                    String c = v.toLowerCase().contains("active") ? "#16a34a"
                        : v.toLowerCase().contains("inactive") || v.toLowerCase().contains("terminated") ? "#dc2626" : "#f59e0b";
                    setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
                }
            });
            table.getColumns().addAll(cId, cName, cPos, cDept, cStat, cHire, cPhone);
        }

        loadEmployeeDirectoryData(table, viewBtn, searchField, searchBtn, clearBtn, userRole);

        layout.getChildren().addAll(header, toolBar, table);
        return layout;
    }

    /**
     * Load employee directory data with role-specific access
     */
    protected void loadEmployeeDirectoryData(TableView<String[]> table, Button viewBtn, 
                                        TextField searchField, Button searchBtn, Button clearBtn, String userRole) {
        java.util.List<String[]> allEmployees;
        if (userRole.equals("admin")) {
            allEmployees = com.motorph.payroll.service.DashboardDataService.getEmployeeDirectoryAdmin();
        } else {
            allEmployees = com.motorph.payroll.service.DashboardDataService.getEmployeeDirectoryReadOnly();
        }
        if (allEmployees.isEmpty()) table.setPlaceholder(new Label("No employees found."));
        table.getItems().setAll(allEmployees);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) ->
            viewBtn.setDisable(sel == null));

        // Double-click: view profile with role-specific access (admin sees salary, management does not)
        table.setOnMouseClicked(evt -> {
            if (evt.getClickCount() == 2) {
                String[] sel = table.getSelectionModel().getSelectedItem();
                if (sel != null) openEmployeeProfileDialog(sel[0], !userRole.equals("admin"));
            }
        });

        viewBtn.setOnAction(e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) openEmployeeProfileDialog(sel[0], !userRole.equals("admin"));
        });

        searchField.setOnAction(e -> searchBtn.fire());
        searchBtn.setOnAction(e -> {
            String term = searchField.getText().toLowerCase().trim();
            table.getItems().clear();
            if (term.isEmpty()) { table.getItems().setAll(allEmployees); return; }
            for (String[] emp : allEmployees) {
                if (emp[0].contains(term) || emp[1].toLowerCase().contains(term)
                    || emp[2].toLowerCase().contains(term) || emp[3].toLowerCase().contains(term)
                    || emp[4].toLowerCase().contains(term))
                    table.getItems().add(emp);
            }
        });
        clearBtn.setOnAction(e -> { searchField.clear(); table.getItems().setAll(allEmployees); });
    }

    /**
     * Management Employee Directory: view-only access to employee details.
     * Salary/compensation is hidden (confidential). No Add/Edit/Delete actions.
     */
    protected VBox createManagementEmployeeDirectoryView() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("← Back", "Employee Directory", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        HBox toolBar = new HBox(10);
        toolBar.setAlignment(Pos.CENTER_LEFT);
        toolBar.setPadding(new Insets(14, 20, 14, 20));
        toolBar.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#dbeafe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        TextField searchField = new TextField();
        searchField.setPromptText("Search by name, ID, position, department, or status…");
        searchField.setPrefWidth(380);
        searchField.setStyle("-fx-border-color:#e2e8f0; -fx-border-radius:6; -fx-padding:9;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#f1f5f9; -fx-text-fill:#64748b;" +
            "-fx-padding:9 20; -fx-background-radius:6;");

        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("👁  View Details");
        viewBtn.setStyle("-fx-background-color:#2563eb; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");
        viewBtn.setDisable(true);

        Label readOnlyBadge = new Label("View Only");
        readOnlyBadge.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11));
        readOnlyBadge.setTextFill(Color.web("#64748b"));
        readOnlyBadge.setStyle("-fx-background-color:#f1f5f9; -fx-padding:5 10; -fx-background-radius:20;" +
            "-fx-border-color:#cbd5e1; -fx-border-width:1; -fx-border-radius:20;");

        toolBar.getChildren().addAll(searchField, searchBtn, clearBtn, spacer, viewBtn, readOnlyBadge);

        // Employee table (no salary column)
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(500);
        table.setPlaceholder(new Label("Loading employees…"));

        TableColumn<String[], String> cId   = new TableColumn<>("Employee ID");
        TableColumn<String[], String> cName = new TableColumn<>("Full Name");
        TableColumn<String[], String> cPos  = new TableColumn<>("Position");
        TableColumn<String[], String> cDept = new TableColumn<>("Department");
        TableColumn<String[], String> cStat = new TableColumn<>("Status");
        TableColumn<String[], String> cHire = new TableColumn<>("Date Hired");
        TableColumn<String[], String> cPhone = new TableColumn<>("Phone");

        cId.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        cName.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        cPos.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        cDept.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[3]));
        cStat.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        cHire.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        cPhone.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));

        cStat.setCellFactory(col -> new TableCell<String[], String>() {
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setStyle(""); return; }
                String c = v.toLowerCase().contains("active") ? "#16a34a"
                    : v.toLowerCase().contains("inactive") || v.toLowerCase().contains("terminated") ? "#dc2626" : "#f59e0b";
                setText(v); setStyle("-fx-text-fill:"+c+"; -fx-font-weight:bold;");
            }
        });
        table.getColumns().addAll(cId, cName, cPos, cDept, cStat, cHire, cPhone);

        // Load employees via service layer (read-only, no salary)
        java.util.List<String[]> allEmployees =
            com.motorph.payroll.service.DashboardDataService.getEmployeeDirectoryReadOnly();
        if (allEmployees.isEmpty()) table.setPlaceholder(new Label("No employees found."));
        table.getItems().setAll(allEmployees);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) ->
            viewBtn.setDisable(sel == null));

        // Double-click: opens profile without salary (confidential for management)
        table.setOnMouseClicked(evt -> {
            if (evt.getClickCount() == 2) {
                String[] sel = table.getSelectionModel().getSelectedItem();
                if (sel != null) openEmployeeProfileDialog(sel[0], false);
            }
        });

        viewBtn.setOnAction(e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) openEmployeeProfileDialog(sel[0], false);
        });

        searchField.setOnAction(e -> searchBtn.fire());
        searchBtn.setOnAction(e -> {
            String term = searchField.getText().toLowerCase().trim();
            table.getItems().clear();
            if (term.isEmpty()) { table.getItems().setAll(allEmployees); return; }
            for (String[] emp : allEmployees) {
                if (emp[0].contains(term) || emp[1].toLowerCase().contains(term)
                    || emp[2].toLowerCase().contains(term) || emp[3].toLowerCase().contains(term)
                    || emp[4].toLowerCase().contains(term))
                    table.getItems().add(emp);
            }
        });
        clearBtn.setOnAction(e -> { searchField.clear(); table.getItems().setAll(allEmployees); });

        Label countLbl = new Label(allEmployees.size() + " employees");
        countLbl.setFont(Font.font("Segoe UI", 12));
        countLbl.setTextFill(Color.web("#64748b"));

        layout.getChildren().addAll(header, toolBar, countLbl, table);
        return layout;
    }

    /**
     * Management Department Reports view: generates real reports across departments.
     * Report types: Headcount, Attendance Summary, Leave Summary, Productivity Overview.
     */
    protected VBox createManagementDepartmentReportsView() {
        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("← Back", "Department Reports", "#8b5cf6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createDashboardContent()));

        VBox controlsCard = new VBox(12);
        controlsCard.setPadding(new Insets(16, 20, 16, 20));
        controlsCard.setStyle("-fx-background-color:white; -fx-background-radius:10;" +
            "-fx-border-color:#ede9fe; -fx-border-width:1; -fx-border-radius:10;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.05),6,0,0,2);");

        Label ctrlTitle = new Label("Report Configuration");
        ctrlTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        ctrlTitle.setTextFill(Color.web("#6d28d9"));

        HBox controlsRow = new HBox(16);
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        Label typeLbl = new Label("Report Type:");
        typeLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll(
            "Headcount Report",
            "Attendance Summary",
            "Leave Summary",
            "Productivity Overview");
        typeBox.setValue("Headcount Report"); typeBox.setPrefWidth(200);

        Label periodLbl = new Label("Period:");
        periodLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> periodBox = new ComboBox<>();
        periodBox.getItems().addAll(
            "This Month", "Last Month",
            "This Quarter", "Last Quarter",
            "This Year", "All Time", "Custom Range");
        periodBox.setValue("This Month"); periodBox.setPrefWidth(140);

        // Custom date range pickers (hidden by default)
        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPrefWidth(130);
        startDatePicker.setVisible(false);
        startDatePicker.setManaged(false);
        DatePicker endDatePicker = new DatePicker();
        endDatePicker.setPrefWidth(130);
        endDatePicker.setVisible(false);
        endDatePicker.setManaged(false);

        // Show/hide date pickers based on period selection
        periodBox.setOnAction(e -> {
            boolean isCustom = "Custom Range".equals(periodBox.getValue());
            startDatePicker.setVisible(isCustom);
            startDatePicker.setManaged(isCustom);
            endDatePicker.setVisible(isCustom);
            endDatePicker.setManaged(isCustom);
        });

        Button generateBtn = new Button("▶  Generate Report");
        generateBtn.setStyle("-fx-background-color:#8b5cf6; -fx-text-fill:white; -fx-font-weight:bold;" +
            "-fx-padding:9 20; -fx-background-radius:6;");

        controlsRow.getChildren().addAll(typeLbl, typeBox, periodLbl, periodBox, startDatePicker, endDatePicker, generateBtn);
        controlsCard.getChildren().addAll(ctrlTitle, controlsRow);

        Label statusLbl = new Label("Select a report type and period, then click Generate.");
        statusLbl.setFont(Font.font("Segoe UI", 12));
        statusLbl.setTextFill(Color.web("#64748b"));

        // Results table: columns are rebuilt on each Generate
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        table.setPrefHeight(380);
        table.setPlaceholder(new Label("Click Generate to load report data."));

        // Holds last generated data
        java.util.List<String[]> lastData = new java.util.ArrayList<>();
        String[] lastHeaders = new String[0];

        // Wrap data references in array to allow lambda capture
        final java.util.List<String[]>[] dataRef    = new java.util.List[]{lastData};
        final String[][]                 headersRef = new String[][]{lastHeaders};

        generateBtn.setOnAction(e -> {
            String reportType = typeBox.getValue();
            String periodType = periodBox.getValue();
            
            // Validate custom date range
            if ("Custom Range".equals(periodType)) {
                if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
                    showAlert("Validation", "Please select both start and end dates for custom range.");
                    return;
                }
                if (startDatePicker.getValue().isAfter(endDatePicker.getValue())) {
                    showAlert("Validation", "Start date must be before or equal to end date.");
                    return;
                }
            }
            
            table.getColumns().clear();
            table.getItems().clear();
            dataRef[0].clear();
            statusLbl.setText("Loading…");

            try {
                Object[] result;
                if ("Custom Range".equals(periodType)) {
                    result = com.motorph.payroll.service.DashboardDataService
                        .generateDepartmentReport(reportType, periodType, startDatePicker.getValue(), endDatePicker.getValue());
                } else {
                    result = com.motorph.payroll.service.DashboardDataService
                        .generateDepartmentReport(reportType, periodType);
                }
                String[] headers = (String[]) result[0];
                @SuppressWarnings("unchecked")
                java.util.List<String[]> rows = (java.util.List<String[]>) result[1];

                for (int i = 0; i < headers.length; i++) {
                    final int ci = i;
                    TableColumn<String[], String> col = new TableColumn<>(headers[ci]);
                    col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                        d.getValue().length > ci ? d.getValue()[ci] : ""));
                    table.getColumns().add(col);
                }
                headersRef[0] = headers;
                dataRef[0] = rows;

                table.getItems().setAll(rows);
                int rowCount = rows.size();
                statusLbl.setText("Generated " + rowCount + " row" + (rowCount != 1 ? "s" : "") +
                    "  •  " + reportType + "  •  " + periodBox.getValue());
                if (rowCount == 0) table.setPlaceholder(new Label("No data found for the selected period."));
            } catch (Exception ex) {
                statusLbl.setText("Error: " + ex.getMessage());
                table.setPlaceholder(new Label("Failed to load report: " + ex.getMessage()));
            }
        });

        layout.getChildren().addAll(header, controlsCard, statusLbl, table);
        return layout;
    }

    /** Small contact info block for the Quick Contacts card. */
    protected VBox createContactItem(String dept, String email, String phone) {
        VBox box = new VBox(2);
        Label deptLbl = new Label(dept);
        deptLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        deptLbl.setTextFill(Color.web("#065f46"));
        Label emailLbl = new Label(email);
        emailLbl.setFont(Font.font("Segoe UI", 11));
        emailLbl.setTextFill(Color.web("#374151"));
        Label phoneLbl = new Label(phone);
        phoneLbl.setFont(Font.font("Segoe UI", 11));
        phoneLbl.setTextFill(Color.web("#6b7280"));
        box.getChildren().addAll(deptLbl, emailLbl, phoneLbl);
        return box;
    }

    protected void showWorkInProgressDialog(String featureName) {
        DashboardWidgetFactory.showWorkInProgressDialog(featureName);
    }

    /**
     * Show Help Dialog
     */
    private void showHelpDialog() {
        Stage helpStage = new Stage();
        helpStage.initModality(Modality.APPLICATION_MODAL);
        helpStage.setTitle("Help & Support - MotorPH");
        helpStage.setResizable(false);
        helpStage.setWidth(500);
        helpStage.setHeight(400);

        VBox layout = new VBox(20);
        layout.setPadding(new Insets(25));
        layout.setStyle("-fx-background-color: #f8fafc;");
        layout.setAlignment(Pos.TOP_CENTER);

        Label titleLabel = new Label("Help & Support");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        titleLabel.setTextFill(Color.web("#2c3e50"));

        VBox helpContent = new VBox(15);
        helpContent.setStyle("-fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 20;");

        Label supportLabel = new Label("For assistance, please contact:");
        supportLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        supportLabel.setTextFill(Color.web("#2c3e50"));

        Label hrLabel = new Label("HR Department:");
        hrLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        hrLabel.setTextFill(Color.web("#495057"));
        Label hrEmail = new Label("Email: hr@motorph.com");
        Label hrPhone = new Label("Phone: (02) 8123-4567");

        Label itLabel = new Label("IT Support:");
        itLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        itLabel.setTextFill(Color.web("#495057"));
        Label itEmail = new Label("Email: support@motorph.com");
        Label itPhone = new Label("Phone: (02) 8765-4321");

        Label hoursLabel = new Label("Business Hours:");
        hoursLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        hoursLabel.setTextFill(Color.web("#495057"));
        Label hoursText = new Label("Monday - Friday: 8:00 AM - 6:00 PM\nSaturday: 9:00 AM - 3:00 PM");

        Label resourcesLabel = new Label("Online Resources:");
        resourcesLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        resourcesLabel.setTextFill(Color.web("#495057"));
        Label resourcesText = new Label("• Employee Handbook\n• Training Materials\n• Policy Documents");

        helpContent.getChildren().addAll(
            supportLabel,
            hrLabel, hrEmail, hrPhone,
            new Label(""),
            itLabel, itEmail, itPhone,
            new Label(""),
            hoursLabel, hoursText,
            new Label(""),
            resourcesLabel, resourcesText
        );

        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-border-radius: 6; -fx-background-radius: 6;");
        closeBtn.setOnAction(e -> helpStage.close());

        layout.getChildren().addAll(titleLabel, helpContent, closeBtn);

        Scene scene = new Scene(layout);
        helpStage.setScene(scene);
        helpStage.centerOnScreen();
        helpStage.show();
    }

    // Employee Information CRUD Methods

    /**
     * Add Employee method
     */
    public void addEmployeeAdd() {
        try {
            if (addEmployee_employeeID.getText().isEmpty()
                    || addEmployee_firstName.getText().isEmpty()
                    || addEmployee_lastName.getText().isEmpty()
                    || addEmployee_gender.getValue() == null
                    || addEmployee_phoneNum.getText().isEmpty()
                    || addEmployee_position.getText().isEmpty()
                    || addEmployee_salary.getText().isEmpty()) {
                new Alert(Alert.AlertType.ERROR,  "Please fill in all required fields.").showAndWait();
            } else {
                new Alert(Alert.AlertType.INFORMATION, "Employee record saved successfully.").showAndWait();
                addEmployeeClear();
            }
        } catch (Exception e) { System.err.println("Error in " + getClass().getSimpleName() + ": " + e.getMessage());; }
    }

    /**
     * Clear Employee method
     */
    public void addEmployeeClear() {
        addEmployee_employeeID.setText("");
        addEmployee_firstName.setText("");
        addEmployee_lastName.setText("");
        addEmployee_gender.setValue(null);
        if (addEmployee_civilStatus != null) addEmployee_civilStatus.setValue(null);
        addEmployee_phoneNum.setText("");
        addEmployee_position.setText("");
        addEmployee_salary.setText("");
        if (addEmployee_taxStatus != null) addEmployee_taxStatus.setValue(null);
    }

    /**
     * Initialize employee form fields
     */
    private void initializeEmployeeForm() {
        addEmployee_gender.getItems().addAll("Male", "Female");
        if (addEmployee_civilStatus != null) {
            addEmployee_civilStatus.getItems().addAll("Single", "Married", "Widowed", "Separated");
        }
        if (addEmployee_taxStatus != null) {
            addEmployee_taxStatus.getItems().addAll("Zero", "Minimal", "Regular");
        }
    }

    /**
     * @deprecated replaced by openAddEmployeeDialog(TableView, List) above
     */
    // removed: use openAddEmployeeDialog(TableView, List) instead
    private void openAddEmployeeDialog_unused() { }
    
    // Helper Methods

    private String getValueOrDefault(String value) {
        return (value != null && !value.isEmpty()) ? value : "To Follow";
    }

    private String formatDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "Not specified";
        try {
            java.time.LocalDate date = java.time.LocalDate.parse(dateStr);
            return date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        } catch (Exception e) {
            return dateStr;
        }
    }

private String formatSupervisor(String firstName, String lastName) {
        if (firstName == null || lastName == null || (firstName.isEmpty() && lastName.isEmpty())) {
            return "Not specified";
        }
        return firstName + " " + lastName;
    }
    
    private String formatAddress(java.sql.ResultSet rs) throws java.sql.SQLException {
        StringBuilder addr = new StringBuilder();
        String[] parts = {
            rs.getString("street_number"),
            rs.getString("street_name"),
            rs.getString("barangay_name"),
            rs.getString("city"),
            rs.getString("province"),
            rs.getString("post_code")
        };
        
        boolean first = true;
        for (String part : parts) {
            if (part != null && !part.isEmpty()) {
                if (!first) addr.append(", ");
                addr.append(part);
                first = false;
            }
        }
        
        return addr.length() > 0 ? addr.toString() : "Not specified";
    }
    
    /**
     * Helper method to create a section box with title
     */
    private VBox createSectionBox(String title) {
        VBox section = new VBox(10);
        section.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-padding: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 4, 0, 0, 0);");
        
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLabel.setTextFill(Color.web("#1f2937"));
        
        section.getChildren().add(titleLabel);
        return section;
    }
    
    /**
     * Helper method to check if position is top-level (no direct supervisor)
     */
    private boolean isTopLevelPosition(String position) {
        return position != null && (
            position.equals("Chief Executive Officer") ||
            position.equals("Chief Operating Officer") ||
            position.equals("Chief Finance Officer") ||
            position.equals("Chief Marketing Officer") ||
            position.equals("Accounting Head")
        );
    }
    
    /**
     * Helper method to add a form field to a grid
     */
    private void addFormField(GridPane grid, int row, String labelText, Region field) {
        Label label = new Label(labelText);
        label.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 13));
        label.setTextFill(Color.web("#374151"));
        
        field.setStyle("-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 4; -fx-padding: 8;");
        if (field instanceof TextField) {
            ((TextField) field).setPrefWidth(250);
        } else if (field instanceof ComboBox) {
            ((ComboBox<?>) field).setPrefWidth(250);
        } else if (field instanceof DatePicker) {
            ((DatePicker) field).setPrefWidth(250);
        } else if (field instanceof HBox) {
            field.setStyle("-fx-background-color: transparent;");
        }
        
        grid.add(label, 0, row);
        grid.add(field, 1, row);
    }

/**
     * Helper method to get department ID from database - case insensitive with fallback
     */
    private int getDepartmentId(java.sql.Connection conn, String departmentName) throws java.sql.SQLException {
        
        String sql = "SELECT department_id, department_name FROM department WHERE department_name = ?";
        java.sql.PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, departmentName);
        java.sql.ResultSet rs = pstmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("department_id");
            return id;
        }
        
        // Try case-insensitive match
        sql = "SELECT department_id, department_name FROM department WHERE LOWER(department_name) = LOWER(?)";
        pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, departmentName);
        rs = pstmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("department_id");
            return id;
        }
        
        // Try LIKE match
        sql = "SELECT department_id, department_name FROM department WHERE department_name LIKE ?";
        pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, "%" + departmentName + "%");
        rs = pstmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("department_id");
            String actualName = rs.getString("department_name");
            return id;
        }
        
        java.sql.Statement stmt = conn.createStatement();
        rs = stmt.executeQuery("SELECT department_id, department_name FROM department");
        while (rs.next()) {
            System.out.println("   ID: " + rs.getInt("department_id") + " = '" + rs.getString("department_name") + "'");
        }
        
        throw new IllegalArgumentException("Department not found: " + departmentName);
    }
    
    /**
     * Helper method to get position ID from database - case insensitive with fallback
     */
    private int getPositionId(java.sql.Connection conn, String positionName) throws java.sql.SQLException {
        String sql = "SELECT position_id, position_name FROM job_position WHERE position_name = ?";
        java.sql.PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, positionName);
        java.sql.ResultSet rs = pstmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("position_id");
            return id;
        }
        
        // Try case-insensitive match
        sql = "SELECT position_id, position_name FROM job_position WHERE LOWER(position_name) = LOWER(?)";
        pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, positionName);
        rs = pstmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("position_id");
            return id;
        }
        
        // Try LIKE match for partial matches
        sql = "SELECT position_id, position_name FROM job_position WHERE position_name LIKE ?";
        pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, "%" + positionName + "%");
        rs = pstmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("position_id");
            String actualName = rs.getString("position_name");
            return id;
        }
        
        java.sql.Statement stmt = conn.createStatement();
        rs = stmt.executeQuery("SELECT position_id, position_name FROM job_position");
        while (rs.next()) {
            System.out.println("   ID: " + rs.getInt("position_id") + " = '" + rs.getString("position_name") + "'");
        }
        
        throw new IllegalArgumentException("Position not found: " + positionName);
    }
    
    /**
     * Helper method to get status ID from database
     */
    private int getStatusId(java.sql.Connection conn, String statusName) throws java.sql.SQLException {
        String sql = "SELECT status_id FROM employment_status WHERE status_name = ?";
        java.sql.PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, statusName);
        java.sql.ResultSet rs = pstmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("status_id");
        }
        throw new IllegalArgumentException("Status not found: " + statusName);
    }
    
    /**
     * Helper method to auto-generate Employee ID (integer for auto-increment)
     */
    private int generateEmployeeId(java.sql.Connection conn) throws java.sql.SQLException {
        String sql = "SELECT MAX(emp_id) as max_id FROM employee";
        java.sql.Statement stmt = conn.createStatement();
        java.sql.ResultSet rs = stmt.executeQuery(sql);
        int nextId = 1;
        if (rs.next()) {
            nextId = rs.getInt("max_id") + 1;
        }
        return nextId;
    }
    
    
    private LocalDate parseDateField(javafx.scene.control.TextField tf) {
        String text = tf.getText() == null ? "" : tf.getText().trim();
        if (text.isEmpty()) return null;
        try { return LocalDate.parse(text, java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")); }
        catch (Exception e) { return null; }
    }

    /**
     * Custom Date Picker with Year Range -> Year -> Month -> Date cascade
     * Opens a popup showing year ranges first, then expands to months, then dates
     */
    private void showCustomDatePicker(javafx.scene.control.TextField targetField, javafx.stage.Window owner) {
        Stage pickerStage = new Stage();
        pickerStage.initOwner(owner);
        pickerStage.initModality(Modality.APPLICATION_MODAL);
        pickerStage.setTitle("Select Date");
        pickerStage.setWidth(320);
        pickerStage.setResizable(true);
        
        VBox layout = new VBox(10);
        layout.setPadding(new Insets(15));
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setStyle("-fx-background-color: white;");
        
        Label titleLabel = new Label("Select Year Range");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        titleLabel.setTextFill(Color.web("#2c3e50"));
        
        HBox navBox = new HBox(10);
        navBox.setAlignment(Pos.CENTER);
        
        Button prevBtn = new Button("◀");
        prevBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10;");
        
        Label rangeLabel = new Label("");
        rangeLabel.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 14));
        
        Button nextBtn = new Button("▶");
        nextBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10;");
        
        navBox.getChildren().addAll(prevBtn, rangeLabel, nextBtn);
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setAlignment(Pos.CENTER);
        
        layout.getChildren().addAll(titleLabel, navBox, grid);
        
        // State variables stored in arrays for mutability in lambdas
        final int[] currentRangeStart = {2000};
        final int[] selectedYear = {0};
        final int[] selectedMonth = {0};
        final String[] viewMode = {"RANGE"}; // RANGE, YEARS, MONTHS, DAYS
        
        // Use array to hold the Consumer reference for recursive lambda
        @SuppressWarnings("unchecked")
        final java.util.function.Consumer<String>[] updateGrid = new java.util.function.Consumer[1];
        
        updateGrid[0] = (mode) -> {
            grid.getChildren().clear();
            viewMode[0] = mode;
            
            if ("RANGE".equals(mode)) {
                pickerStage.setHeight(280);
                titleLabel.setText("Select Year Range");
                rangeLabel.setText(currentRangeStart[0] + " - " + (currentRangeStart[0] + 9));
                
                // Show 6 year ranges (each 10 years)
                for (int i = 0; i < 6; i++) {
                    int start = currentRangeStart[0] + (i * 10);
                    int end = start + 9;
                    Button rangeBtn = new Button(start + " - " + end);
                    rangeBtn.setPrefWidth(140);
                    rangeBtn.setPrefHeight(40);
                    rangeBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-background-radius: 5;");
                    rangeBtn.setOnAction(e -> {
                        currentRangeStart[0] = start;
                        updateGrid[0].accept("YEARS");
                    });
                    grid.add(rangeBtn, i % 2, i / 2);
                }
            } else if ("YEARS".equals(mode)) {
                pickerStage.setHeight(320);
                titleLabel.setText("Select Year");
                rangeLabel.setText(currentRangeStart[0] + " - " + (currentRangeStart[0] + 9));
                
                for (int i = 0; i < 10; i++) {
                    int year = currentRangeStart[0] + i;
                    Button yearBtn = new Button(String.valueOf(year));
                    yearBtn.setPrefWidth(80);
                    yearBtn.setPrefHeight(40);
                    yearBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-background-radius: 5;");
                    yearBtn.setOnAction(e -> {
                        selectedYear[0] = year;
                        updateGrid[0].accept("MONTHS");
                    });
                    grid.add(yearBtn, i % 3, i / 3);
                }
                
                Button backBtn = new Button("← Back");
                backBtn.setPrefWidth(80);
                backBtn.setPrefHeight(40);
                backBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
                backBtn.setOnAction(e -> updateGrid[0].accept("RANGE"));
                grid.add(backBtn, 1, 4);
            } else if ("MONTHS".equals(mode)) {
                titleLabel.setText("Select Month (" + selectedYear[0] + ")");
                rangeLabel.setText("");
                
                String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
                for (int i = 0; i < 12; i++) {
                    final int month = i + 1;
                    Button monthBtn = new Button(months[i]);
                    monthBtn.setPrefWidth(80);
                    monthBtn.setPrefHeight(40);
                    monthBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-background-radius: 5;");
                    monthBtn.setOnAction(e -> {
                        selectedMonth[0] = month;
                        updateGrid[0].accept("DAYS");
                    });
                    grid.add(monthBtn, i % 3, i / 3);
                }
                
                Button backBtn = new Button("← Back");
                backBtn.setPrefWidth(80);
                backBtn.setPrefHeight(40);
                backBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
                backBtn.setOnAction(e -> updateGrid[0].accept("YEARS"));
                grid.add(backBtn, 1, 4);
            } else if ("DAYS".equals(mode)) {
                titleLabel.setText("Select Day (" + selectedYear[0] + "-" + String.format("%02d", selectedMonth[0]) + ")");
                rangeLabel.setText("");

                java.time.YearMonth yearMonth = java.time.YearMonth.of(selectedYear[0], selectedMonth[0]);
                int daysInMonth = yearMonth.lengthOfMonth();
                // Compute rows needed and resize window so no dates are clipped
                java.time.LocalDate firstDayTmp = java.time.LocalDate.of(selectedYear[0], selectedMonth[0], 1);
                int startColTmp = firstDayTmp.getDayOfWeek().getValue() % 7;
                int calRows = (int) Math.ceil((startColTmp + daysInMonth) / 7.0);
                // header(row 0) + calRows of day-btns + back-btn row
                // each btn row ≈ 35px, vgap=10, plus title/nav/padding ≈ 130px
                pickerStage.setHeight(130 + (calRows + 2) * 45 + 20);
                
                String[] dayHeaders = {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
                for (int i = 0; i < 7; i++) {
                    Label dayLabel = new Label(dayHeaders[i]);
                    dayLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
                    dayLabel.setTextFill(Color.web("#6c757d"));
                    dayLabel.setPrefWidth(35);
                    dayLabel.setAlignment(Pos.CENTER);
                    grid.add(dayLabel, i, 0);
                }
                
                java.time.LocalDate firstDay = java.time.LocalDate.of(selectedYear[0], selectedMonth[0], 1);
                int startDayOfWeek = firstDay.getDayOfWeek().getValue() % 7;
                
                int row = 1;
                int col = startDayOfWeek;
                for (int day = 1; day <= daysInMonth; day++) {
                    final int selectedDay = day;
                    Button dayBtn = new Button(String.valueOf(day));
                    dayBtn.setPrefWidth(35);
                    dayBtn.setPrefHeight(35);
                    dayBtn.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 3; -fx-background-radius: 3; -fx-padding: 5;");
                    dayBtn.setOnAction(e -> {
                        java.time.LocalDate selectedDate = java.time.LocalDate.of(selectedYear[0], selectedMonth[0], selectedDay);
                        targetField.setText(selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")));
                        pickerStage.close();
                    });
                    grid.add(dayBtn, col, row);
                    col++;
                    if (col > 6) {
                        col = 0;
                        row++;
                    }
                }
                
                Button backBtn = new Button("← Back");
                backBtn.setPrefWidth(100);
                backBtn.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
                backBtn.setOnAction(e -> updateGrid[0].accept("MONTHS"));
                grid.add(backBtn, 0, row + 1, 7, 1);
            }
        };
        
        // Navigation button handlers
        prevBtn.setOnAction(e -> {
            if ("RANGE".equals(viewMode[0])) {
                currentRangeStart[0] -= 60;
                updateGrid[0].accept("RANGE");
            } else if ("YEARS".equals(viewMode[0])) {
                currentRangeStart[0] -= 10;
                updateGrid[0].accept("YEARS");
            }
        });
        
        nextBtn.setOnAction(e -> {
            if ("RANGE".equals(viewMode[0])) {
                currentRangeStart[0] += 60;
                updateGrid[0].accept("RANGE");
            } else if ("YEARS".equals(viewMode[0])) {
                currentRangeStart[0] += 10;
                updateGrid[0].accept("YEARS");
            }
        });
        
        updateGrid[0].accept("RANGE");
        
        Scene scene = new Scene(layout);
        pickerStage.setScene(scene);
        pickerStage.show();
    }
    
    /**
     * Payroll Processing view (in-tab), with back button to Finance dashboard.
     * Implements comprehensive payroll calculations with actual attendance data,
     * SSS brackets, PhilHealth, Pag-IBIG, and progressive tax deductions.
     */
    protected VBox createPayrollProcessingView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color: #f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Payroll Processing & Calculation", "#3b82f6");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createFinanceDepartmentDashboard()));
        
        HBox periodBox = new HBox(15);
        periodBox.setAlignment(Pos.CENTER_LEFT);
        periodBox.setPadding(new Insets(10, 0, 10, 0));
        
        Label periodLabel = new Label("Payroll Period:");
        periodLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        
        DatePicker startDatePicker = new DatePicker(LocalDate.now().withDayOfMonth(1));
        startDatePicker.setPromptText("Start Date");
        
        DatePicker endDatePicker = new DatePicker(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()));
        endDatePicker.setPromptText("End Date");
        
        Button generateBtn = new Button("Generate Payroll");
        generateBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5;");
        
        Button saveBtn = new Button("Save to Database");
        saveBtn.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 25; -fx-background-radius: 5;");
        saveBtn.setDisable(true);
        
        periodBox.getChildren().addAll(periodLabel, startDatePicker, new Label("to"), endDatePicker, generateBtn, saveBtn);
        
        HBox summaryBox = new HBox(15);
        summaryBox.setAlignment(Pos.CENTER);
        summaryBox.setPadding(new Insets(10, 0, 10, 0));
        
        VBox totalEmployeesCard = createPayrollSummaryCard("Total Employees", "0", "#3b82f6");
        VBox grossPayrollCard = createPayrollSummaryCard("Gross Payroll", "₱0.00", "#22c55e");
        VBox totalDeductionsCard = createPayrollSummaryCard("Total Deductions", "₱0.00", "#dc2626");
        VBox netPayrollCard = createPayrollSummaryCard("Net Payroll", "₱0.00", "#008080");
        
        summaryBox.getChildren().addAll(totalEmployeesCard, grossPayrollCard, totalDeductionsCard, netPayrollCard);
        
        // Payroll Results Table with comprehensive columns
        TableView<PayrollResultData> payrollTable = new TableView<>();
        payrollTable.setPrefHeight(450);
        payrollTable.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #cbd5e1; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 8; " +
            "-fx-background-radius: 8; " +
            "-fx-table-cell-border-color: #e2e8f0;"
        );
        payrollTable.setSelectionModel(null);
        
        // Define columns in logical order matching Hopya's bulk payslip generation
        
        // Basic Information
        TableColumn<PayrollResultData, String> payslipCol = new TableColumn<>("Payslip No");
        payslipCol.setPrefWidth(100);
        payslipCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().payslipNo));
        payslipCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> empIdCol = new TableColumn<>("Emp ID");
        empIdCol.setPrefWidth(70);
        empIdCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().employeeId));
        empIdCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> nameCol = new TableColumn<>("Employee Name");
        nameCol.setPrefWidth(140);
        nameCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().employeeName));
        
        // Salary Information
        TableColumn<PayrollResultData, String> basicSalaryCol = new TableColumn<>("Monthly Salary");
        basicSalaryCol.setPrefWidth(110);
        basicSalaryCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().basicPay)));
        basicSalaryCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> dailyRateCol = new TableColumn<>("Daily Rate");
        dailyRateCol.setPrefWidth(90);
        dailyRateCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().dailyRate)));
        dailyRateCol.setStyle("-fx-alignment: CENTER;");
        
        // Attendance
        TableColumn<PayrollResultData, String> daysCol = new TableColumn<>("Days Worked");
        daysCol.setPrefWidth(90);
        daysCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.valueOf(d.getValue().daysWorked)));
        daysCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> otCol = new TableColumn<>("OT Hrs");
        otCol.setPrefWidth(70);
        otCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("%.2f", d.getValue().overtimeHours)));
        otCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> grossCol = new TableColumn<>("Gross Income");
        grossCol.setPrefWidth(110);
        grossCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().grossIncome)));
        grossCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");
        
        // Benefits Section
        TableColumn<PayrollResultData, String> riceCol = new TableColumn<>("Rice Subsidy");
        riceCol.setPrefWidth(100);
        riceCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().riceSubsidy)));
        riceCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> phoneCol = new TableColumn<>("Phone Allow.");
        phoneCol.setPrefWidth(100);
        phoneCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().phoneAllowance)));
        phoneCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> clothingCol = new TableColumn<>("Clothing Allow.");
        clothingCol.setPrefWidth(110);
        clothingCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().clothingAllowance)));
        clothingCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> totalBenefitsCol = new TableColumn<>("Total Benefits");
        totalBenefitsCol.setPrefWidth(110);
        totalBenefitsCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().totalBenefits)));
        totalBenefitsCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-text-fill: #059669;");
        
        // Deductions Section
        TableColumn<PayrollResultData, String> sssCol = new TableColumn<>("SSS");
        sssCol.setPrefWidth(90);
        sssCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().sssDeduction)));
        sssCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> philCol = new TableColumn<>("PhilHealth");
        philCol.setPrefWidth(90);
        philCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().philhealthDeduction)));
        philCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> pagibigCol = new TableColumn<>("Pag-IBIG");
        pagibigCol.setPrefWidth(90);
        pagibigCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().pagibigDeduction)));
        pagibigCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> taxCol = new TableColumn<>("Withholding Tax");
        taxCol.setPrefWidth(120);
        taxCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().taxDeduction)));
        taxCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollResultData, String> deductCol = new TableColumn<>("Total Deductions");
        deductCol.setPrefWidth(130);
        deductCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().totalDeductions)));
        deductCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-text-fill: #dc2626;");
        
        // Net Pay
        TableColumn<PayrollResultData, String> netCol = new TableColumn<>("Net Pay");
        netCol.setPrefWidth(120);
        netCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(String.format("₱%.2f", d.getValue().netIncome)));
        netCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1e40af;");
        
        // Metadata
        TableColumn<PayrollResultData, String> statusCol = new TableColumn<>("Status");
        statusCol.setPrefWidth(80);
        statusCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().status));
        statusCol.setCellFactory(col -> new javafx.scene.control.TableCell<PayrollResultData, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    if ("Saved".equals(status)) {
                        setStyle("-fx-text-fill: #22c55e; -fx-font-weight: bold; -fx-alignment: CENTER;");
                    } else {
                        setStyle("-fx-text-fill: #f59e0b; -fx-alignment: CENTER;");
                    }
                }
            }
        });
        
        TableColumn<PayrollResultData, String> generatedByCol = new TableColumn<>("Generated By");
        generatedByCol.setPrefWidth(120);
        generatedByCol.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().generatedBy));
        generatedByCol.setStyle("-fx-alignment: CENTER;");
        
        payrollTable.getColumns().addAll(payslipCol, empIdCol, nameCol, basicSalaryCol, dailyRateCol, 
            daysCol, otCol, grossCol, riceCol, phoneCol, clothingCol, totalBenefitsCol,
            sssCol, philCol, pagibigCol, taxCol, deductCol, netCol, statusCol, generatedByCol);
        
        VBox emptyState = new VBox(12);
        emptyState.setAlignment(Pos.CENTER);
        emptyState.setPadding(new Insets(40));
        ImageView emptyIcon = AppIcons.MONEY.toImageView(48);
        Label emptyText = new Label("No payroll data generated");
        emptyText.setFont(Font.font("Segoe UI", 14));
        emptyText.setTextFill(Color.web("#64748b"));
        Label emptyHint = new Label("Select a payroll period and click 'Generate Payroll' to calculate employee salaries with actual attendance data");
        emptyHint.setFont(Font.font("Segoe UI", 12));
        emptyHint.setTextFill(Color.web("#94a3b8"));
        emptyState.getChildren().addAll(emptyIcon, emptyText, emptyHint);
        payrollTable.setPlaceholder(emptyState);
        
        java.util.List<PayrollResultData> payrollResults = new java.util.ArrayList<>();
        
        // Generate Payroll Button Handler - Using Hopya's bulk generation logic
        generateBtn.setOnAction(e -> {
            LocalDate startDate = startDatePicker.getValue();
            LocalDate endDate = endDatePicker.getValue();
            
            if (startDate == null || endDate == null) {
                showAlert("Validation Error", "Please select both start and end dates.");
                return;
            }
            
            if (endDate.isBefore(startDate)) {
                showAlert("Validation Error", "End date cannot be before start date.");
                return;
            }
            
            payrollTable.getItems().clear();
            payrollResults.clear();
            generateBtn.setDisable(true);
            
            try {
                com.motorph.payroll.database.IDatabaseConnection db = 
                    com.motorph.payroll.database.MySQLDatabaseConnection.getInstance();
                
                java.util.List<java.util.Map<String, Object>> employeeData =
                    db.getEmployeeDataForPayroll(startDate, endDate);
                
                double totalGross = 0.0;
                double totalDeduct = 0.0;
                double totalNet = 0.0;
                
                for (java.util.Map<String, Object> emp : employeeData) {
                    // Use exact same field names as Hopya's getEmployeeDataForPayroll
                    String empId = emp.get("emp_id").toString();
                    String employeeName = emp.get("employee_name") != null ? emp.get("employee_name").toString() : "";
                    double basicPay = ((Number) emp.getOrDefault("basic_salary", 0.0)).doubleValue();
                    double riceSubsidy = ((Number) emp.getOrDefault("rice_subsidy", 0.0)).doubleValue();
                    double phoneAllowance = ((Number) emp.getOrDefault("phone_allowance", 0.0)).doubleValue();
                    double clothingAllowance = ((Number) emp.getOrDefault("clothing_allowance", 0.0)).doubleValue();
                    
                    // Generate payslip number (format: day-startDate)
                    String payslipNo = String.format("%d-%s", endDate.getDayOfMonth(), startDate.toString());
                    
                    // Get actual attendance data (from Hopya implementation)
                    int actualDaysWorked = db.getActualDaysWorked(empId, startDate, endDate);
                    double overtimeHours = db.getActualOvertimeHours(empId, startDate, endDate);
                    int lateMinutes = db.getActualLateMinutes(empId, startDate, endDate);
                    
                    // Calculate payroll using Hopya's formulas
                    double dailyRate = basicPay / 30;
                    double basicIncome = actualDaysWorked * dailyRate;
                    double overtimeIncome = payrollService.calculateOvertimePay(basicPay, overtimeHours);
                    double holidayPay = payrollService.calculateHolidayPay(empId, startDate, endDate, dailyRate);
                    
                    double totalBenefits = 0.0;
                    double grossIncome = 0.0;
                    double sssDeduction = 0.0;
                    double philhealthDeduction = 0.0;
                    double pagibigDeduction = 0.0;
                    double lateDeduction = 0.0;
                    double taxDeduction = 0.0;
                    double totalDeductions = 0.0;
                    double netIncome = 0.0;
                    
                    if (actualDaysWorked > 0) {
                        totalBenefits = riceSubsidy + phoneAllowance + clothingAllowance;
                        grossIncome = basicIncome + overtimeIncome + holidayPay + totalBenefits;

                        sssDeduction = payrollService.calculateSSSDeduction(basicPay);
                        philhealthDeduction = payrollService.calculatePhilHealthDeduction(basicPay);
                        pagibigDeduction = payrollService.calculatePagIbigDeduction(basicPay);
                        lateDeduction = payrollService.calculateLateDeduction(basicPay, lateMinutes);

                        double taxableIncome = grossIncome - sssDeduction - philhealthDeduction - pagibigDeduction;
                        taxDeduction = payrollService.calculateTaxDeduction(taxableIncome);
                        
                        totalDeductions = sssDeduction + philhealthDeduction + pagibigDeduction + taxDeduction + lateDeduction;
                        netIncome = grossIncome - totalDeductions;
                    }
                    
                    PayrollResultData result = new PayrollResultData(
                        empId, employeeName, payslipNo, basicPay, dailyRate, actualDaysWorked,
                        overtimeHours, grossIncome, riceSubsidy, phoneAllowance, clothingAllowance, totalBenefits,
                        sssDeduction, philhealthDeduction, pagibigDeduction, taxDeduction, 
                        totalDeductions, netIncome, "Preview", currentUser.getFullName()
                    );
                    
                    payrollResults.add(result);
                    payrollTable.getItems().add(result);
                    
                    totalGross += grossIncome;
                    totalDeduct += totalDeductions;
                    totalNet += netIncome;
                }
                
                // Update summary cards - fix structure mismatch
                VBox totalEmployeesContent = (VBox) totalEmployeesCard.getChildren().get(0);
                VBox grossPayrollContent = (VBox) grossPayrollCard.getChildren().get(0);
                VBox totalDeductionsContent = (VBox) totalDeductionsCard.getChildren().get(0);
                VBox netPayrollContent = (VBox) netPayrollCard.getChildren().get(0);
                
                ((Label) totalEmployeesContent.getChildren().get(1)).setText(String.valueOf(employeeData.size()));
                ((Label) grossPayrollContent.getChildren().get(1)).setText(String.format("₱%,.2f", totalGross));
                ((Label) totalDeductionsContent.getChildren().get(1)).setText(String.format("₱%,.2f", totalDeduct));
                ((Label) netPayrollContent.getChildren().get(1)).setText(String.format("₱%,.2f", totalNet));
                
                saveBtn.setDisable(false);
                generateBtn.setDisable(false);
                
                showAlert("Success", String.format("Payroll preview generated!\n\nEmployees: %d\nGross: ₱%,.2f\nDeductions: ₱%,.2f\nNet: ₱%,.2f\n\nReview and click 'Save to Database' to commit.", 
                    employeeData.size(), totalGross, totalDeduct, totalNet));
                
            } catch (Exception ex) {
                showAlert("Error", "Failed to generate payroll: " + ex.getMessage());
                System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                generateBtn.setDisable(false);
            }
        });
        
        // Save to Database Button Handler - Using Hopya's save logic
        saveBtn.setOnAction(e -> {
            if (payrollResults.isEmpty()) {
                showAlert("No Data", "Please generate payroll first before saving.");
                return;
            }
            
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirm Save");
            confirmAlert.setHeaderText("Save Payroll to Database");
            confirmAlert.setContentText("Save " + payrollResults.size() + " payroll records to database?");
            
            java.util.Optional<ButtonType> result = confirmAlert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                try {
                    LocalDate startDate = startDatePicker.getValue();
                    LocalDate endDate = endDatePicker.getValue();

                    // Convert UI objects to neutral map format for the service layer
                    java.util.List<java.util.Map<String, Object>> records = new java.util.ArrayList<>();
                    for (PayrollResultData pr : payrollResults) {
                        java.util.Map<String, Object> m = new java.util.HashMap<>();
                        m.put("employeeId",        pr.employeeId);
                        m.put("employeeName",      pr.employeeName);
                        m.put("payslipNo",         pr.payslipNo);
                        m.put("basicPay",          pr.basicPay);
                        m.put("dailyRate",         pr.dailyRate);
                        m.put("daysWorked",        pr.daysWorked);
                        m.put("overtimeHours",     pr.overtimeHours);
                        m.put("grossIncome",       pr.grossIncome);
                        m.put("riceSubsidy",       pr.riceSubsidy);
                        m.put("phoneAllowance",    pr.phoneAllowance);
                        m.put("clothingAllowance", pr.clothingAllowance);
                        m.put("totalBenefits",     pr.totalBenefits);
                        m.put("sssDeduction",      pr.sssDeduction);
                        m.put("philhealthDeduction", pr.philhealthDeduction);
                        m.put("pagibigDeduction",  pr.pagibigDeduction);
                        m.put("taxDeduction",      pr.taxDeduction);
                        m.put("totalDeductions",   pr.totalDeductions);
                        m.put("netIncome",         pr.netIncome);
                        m.put("generatedBy",       pr.generatedBy);
                        records.add(m);
                    }

                    boolean saved = com.motorph.payroll.service.DashboardDataService
                        .savePayrollTransactions(startDate, endDate, records);

                    if (saved) {
                        for (PayrollResultData pr : payrollResults) pr.status = "Saved";
                        payrollTable.refresh();
                        saveBtn.setDisable(true);
                        showAlert("✅ Success!", "Payroll saved successfully!\n\n" +
                            payrollResults.size() + " employee records saved to database.");
                    } else {
                        showAlert("Error", "Failed to save payroll. Please try again.");
                    }
                } catch (Exception ex) {
                    showAlert("Error", "Failed to save payroll: " + ex.getMessage());
                    System.err.println("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
        });
        
        layout.getChildren().addAll(header, periodBox, summaryBox, payrollTable);
        return layout;
    }
    
    /**
     * Data class for payroll results (from Hopya)
     */
    protected static class PayrollResultData {
        String employeeId;
        String employeeName;
        String payslipNo;
        double basicPay;
        double dailyRate;
        int daysWorked;
        double overtimeHours;
        double grossIncome;
        double riceSubsidy;
        double phoneAllowance;
        double clothingAllowance;
        double totalBenefits;
        double sssDeduction;
        double philhealthDeduction;
        double pagibigDeduction;
        double taxDeduction;
        double totalDeductions;
        double netIncome;
        String status;
        String generatedBy;
        
        PayrollResultData(String employeeId, String employeeName, String payslipNo, double basicPay, 
                         double dailyRate, int daysWorked, double overtimeHours, double grossIncome,
                         double riceSubsidy, double phoneAllowance, double clothingAllowance, double totalBenefits,
                         double sssDeduction, double philhealthDeduction, double pagibigDeduction, 
                         double taxDeduction, double totalDeductions, double netIncome, 
                         String status, String generatedBy) {
            this.employeeId = employeeId;
            this.employeeName = employeeName;
            this.payslipNo = payslipNo;
            this.basicPay = basicPay;
            this.dailyRate = dailyRate;
            this.daysWorked = daysWorked;
            this.overtimeHours = overtimeHours;
            this.grossIncome = grossIncome;
            this.riceSubsidy = riceSubsidy;
            this.phoneAllowance = phoneAllowance;
            this.clothingAllowance = clothingAllowance;
            this.totalBenefits = totalBenefits;
            this.sssDeduction = sssDeduction;
            this.philhealthDeduction = philhealthDeduction;
            this.pagibigDeduction = pagibigDeduction;
            this.taxDeduction = taxDeduction;
            this.totalDeductions = totalDeductions;
            this.netIncome = netIncome;
            this.status = status;
            this.generatedBy = generatedBy;
        }
    }
    
    /**
     * Create a summary card for payroll dashboard
     */
    private VBox createPayrollSummaryCard(String title, String value, String color) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(20));
        card.setStyle(
            "-fx-background-color: white; " +
            "-fx-background-radius: 10; " +
            "-fx-border-color: " + color + "; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 10; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);"
        );
        card.setPrefWidth(250);
        card.setAlignment(Pos.CENTER);
        
        VBox content = new VBox(5);
        content.setAlignment(Pos.CENTER);
        
        Label titleLbl = new Label(title);
        titleLbl.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 12));
        titleLbl.setTextFill(Color.web("#64748b"));
        
        Label valueLbl = new Label(value);
        valueLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        valueLbl.setTextFill(Color.web(color));
        
        content.getChildren().addAll(titleLbl, valueLbl);
        card.getChildren().add(content);
        
        return card;
    }
    
    /**
     * Financial Reports: Payroll Monthly Summary Report.
     * Style mirrors Hopya Monthly Summary Report tab.
     * Grouped column headers: SSS / PhilHealth / Pag-IBIG / BIR.
     */
    @SuppressWarnings("unchecked")
    protected VBox createFinancialReportsView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #f5f7fa;");

        HBox headerRow = createStandardHeader(
            "Back to Dashboard", "Payroll Management — Monthly Summary Report", "#8b5cf6");
        ((Button) headerRow.getChildren().get(0))
            .setOnAction(e -> navigateInCurrentTab(createFinanceDepartmentDashboard()));

        // Year + Month selectors (mirrors Hopya GridPane layout)
        Label lblYear = new Label("Year:"); lblYear.setStyle("-fx-font-weight:bold;");
        Label lblMonth= new Label("Month:"); lblMonth.setStyle("-fx-font-weight:bold;");
        ComboBox<Integer> yearBox = new ComboBox<>();
        for (int y = 2020; y <= 2030; y++) yearBox.getItems().add(y);
        yearBox.setValue(LocalDate.now().getYear()); yearBox.setPrefWidth(150);
        ComboBox<String> monthBox = new ComboBox<>();
        String[] moNames = {"January","February","March","April","May","June",
                            "July","August","September","October","November","December"};
        monthBox.getItems().addAll(moNames);
        monthBox.setValue(moNames[LocalDate.now().getMonthValue()-1]); monthBox.setPrefWidth(150);
        
        // Department filter - only show to HR/Finance users
        Label lblDept = new Label("Department:"); lblDept.setStyle("-fx-font-weight:bold;");
        ComboBox<String> deptBox = new ComboBox<>();
        deptBox.getItems().add("All Departments");
        try {
            java.util.List<String> depts = com.motorph.payroll.service.DashboardDataService.getDepartmentNames();
            if (depts != null) deptBox.getItems().addAll(depts);
        } catch (Exception ex) { /* ignore */ }
        deptBox.setValue("All Departments"); deptBox.setPrefWidth(180);
        
        // Hide department filter for regular employees (context-based reporting)
        if (!currentUser.canViewAllReports() && !currentUser.canAccessHRFeatures() && !currentUser.canAccessFinanceFeatures()) {
            lblDept.setVisible(false);
            deptBox.setVisible(false);
        }
        
        Button generateBtn = new Button("Generate Report");
        generateBtn.setStyle("-fx-background-color:#e74c3c;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:10 20;-fx-background-radius:4;");
        javafx.scene.layout.GridPane periodGrid = new javafx.scene.layout.GridPane();
        periodGrid.setHgap(20); periodGrid.setVgap(15);
        periodGrid.add(lblYear,0,0); periodGrid.add(yearBox,1,0);
        periodGrid.add(lblMonth,2,0); periodGrid.add(monthBox,3,0);
        periodGrid.add(lblDept,0,1); periodGrid.add(deptBox,1,1);
        periodGrid.add(generateBtn,3,2);


        // Table with nested / grouped column headers
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-font-size:12px; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5; -fx-focus-color: transparent; -fx-faint-focus-color: transparent; -fx-focused-mark-color: transparent; -fx-focus-traversable: false;");
        table.setMinHeight(300);

        // Plain leaf columns (idx 0-4)
        TableColumn<String[],String> cEmpNo = mkRptCol("Employee No",0,95);
        TableColumn<String[],String> cName  = mkRptCol("Employee Full Name",1,195);
        TableColumn<String[],String> cPos   = mkRptCol("Position",2,155);
        TableColumn<String[],String> cDept  = mkRptCol("Department",3,130);
        TableColumn<String[],String> cGross = mkRptCol("Gross Income",4,130);

        // SOCIAL SECURITY SYSTEM group (idx 5,6)
        TableColumn<String[],String> gSSS = new TableColumn<>("SOCIAL SECURITY SYSTEM");
        gSSS.getColumns().addAll(mkRptCol("Social Security No.",5,150), mkRptCol("Social Security Contribution",6,180));

        // PHILHEALTH group (idx 7,8)
        TableColumn<String[],String> gPH = new TableColumn<>("PHILHEALTH");
        gPH.getColumns().addAll(mkRptCol("Philhealth No.",7,145), mkRptCol("Philhealth Contribution",8,165));

        // PAG-IBIG group (idx 9,10)
        TableColumn<String[],String> gPI = new TableColumn<>("PAG-IBIG");
        gPI.getColumns().addAll(mkRptCol("Pag-ibig No.",9,135), mkRptCol("Pag-Ibig Contribution",10,155));

        // BIR group (idx 11,12)
        TableColumn<String[],String> gBIR = new TableColumn<>("BIR");
        gBIR.getColumns().addAll(mkRptCol("TIN",11,140), mkRptCol("Withholding Tax",12,145));

        TableColumn<String[],String> cNet = mkRptCol("Net Pay",13,130);
        table.getColumns().addAll(cEmpNo,cName,cPos,cDept,cGross,gSSS,gPH,gPI,gBIR,cNet);

        javafx.collections.ObservableList<String[]> tableData =
            javafx.collections.FXCollections.observableArrayList();
        table.setItems(tableData);

        // Remove inner ScrollPane to avoid double scrollbars - navigateInCurrentTab() already wraps content
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox reportSection = new VBox(5);
        reportSection.setStyle("-fx-background-color:white;-fx-border-color:#d1d5db;-fx-border-width:1;-fx-border-radius:4;-fx-padding:12;");
        Label rptLbl = new Label("Payroll Summary Report");
        rptLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        rptLbl.setPadding(new Insets(0,0,8,0));
        reportSection.getChildren().addAll(rptLbl, table);
        VBox.setVgrow(reportSection, Priority.ALWAYS);

        generateBtn.setOnAction(e -> {
            Integer yr = yearBox.getValue(); String mo = monthBox.getValue();
            String dept = deptBox.getValue();
            if (yr == null || mo == null) { showAlert("Validation","Select year and month."); return; }
            int month = java.time.Month.valueOf(mo.toUpperCase()).getValue();
            java.time.YearMonth ym = java.time.YearMonth.of(yr, month);
            LocalDate s = ym.atDay(1), en = ym.atEndOfMonth();
            
            // Context-based reporting: employees see only their data, HR/Finance see aggregated
            final String empIdFilter;
            final String finalDept;
            if (!currentUser.canViewAllReports() && !currentUser.canAccessHRFeatures() && !currentUser.canAccessFinanceFeatures()) {
                empIdFilter = currentUser.getEmployeeId();
                finalDept = null;
            } else {
                empIdFilter = null;
                finalDept = dept;
            }
            
            tableData.clear(); generateBtn.setDisable(true);
            new Thread(() -> {
                java.util.List<String[]> rows =
                    com.motorph.payroll.service.DashboardDataService.getPayrollSummaryReport(s, en, finalDept, empIdFilter);
                final int count = rows.size();
                Platform.runLater(() -> {
                    tableData.addAll(rows);
                    generateBtn.setDisable(false);
                    if (count == 0)
                        showAlert("No Data", "No payroll records found for " + mo + " " + yr +
                            (finalDept != null && !finalDept.equals("All Departments") ? " in " + finalDept : "") +
                            ".\n\nGenerate and save payroll first from Payroll Processing.");
                });
            }, "payroll-summary-report-loader").start();
        });

        Button exportPdfBtn2 = new Button("\u2b07  Export PDF");
        exportPdfBtn2.setStyle("-fx-background-color:#dc2626;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:6;");
        exportPdfBtn2.setOnAction(e -> {
            if (tableData.isEmpty()) { showAlert("No Data","Generate the report first."); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Save Payroll Summary PDF");
            fc.setInitialFileName("PayrollSummaryReport_" + monthBox.getValue() + "_" + yearBox.getValue() + ".pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files","*.pdf"));
            java.io.File pdfFile = fc.showSaveDialog(exportPdfBtn2.getScene().getWindow());
            if (pdfFile == null) return;

            java.util.List<java.util.Map<String, Object>> pdfRows = new java.util.ArrayList<>();
            for (String[] r : tableData) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("empId",                    r.length > 0  ? r[0]  : "");
                map.put("employeeName",             r.length > 1  ? r[1]  : "");
                map.put("position",                 r.length > 2  ? r[2]  : "");
                map.put("department",               r.length > 3  ? r[3]  : "");
                double sssContribution        = r.length > 6  ? parseDoubleSafe(r[6])  : 0.0;
                double philhealthContribution = r.length > 8  ? parseDoubleSafe(r[8])  : 0.0;
                double pagibigContribution    = r.length > 10 ? parseDoubleSafe(r[10]) : 0.0;
                double withholdingTax         = r.length > 12 ? parseDoubleSafe(r[12]) : 0.0;

                map.put("grossIncome",              r.length > 4  ? parseDoubleSafe(r[4])  : 0.0);
                map.put("sssNo",                    r.length > 5  ? r[5]  : "");
                map.put("sssContribution",          sssContribution);
                map.put("philhealthNo",             r.length > 7  ? r[7]  : "");
                map.put("philhealthContribution",   philhealthContribution);
                map.put("pagibigNo",                r.length > 9  ? r[9]  : "");
                map.put("pagibigContribution",      pagibigContribution);
                map.put("tin",                      r.length > 11 ? r[11] : "");
                map.put("withholdingTax",           withholdingTax);
                map.put("netPay",                   r.length > 13 ? parseDoubleSafe(r[13]) : 0.0);
                // Total deductions is the sum of the same four statutory components above —
                // computed once here and reused, instead of re-parsing the same currency
                // strings a second time for this field (the duplication a Week 8 reporting
                // review flagged: the same four values were being parsed twice).
                map.put("totalDeductions",          r.length > 13
                    ? sssContribution + philhealthContribution + pagibigContribution + withholdingTax
                    : 0.0);
                pdfRows.add(map);
            }
            String period = monthBox.getValue() + " " + yearBox.getValue();
            String selectedDeptForPdf = deptBox.getValue() != null ? deptBox.getValue() : "All Departments";
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generatePayrollSummaryPdf(pdfRows, period, selectedDeptForPdf, currentUser.getFullName(), pdfFile)) {
                showAlert("PDF Exported","Payroll summary report saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                showAlert("Export Failed","Could not generate the payroll summary PDF.");
            }
        });

        Button exportBtn = new Button("Export CSV");
        exportBtn.setStyle("-fx-background-color:#475569;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:5;");
        exportBtn.setOnAction(e -> {
            if (tableData.isEmpty()) { showAlert("No Data","Generate the report first."); return; }
            java.io.File csvFile = com.motorph.payroll.util.CsvExportService.chooseSaveFile(
                exportBtn.getScene().getWindow(), "Save Payroll Summary CSV",
                "PayrollSummaryReport_" + monthBox.getValue() + "_" + yearBox.getValue() + ".csv");
            if (csvFile == null) return;
            try {
                StringBuilder csv = new StringBuilder();
                csv.append("Employee No,Employee Name,Position,Department,Gross Income,SSS No,SSS Contribution,PhilHealth No,PhilHealth Contribution,Pag-IBIG No,Pag-IBIG Contribution,TIN,Withholding Tax,Net Pay\n");
                for (String[] r : tableData) {
                    for (int i = 0; i < r.length; i++) {
                        String cell = r[i];
                        // Fix scientific notation for ID fields (indices 5, 7, 9, 11)
                        if ((i == 5 || i == 7 || i == 9 || i == 11) && cell != null && !cell.isEmpty()) {
                            try {
                                // If it's a number, format it as a string to prevent scientific notation
                                double num = Double.parseDouble(cell);
                                if (num > 0 && (cell.contains("E") || cell.contains("e") || num > 1e9)) {
                                    cell = String.format("%.0f", num);
                                }
                            } catch (NumberFormatException ex) {
                                // Keep as is if not a number
                            }
                        }
                        // Remove peso symbol for CSV compatibility
                        if (cell != null) {
                            cell = cell.replace("\u20b1", "");
                        }
                        if (cell.contains(",") || cell.contains("\"") || cell.contains("\n"))
                            cell = "\"" + cell.replace("\"", "\"\"") + "\"";
                        csv.append(cell);
                        if (i < r.length - 1) csv.append(",");
                    }
                    csv.append("\n");
                }
                com.motorph.payroll.util.CsvExportService.writeCsvContent(csvFile, csv.toString());
                showAlert("CSV Exported","Payroll summary report saved to:\n" + csvFile.getAbsolutePath());
            } catch (java.nio.file.FileSystemException ex) {
                showAlert("Export Failed","File is in use by another program.\nPlease close the file (e.g., Excel) and try again.");
            } catch (Exception ex) {
                showAlert("Export Failed","Could not generate the payroll summary CSV: " + ex.getMessage());
            }
        });

        HBox bottomBar = new HBox(12, exportBtn, exportPdfBtn2);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        bottomBar.setPadding(new Insets(8,0,0,0));

        layout.getChildren().addAll(headerRow, periodGrid, reportSection, bottomBar);
        return layout;
    }

    private static double parseDoubleSafe(String s) {
        if (s == null || s.isEmpty()) return 0.0;
        try { return Double.parseDouble(s.replaceAll("[^\\d.\\-]", "")); }
        catch (NumberFormatException e) { return 0.0; }
    }

    /** Builds a String[]-backed leaf TableColumn for the payroll summary report. */
    private TableColumn<String[], String> mkRptCol(String header, int idx, double width) {
        TableColumn<String[], String> col = new TableColumn<>(header);
        col.setPrefWidth(width);
        col.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(
            cd.getValue() != null && idx < cd.getValue().length ? cd.getValue()[idx] : ""));
        return col;
    }

    /**
     * Attendance Timecard Report
     * Generates employee timecard PDF with attendance records
     */
    protected VBox createAttendanceTimecardView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #f5f7fa;");

        HBox headerRow = createStandardHeader(
            "Back to Dashboard", "Attendance — Employee Timecard", "#f59e0b");
        ((Button) headerRow.getChildren().get(0))
            .setOnAction(e -> navigateInCurrentTab(createFinanceDepartmentDashboard()));

        // Employee and date selection
        Label lblEmp = new Label("Employee ID:"); lblEmp.setStyle("-fx-font-weight:bold;");
        TextField empField = new TextField(); empField.setPrefWidth(120);
        empField.setPromptText("Enter Employee ID");
        
        Label lblStart = new Label("Start Date:"); lblStart.setStyle("-fx-font-weight:bold;");
        DatePicker startDate = new DatePicker(); startDate.setPrefWidth(150);
        startDate.setValue(LocalDate.now().withDayOfMonth(1));
        
        Label lblEnd = new Label("End Date:"); lblEnd.setStyle("-fx-font-weight:bold;");
        DatePicker endDate = new DatePicker(); endDate.setPrefWidth(150);
        endDate.setValue(LocalDate.now());
        
        Button generateBtn = new Button("Generate Timecard");
        generateBtn.setStyle("-fx-background-color:#f59e0b;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:10 20;-fx-background-radius:4;");
        
        javafx.scene.layout.GridPane filterGrid = new javafx.scene.layout.GridPane();
        filterGrid.setHgap(20); filterGrid.setVgap(15);
        filterGrid.add(lblEmp,0,0); filterGrid.add(empField,1,0);
        filterGrid.add(lblStart,2,0); filterGrid.add(startDate,3,0);
        filterGrid.add(lblEnd,4,0); filterGrid.add(endDate,5,0);
        filterGrid.add(generateBtn,5,1);

        // Table for preview
        TableView<String[]> table = new TableView<>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-font-size:11px; -fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-radius: 5;");
        table.setMinHeight(300);

        TableColumn<String[],String> cDate = mkRptCol("Date",5,80);
        TableColumn<String[],String> cDay = mkRptCol("Day",6,70);
        TableColumn<String[],String> cTimeIn = mkRptCol("Time In",7,70);
        TableColumn<String[],String> cBreakOut = mkRptCol("Break Out",8,70);
        TableColumn<String[],String> cBreakIn = mkRptCol("Break In",9,70);
        TableColumn<String[],String> cTimeOut = mkRptCol("Time Out",10,70);
        TableColumn<String[],String> cTotalHrs = mkRptCol("Total Hours",11,80);
        TableColumn<String[],String> cRemarks = mkRptCol("Remarks",12,70);
        table.getColumns().addAll(cDate,cDay,cTimeIn,cBreakOut,cBreakIn,cTimeOut,cTotalHrs,cRemarks);

        javafx.collections.ObservableList<String[]> tableData =
            javafx.collections.FXCollections.observableArrayList();
        table.setItems(tableData);

        VBox reportSection = new VBox(5);
        reportSection.setStyle("-fx-background-color:white;-fx-border-color:#d1d5db;-fx-border-width:1;-fx-border-radius:4;-fx-padding:12;");
        Label rptLbl = new Label("Attendance Timecard Preview");
        rptLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        rptLbl.setPadding(new Insets(0,0,8,0));
        reportSection.getChildren().addAll(rptLbl, table);
        VBox.setVgrow(reportSection, Priority.ALWAYS);

        generateBtn.setOnAction(e -> {
            String empId = empField.getText().trim();
            LocalDate s = startDate.getValue();
            LocalDate en = endDate.getValue();
            if (empId.isEmpty() || s == null || en == null) {
                showAlert("Validation","Enter Employee ID and select date range.");
                return;
            }
            tableData.clear(); generateBtn.setDisable(true);
            new Thread(() -> {
                java.util.List<String[]> rows =
                    com.motorph.payroll.service.DashboardDataService.getEmployeeTimecard(empId, s, en);
                final int count = rows.size();
                Platform.runLater(() -> {
                    tableData.addAll(rows);
                    generateBtn.setDisable(false);
                    if (count == 0)
                        showAlert("No Data", "No attendance records found for employee " + empId +
                            " from " + s + " to " + en + ".");
                });
            }, "attendance-timecard-loader").start();
        });

        // Clear button to reset form
        Button clearBtn = new Button("Clear");
        clearBtn.setStyle("-fx-background-color:#64748b;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:6;");
        clearBtn.setOnAction(e -> {
            empField.clear();
            startDate.setValue(LocalDate.now().withDayOfMonth(1));
            endDate.setValue(LocalDate.now());
            tableData.clear();
        });

        Button exportPdfBtn = new Button("\u2b07  Export PDF");
        exportPdfBtn.setStyle("-fx-background-color:#dc2626;-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:9 22;-fx-background-radius:6;");
        exportPdfBtn.setOnAction(e -> {
            if (tableData.isEmpty()) { showAlert("No Data","Generate the timecard first."); return; }
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Save Attendance Timecard");
            fc.setInitialFileName("AttendanceTimecard_" + empField.getText().trim() + ".pdf");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files","*.pdf"));
            java.io.File pdfFile = fc.showSaveDialog(exportPdfBtn.getScene().getWindow());
            if (pdfFile == null) return;

            java.util.List<java.util.Map<String, Object>> pdfRows = new java.util.ArrayList<>();
            for (String[] r : tableData) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("empId", r.length > 0 ? r[0] : "");
                map.put("employeeName", r.length > 1 ? r[1] : "");
                map.put("position", r.length > 2 ? r[2] : "");
                map.put("department", r.length > 3 ? r[3] : "");
                map.put("periodEndDate", r.length > 4 ? r[4] : "");
                map.put("date", r.length > 5 ? r[5] : "");
                map.put("day", r.length > 6 ? r[6] : "");
                map.put("timeIn", r.length > 7 ? r[7] : "");
                map.put("breakOut", r.length > 8 ? r[8] : "");
                map.put("breakIn", r.length > 9 ? r[9] : "");
                map.put("timeOut", r.length > 10 ? r[10] : "");
                map.put("totalHours", r.length > 11 ? r[11] : "");
                map.put("remarks", r.length > 12 ? r[12] : "");
                pdfRows.add(map);
            }
            com.motorph.payroll.service.ReportService rptSvc = new com.motorph.payroll.service.ReportService();
            if (rptSvc.generateAttendanceTimecardPdf(pdfRows, currentUser.getFullName(), pdfFile)) {
                showAlert("PDF Exported","Attendance timecard saved to:\n" + pdfFile.getAbsolutePath());
            } else {
                showAlert("Export Failed","Could not generate the attendance timecard PDF.");
            }
        });

        HBox bottomBar = new HBox(12, clearBtn, exportPdfBtn);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);
        bottomBar.setPadding(new Insets(8,0,0,0));

        layout.getChildren().addAll(headerRow, filterGrid, reportSection, bottomBar);
        return layout;
    }

    /**
     * Open Payroll Adjustments module
     * Allows authorized users to search, view, and delete payroll records
     * Supports filtering by department, individual employee, or company-wide
     */
    protected VBox createPayrollAdjustmentsView() {
        com.motorph.payroll.service.DashboardDataService.ensurePayslipGeneratedByColumn();

        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(28, 36, 28, 36));
        mainContainer.setStyle("-fx-background-color: #f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Payroll Adjustments", "#22c55e");
        Button backBtn = (Button) header.getChildren().get(0);
        backBtn.setOnAction(e -> navigateInCurrentTab(createFinanceDepartmentDashboard()));
        
        VBox filterPanel = new VBox(15);
        filterPanel.setPadding(new Insets(20));
        filterPanel.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);");
        
        Label filterTitle = new Label("Search & Filter Payroll Records");
        filterTitle.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 16));
        
        HBox filterRow1 = new HBox(15);
        filterRow1.setAlignment(Pos.CENTER_LEFT);
        
        Label scopeLabel = new Label("Scope:");
        scopeLabel.setMinWidth(80);
        ComboBox<String> scopeCombo = new ComboBox<>();
        scopeCombo.getItems().addAll("Company-Wide", "By Department", "By Employee");
        scopeCombo.setValue("Company-Wide");
        scopeCombo.setPrefWidth(180);
        
        Label deptLabel = new Label("Department:");
        deptLabel.setMinWidth(80);
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.setPrefWidth(200);
        deptCombo.setDisable(true);
        
        Label empLabel = new Label("Employee ID:");
        empLabel.setMinWidth(90);
        TextField empIdField = new TextField();
        empIdField.setPromptText("Enter Employee ID");
        empIdField.setPrefWidth(150);
        empIdField.setDisable(true);
        
        filterRow1.getChildren().addAll(scopeLabel, scopeCombo, deptLabel, deptCombo, empLabel, empIdField);
        
        HBox filterRow2 = new HBox(15);
        filterRow2.setAlignment(Pos.CENTER_LEFT);
        
        Label periodLabel = new Label("Period:");
        periodLabel.setMinWidth(80);
        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Start Date");
        startDatePicker.setPrefWidth(150);
        
        Label toLabel = new Label("to");
        DatePicker endDatePicker = new DatePicker();
        endDatePicker.setPromptText("End Date");
        endDatePicker.setPrefWidth(150);
        
        Button searchBtn = new Button("Search");
        searchBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20;");
        
        Button refreshBtn = new Button("Refresh");
        refreshBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 8 20;");
        
        filterRow2.getChildren().addAll(periodLabel, startDatePicker, toLabel, endDatePicker, searchBtn, refreshBtn);
        
        filterPanel.getChildren().addAll(filterTitle, filterRow1, filterRow2);
        
        scopeCombo.setOnAction(e -> {
            String scope = scopeCombo.getValue();
            deptCombo.setDisable(!"By Department".equals(scope));
            empIdField.setDisable(!"By Employee".equals(scope));
        });
        
        TableView<PayrollAdjustmentRecord> payrollTable = new TableView<>();
        payrollTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        payrollTable.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #e2e8f0; -fx-border-width: 1;" +
            "-fx-background-radius: 8; -fx-border-radius: 8;");
        payrollTable.setFixedCellSize(40);
        
        TableColumn<PayrollAdjustmentRecord, String> payslipNoCol = new TableColumn<>("Payslip No");
        payslipNoCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("payslipNo"));
        payslipNoCol.setMinWidth(110);
        
        TableColumn<PayrollAdjustmentRecord, String> empIdCol = new TableColumn<>("Emp ID");
        empIdCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("employeeId"));
        empIdCol.setMinWidth(70);
        empIdCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollAdjustmentRecord, String> nameCol = new TableColumn<>("Employee Name");
        nameCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("employeeName"));
        nameCol.setMinWidth(160);
        
        TableColumn<PayrollAdjustmentRecord, String> deptCol = new TableColumn<>("Department");
        deptCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("department"));
        deptCol.setMinWidth(130);
        
        TableColumn<PayrollAdjustmentRecord, String> periodCol = new TableColumn<>("Pay Period");
        periodCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("period"));
        periodCol.setMinWidth(140);
        periodCol.setStyle("-fx-alignment: CENTER;");
        
        TableColumn<PayrollAdjustmentRecord, Double> grossCol = new TableColumn<>("Gross Pay");
        grossCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("grossPay"));
        grossCol.setMinWidth(110);
        grossCol.setStyle("-fx-alignment: CENTER-RIGHT;");
        grossCol.setCellFactory(col -> new TableCell<PayrollAdjustmentRecord, Double>() {
            @Override
            protected void updateItem(Double amount, boolean empty) {
                super.updateItem(amount, empty);
                setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 12 0 0;");
                setText((empty || amount == null) ? null : String.format("\u20b1 %,.2f", amount));
            }
        });
        
        TableColumn<PayrollAdjustmentRecord, Double> netCol = new TableColumn<>("Net Pay");
        netCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("netPay"));
        netCol.setMinWidth(110);
        netCol.setStyle("-fx-alignment: CENTER-RIGHT;");
        netCol.setCellFactory(col -> new TableCell<PayrollAdjustmentRecord, Double>() {
            @Override
            protected void updateItem(Double amount, boolean empty) {
                super.updateItem(amount, empty);
                setStyle("-fx-alignment: CENTER-RIGHT; -fx-padding: 0 12 0 0; -fx-font-weight: bold; -fx-text-fill: #16a34a;");
                setText((empty || amount == null) ? null : String.format("\u20b1 %,.2f", amount));
            }
        });

        TableColumn<PayrollAdjustmentRecord, String> genByCol = new TableColumn<>("Generated By");
        genByCol.setCellValueFactory(new javafx.scene.control.cell.PropertyValueFactory<>("generatedBy"));
        genByCol.setMinWidth(120);
        genByCol.setStyle("-fx-alignment: CENTER;");

        payrollTable.getColumns().addAll(payslipNoCol, empIdCol, nameCol, deptCol, periodCol, grossCol, netCol, genByCol);
        
        deptCombo.getItems().addAll(
            com.motorph.payroll.service.DashboardDataService.getDepartmentsFromDepartmentTable());
        
        javafx.collections.ObservableList<PayrollAdjustmentRecord> payrollData = javafx.collections.FXCollections.observableArrayList();
        payrollTable.setItems(payrollData);
        
        searchBtn.setOnAction(e -> {
            payrollData.clear();
            java.util.List<String[]> rows = com.motorph.payroll.service.DashboardDataService.searchPayslips(
                scopeCombo.getValue(),
                deptCombo.getValue(),
                empIdField.getText().trim(),
                startDatePicker.getValue(),
                endDatePicker.getValue()
            );
            for (String[] r : rows) {
                String period = (r[4] != null ? r[4] : "") + " to " + (r[5] != null ? r[5] : "");
                double gross = 0, net = 0;
                try { gross = Double.parseDouble(r[6]); } catch (Exception ignored) {}
                try { net   = Double.parseDouble(r[7]); } catch (Exception ignored) {}
                payrollData.add(new PayrollAdjustmentRecord(r[0], r[1], r[2], r[3], period, gross, net, r[8]));
            }
        });
        
        refreshBtn.setOnAction(e -> {
            scopeCombo.setValue("Company-Wide");
            deptCombo.setValue(null);
            empIdField.clear();
            startDatePicker.setValue(null);
            endDatePicker.setValue(null);
            payrollData.clear();
        });
        
        HBox buttonBar = new HBox(15);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(10, 0, 0, 0));
        
        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setStyle(
            "-fx-background-color: #d97706;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;");
        deleteBtn.setOnMouseEntered(e2 -> deleteBtn.setStyle(
            "-fx-background-color: #b45309;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        deleteBtn.setOnMouseExited(e2 -> deleteBtn.setStyle(
            "-fx-background-color: #d97706;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        deleteBtn.setOnAction(e -> {
            PayrollAdjustmentRecord selected = payrollTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert("No Selection", "Please select a payroll record to delete.");
                return;
            }
            
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deletion");
            confirm.setHeaderText("Delete Payroll Record");
            confirm.setContentText("Are you sure you want to delete payslip " + selected.getPayslipNo() + 
                                  " for " + selected.getEmployeeName() + "?\n\nThis action cannot be undone.");
            
            if (confirm.showAndWait().get() == ButtonType.OK) {
                if (com.motorph.payroll.service.DashboardDataService.deletePayslip(selected.getPayslipNo())) {
                    payrollData.remove(selected);
                    showAlert("Success", "Payroll record deleted successfully.");
                } else {
                    showAlert("Error", "Failed to delete payroll record.");
                }
            }
        });
        
        Button batchDeleteBtn = new Button("Delete All Results");
        batchDeleteBtn.setStyle(
            "-fx-background-color: #dc2626;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;");
        batchDeleteBtn.setOnMouseEntered(e2 -> batchDeleteBtn.setStyle(
            "-fx-background-color: #b91c1c;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        batchDeleteBtn.setOnMouseExited(e2 -> batchDeleteBtn.setStyle(
            "-fx-background-color: #dc2626;" +
            "-fx-text-fill: white;" +
            "-fx-border-radius: 6; -fx-background-radius: 6;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-padding: 9 22;"));
        batchDeleteBtn.setOnAction(e -> {
            if (payrollData.isEmpty()) {
                showAlert("No Data", "No payroll records to delete.");
                return;
            }
            
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Batch Deletion");
            confirm.setHeaderText("Delete All Displayed Records");
            confirm.setContentText("Are you sure you want to delete all " + payrollData.size() + 
                                  " payroll records currently displayed?\n\nThis action cannot be undone.");
            
            if (confirm.showAndWait().get() == ButtonType.OK) {
                java.util.List<String> nos = new java.util.ArrayList<>();
                for (PayrollAdjustmentRecord record : payrollData) nos.add(record.getPayslipNo());
                int deletedCount = com.motorph.payroll.service.DashboardDataService.batchDeletePayslips(nos);
                payrollData.clear();
                showAlert("Success", deletedCount + " payroll records deleted successfully.");
            }
        });
        
        buttonBar.getChildren().addAll(deleteBtn, batchDeleteBtn);
        
        VBox.setVgrow(payrollTable, Priority.ALWAYS);
        mainContainer.getChildren().addAll(header, filterPanel, buttonBar, payrollTable);
        return mainContainer;
    }
    
    /**
     * Verify user password before allowing access to personal account
     * Prevents unauthorized access when colleagues are helping
     * Implements account lockout after 3 failed attempts
     */
    private boolean verifyPasswordForPersonalAccess() {
        if (failedPasswordAttempts >= 3) {
            javafx.scene.control.Alert lockoutAlert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING);
            lockoutAlert.setTitle("Account Locked");
            lockoutAlert.setHeaderText("Too Many Failed Attempts");
            lockoutAlert.setContentText("Your account has been locked due to 3 failed password attempts.\n\n" +
                                       "For security reasons, please use the 'Forgot Password' option to reset your password.\n\n" +
                                       "You will be logged out now.");
            lockoutAlert.showAndWait();
            UnifiedApplication.getInstance().showLoginScene();
            return false;
        }

        javafx.scene.control.Dialog<String> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle("Security Verification");
        dialog.setHeaderText("Access to Personal Account");

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        Label instructionLabel = new Label("Please enter your password to access your personal information:");
        instructionLabel.setStyle("-fx-font-size: 12px;");

        Label warningLabel = new Label("Security Notice: This protects your personal data from unauthorized access");
        warningLabel.setStyle("-fx-text-fill: #e67e22; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label passwordLabel = new Label("Password:");
        passwordLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");

        javafx.scene.control.PasswordField passwordField = new javafx.scene.control.PasswordField();
        passwordField.setPromptText("Enter your password");
        passwordField.setPrefWidth(300);

        Label attemptsLabel = new Label("Attempts remaining: " + (3 - failedPasswordAttempts));
        attemptsLabel.setStyle("-fx-text-fill: #dc3545; -fx-font-size: 10px; -fx-font-style: italic;");

        content.getChildren().addAll(instructionLabel, warningLabel, passwordLabel, passwordField, attemptsLabel);
        dialog.getDialogPane().setContent(content);

        javafx.scene.control.ButtonType loginButtonType = new javafx.scene.control.ButtonType("Verify", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(loginButtonType, javafx.scene.control.ButtonType.CANCEL);

        javafx.application.Platform.runLater(() -> passwordField.requestFocus());

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == loginButtonType) {
                return passwordField.getText();
            }
            return null;
        });

        java.util.Optional<String> result = dialog.showAndWait();

        if (result.isPresent() && result.get() != null && !result.get().isEmpty()) {
            String enteredPassword = result.get();

            if (enteredPassword.equals(currentUser.getPassword())) {
                // Reset failed attempts on successful login
                failedPasswordAttempts = 0;
                return true;
            } else {
                failedPasswordAttempts++;

                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Access Denied");
                alert.setHeaderText("Incorrect Password");

                int remainingAttempts = 3 - failedPasswordAttempts;
                if (remainingAttempts > 0) {
                    alert.setContentText("The password you entered is incorrect.\n\n" +
                                       "Attempts remaining: " + remainingAttempts + "\n" +
                                       "After 3 failed attempts, your account will be locked.");
                } else {
                    alert.setContentText("The password you entered is incorrect.\n\n" +
                                       "This was your last attempt. Your account will now be locked.");
                }
                alert.showAndWait();

                // If this was the 3rd failed attempt, trigger lockout
                if (failedPasswordAttempts >= 3) {
                    return verifyPasswordForPersonalAccess(); // This will trigger the lockout message
                }

                return false;
            }
        }

        // User cancelled or didn't enter password
        return false;
    }
    
    /**
     * Department Budget Planning view.
     * Loads actual payroll data from payroll_transaction, grouped by department
     * and optionally filtered by year. Shows summary stat cards, a department
     * allocation table, and a cost-category breakdown panel.
     */
    protected VBox createBudgetPlanningView() {
        VBox layout = new VBox(20);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color: #f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Department Budget Planning", "#d97706");
        ((Button) header.getChildren().get(0))
            .setOnAction(e -> navigateInCurrentTab(createFinanceDepartmentDashboard()));

        // ── Year filter ──────────────────────────────────────────────────────
        Label yearLbl = new Label("Year:");
        yearLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        ComboBox<Integer> yearBox = new ComboBox<>();
        for (int y = 2020; y <= 2030; y++) yearBox.getItems().add(y);
        yearBox.setValue(LocalDate.now().getYear());
        yearBox.setPrefWidth(120);
        Button loadBtn = new Button("Load Budget");
        loadBtn.setStyle("-fx-background-color:#d97706;-fx-text-fill:white;-fx-font-weight:bold;" +
                         "-fx-padding:8 18;-fx-background-radius:6;");
        HBox filterBar = new HBox(12, yearLbl, yearBox, loadBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(14));
        filterBar.setStyle("-fx-background-color:white;-fx-background-radius:8;" +
                           "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),6,0,0,2);");

        // ── Summary stat row (live labels, refreshed on load) ───────────────
        Label[] summaryVals = new Label[4];
        String[] summaryTitles  = {"TOTAL PAYROLL BUDGET","TOTAL HEADCOUNT","AVG COST PER EMPLOYEE","NET DISBURSEMENT"};
        String[] summaryColors  = {"#3b82f6","#22c55e","#d97706","#8b5cf6"};
        AppIcons[] summaryIcons = {AppIcons.MONEY, AppIcons.TEAM, AppIcons.CALCULATION, AppIcons.ANALYTICS};
        HBox statsRow = new HBox(14);
        statsRow.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 4; i++) {
            summaryVals[i] = new Label("—");
            summaryVals[i].setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
            summaryVals[i].setTextFill(Color.web(summaryColors[i]));
            HBox topRow = new HBox(8, summaryIcons[i].toImageView(22), summaryVals[i]);
            topRow.setAlignment(Pos.CENTER_LEFT);
            Label titleLbl = new Label(summaryTitles[i]);
            titleLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 10));
            titleLbl.setTextFill(Color.web("#64748b"));
            VBox card = new VBox(4, topRow, titleLbl);
            card.setPadding(new Insets(14, 18, 14, 18));
            card.setPrefWidth(220);
            card.setStyle("-fx-background-color:white;-fx-background-radius:8;" +
                          "-fx-border-color:" + summaryColors[i] + ";-fx-border-insets:0 0 0 0;" +
                          "-fx-background-insets:0 0 0 4;-fx-border-width:0 0 0 4;" +
                          "-fx-effect:dropshadow(three-pass-box,rgba(0,0,0,0.07),5,0,0,2);");
            HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
            statsRow.getChildren().add(card);
        }

        // ── Department Allocation Table ──────────────────────────────────────
        TableView<String[]> deptTable = new TableView<>();
        deptTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        deptTable.setPrefHeight(280);
        deptTable.setStyle("-fx-font-size:13px;-fx-background-color:white;" +
                           "-fx-border-color:#e2e8f0;-fx-border-radius:8;");
        deptTable.setPlaceholder(new Label("Select a year and click 'Load Budget'."));
        String[][] deptCols = {
            {"Department",        "0", "180"},
            {"Headcount",         "1",  "90"},
            {"Gross Salary (₱)",  "2", "145"},
            {"Benefits (₱)",      "3", "120"},
            {"Deductions (₱)",    "4", "130"},
            {"Net Pay (₱)",       "5", "130"},
            {"% of Total",        "6",  "90"}
        };
        for (String[] c : deptCols) {
            final int idx = Integer.parseInt(c[1]);
            TableColumn<String[], String> col = new TableColumn<>(c[0]);
            col.setCellValueFactory(p -> new javafx.beans.property.SimpleStringProperty(
                p.getValue().length > idx ? p.getValue()[idx] : ""));
            col.setPrefWidth(Double.parseDouble(c[2]));
            if (idx >= 2) {
                col.setStyle("-fx-alignment: CENTER-RIGHT;");
                col.setCellFactory(tc -> new TableCell<String[], String>() {
                    @Override protected void updateItem(String s, boolean empty) {
                        super.updateItem(s, empty);
                        if (empty || s == null) { setText(null); setStyle(""); return; }
                        setText(s);
                        setStyle("-fx-alignment: CENTER-RIGHT;");
                    }
                });
            }
            deptTable.getColumns().add(col);
        }
        Label deptTitle = new Label("Department Budget Allocation");
        deptTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        deptTitle.setTextFill(Color.web("#1e293b"));
        VBox deptPanel = new VBox(10, deptTitle, deptTable);
        deptPanel.setPadding(new Insets(18));
        deptPanel.setStyle("-fx-background-color:white;-fx-background-radius:10;" +
                           "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),8,0,0,2);");

        // ── Cost Category Breakdown ──────────────────────────────────────────
        TableView<String[]> catTable = new TableView<>();
        catTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        catTable.setPrefHeight(200);
        catTable.setStyle("-fx-font-size:13px;-fx-background-color:white;" +
                          "-fx-border-color:#e2e8f0;-fx-border-radius:8;");
        catTable.setPlaceholder(new Label("Load budget data to see breakdown."));
        String[][] catCols = {
            {"Cost Category",  "0", "220"},
            {"Amount (₱)",     "1", "160"},
            {"% of Gross",     "2", "110"}
        };
        for (String[] c : catCols) {
            final int idx = Integer.parseInt(c[1]);
            TableColumn<String[], String> col = new TableColumn<>(c[0]);
            col.setCellValueFactory(p -> new javafx.beans.property.SimpleStringProperty(
                p.getValue().length > idx ? p.getValue()[idx] : ""));
            col.setPrefWidth(Double.parseDouble(c[2]));
            catTable.getColumns().add(col);
        }
        Label catTitle = new Label("Cost Category Breakdown");
        catTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        catTitle.setTextFill(Color.web("#1e293b"));
        VBox catPanel = new VBox(10, catTitle, catTable);
        catPanel.setPadding(new Insets(18));
        catPanel.setStyle("-fx-background-color:white;-fx-background-radius:10;" +
                          "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.08),8,0,0,2);");

        // ── Load logic ───────────────────────────────────────────────────────
        Runnable loadData = () -> {
            int year = yearBox.getValue();
            try (java.sql.Connection conn =
                     com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {

                // Per-department aggregation
                String deptSql =
                    "SELECT d.department_name AS department, COUNT(DISTINCT p.emp_id) AS headcount, " +
                    "  SUM(p.gross_income) AS gross, " +
                    "  SUM(COALESCE(p.rice_subsidy,0)+COALESCE(p.phone_allowance,0)+COALESCE(p.clothing_allowance,0)) AS benefits, " +
                    "  SUM(COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0)) AS deductions, " +
                    "  SUM(p.gross_income - (COALESCE(p.social_security_system,0)+COALESCE(p.philhealth,0)+COALESCE(p.pag_ibig,0)+COALESCE(p.withholding_tax,0))) AS net " +
                    "FROM employee_payslip p " +
                    "LEFT JOIN employee e ON p.emp_id=e.emp_id " +
                    "LEFT JOIN department d ON e.department_id=d.department_id " +
                    "WHERE YEAR(p.period_start_date)=? AND d.department_name IS NOT NULL " +
                    "GROUP BY d.department_name ORDER BY gross DESC";
                java.sql.PreparedStatement ps = conn.prepareStatement(deptSql);
                ps.setInt(1, year);
                java.sql.ResultSet rs = ps.executeQuery();

                java.util.List<String[]> deptRows = new java.util.ArrayList<>();
                double totalGross = 0, totalNet = 0, totalBenefits = 0, totalDeductions = 0;
                int    totalHeadcount = 0;
                while (rs.next()) {
                    double gross    = rs.getDouble("gross");
                    double benefits = rs.getDouble("benefits");
                    double deductions = rs.getDouble("deductions");
                    double net      = rs.getDouble("net");
                    int    hc       = rs.getInt("headcount");
                    totalGross      += gross;
                    totalNet        += net;
                    totalBenefits   += benefits;
                    totalDeductions += deductions;
                    totalHeadcount  += hc;
                    deptRows.add(new String[]{
                        rs.getString("department"),
                        String.valueOf(hc),
                        String.format("%,.2f", gross),
                        String.format("%,.2f", benefits),
                        String.format("%,.2f", deductions),
                        String.format("%,.2f", net),
                        "—"   // % filled below
                    });
                }
                rs.close(); ps.close();

                // Fill % of total
                final double tg = totalGross;
                deptRows.forEach(r -> r[6] = tg > 0
                    ? String.format("%.1f%%", (Double.parseDouble(r[2].replace(",","")) / tg) * 100)
                    : "0%");

                // Cost category breakdown
                double finalTotalGross       = totalGross;
                double finalTotalBenefits    = totalBenefits;
                double finalTotalDeductions  = totalDeductions;

                // Salary base = gross - benefits
                double salaryBase = Math.max(0, finalTotalGross - finalTotalBenefits);
                java.util.List<String[]> catRows = java.util.List.of(
                    new String[]{"Base Salary",
                        String.format("%,.2f", salaryBase),
                        finalTotalGross > 0 ? String.format("%.1f%%", salaryBase / finalTotalGross * 100) : "0%"},
                    new String[]{"Allowances & Benefits",
                        String.format("%,.2f", finalTotalBenefits),
                        finalTotalGross > 0 ? String.format("%.1f%%", finalTotalBenefits / finalTotalGross * 100) : "0%"},
                    new String[]{"Statutory Deductions (SSS / PhilHealth / Pag-IBIG / Tax)",
                        String.format("%,.2f", finalTotalDeductions),
                        finalTotalGross > 0 ? String.format("%.1f%%", finalTotalDeductions / finalTotalGross * 100) : "0%"}
                );

                // Update UI on JavaFX thread
                final double fGross = totalGross, fNet = totalNet;
                final int    fHC    = totalHeadcount;
                javafx.application.Platform.runLater(() -> {
                    summaryVals[0].setText(fGross > 0 ? "₱" + fmtCompact(fGross) : "—");
                    summaryVals[1].setText(String.valueOf(fHC));
                    summaryVals[2].setText(fHC > 0 ? "₱" + fmtCompact(fGross / fHC) : "—");
                    summaryVals[3].setText(fNet  > 0 ? "₱" + fmtCompact(fNet)  : "—");
                    deptTable.getItems().setAll(deptRows);
                    catTable.getItems().setAll(catRows);
                });

            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                    showAlert("Error", "Could not load budget data: " + ex.getMessage()));
            }
        };

        loadBtn.setOnAction(e -> new Thread(loadData, "budget-load").start());

        // Auto-load current year on open
        javafx.application.Platform.runLater(() -> new Thread(loadData, "budget-load-init").start());

        ScrollPane scroll = new ScrollPane(layout);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: #f8fafc;");

        layout.getChildren().addAll(header, filterBar, statsRow, deptPanel, catPanel);

        VBox wrapper = new VBox(scroll);
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);
        return wrapper;
    }

    // ── Payroll Approval (Finance Supervisor) ───────────────────────────────

    private void ensurePayslipApprovalColumns() {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.ResultSet rs = conn.createStatement().executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'employee_payslip' AND COLUMN_NAME = 'approval_status'");
            rs.next();
            if (rs.getInt(1) == 0) {
                conn.createStatement().executeUpdate(
                    "ALTER TABLE employee_payslip ADD COLUMN approval_status VARCHAR(20) DEFAULT 'Pending'");
                conn.createStatement().executeUpdate(
                    "ALTER TABLE employee_payslip ADD COLUMN approved_by VARCHAR(100)");
                conn.createStatement().executeUpdate(
                    "ALTER TABLE employee_payslip ADD COLUMN approval_date DATETIME");
            }
        } catch (Exception e) {
            System.err.println("[BaseDashboard] ensurePayslipApprovalColumns: " + e.getMessage());
        }
    }

    protected VBox createPayrollApprovalView() {
        if (!currentUser.isSupervisor()) {
            VBox denied = new VBox(new Label("Access denied. This view requires Finance supervisor access."));
            denied.setAlignment(Pos.CENTER);
            denied.setPadding(new Insets(40));
            return denied;
        }
        ensurePayslipApprovalColumns();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Payroll Approval — Review and Authorise Disbursements", "#3b82f6");
        ((Button) header.getChildren().get(0)).setOnAction(e -> navigateBackToDashboard());

        Label sub = new Label("Processed payslips require supervisor authorisation before disbursement.");
        sub.setFont(Font.font("Segoe UI", 13));
        sub.setTextFill(Color.web("#64748b"));

        TableView<String[]> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setStyle("-fx-focus-color:transparent; -fx-faint-focus-color:transparent; -fx-border-color:#e2e8f0; -fx-border-radius:6;");
        tbl.setPrefHeight(420);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        Object[][] colDefs = {
            {"Payslip No",   0, 130},
            {"Employee",     1, 155},
            {"Department",   3, 120},
            {"Period",       4,  95},
            {"Gross (PHP)",  5,  95},
            {"Net Pay (PHP)",6,  95},
            {"Generated By", 7,  120},
            {"Status",       8,   80}
        };
        for (Object[] cd : colDefs) {
            String label = (String) cd[0];
            int idx = (int) cd[1];
            TableColumn<String[], String> col = new TableColumn<>(label);
            col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().length > idx ? d.getValue()[idx] : ""));
            col.setPrefWidth((int) cd[2]);
            if ("Status".equals(label)) {
                col.setCellFactory(c -> new TableCell<String[], String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        String colour = "Approved".equals(v) ? "#16a34a" : "Rejected".equals(v) ? "#dc2626" : "#f59e0b";
                        setStyle("-fx-text-fill:" + colour + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
                    }
                });
            }
            tbl.getColumns().add(col);
        }

        TableColumn<String[], String> actCol = new TableColumn<>("Action");
        actCol.setPrefWidth(170);
        actCol.setCellFactory(c -> new TableCell<String[], String>() {
            final Button approveBtn = new Button("Approve");
            final Button rejectBtn  = new Button("Reject");
            {
                approveBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
                rejectBtn.setStyle("-fx-background-color:#ef4444; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
            }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                String[] row = getTableView().getItems().get(getIndex());
                String status = row.length > 8 ? row[8] : "Pending";
                boolean isPending = "Pending".equals(status) || status == null || status.isEmpty();
                approveBtn.setDisable(!isPending);
                rejectBtn.setDisable(!isPending);
                approveBtn.setOpacity(isPending ? 1.0 : 0.4);
                rejectBtn.setOpacity(isPending ? 1.0 : 0.4);
                approveBtn.setOnAction(e -> {
                    if (applyPayslipApproval(row[0], row[1], "Approved", currentUser.getFullName())) {
                        addTransactionToHistory("Payslip Approved: " + row[0]);
                        showAlert("Approved", "Payslip " + row[0] + " approved by " + currentUser.getFullName() + ".");
                        navigateTo(createPayrollApprovalView());
                    }
                });
                rejectBtn.setOnAction(e -> {
                    javafx.scene.control.TextInputDialog dlg = new javafx.scene.control.TextInputDialog();
                    dlg.setTitle("Reject Payslip");
                    dlg.setHeaderText("Provide a reason for rejection:");
                    dlg.setContentText("Remarks:");
                    dlg.showAndWait().ifPresent(remarks -> {
                        if (remarks.isBlank()) { showAlert("Required", "Rejection remarks are required."); return; }
                        if (applyPayslipApproval(row[0], row[1], "Rejected", currentUser.getFullName())) {
                            addTransactionToHistory("Payslip Rejected: " + row[0]);
                            showAlert("Rejected", "Payslip " + row[0] + " has been rejected.");
                            navigateTo(createPayrollApprovalView());
                        }
                    });
                });
                setGraphic(new HBox(6, approveBtn, rejectBtn));
            }
        });
        tbl.getColumns().add(actCol);

        java.util.List<String[]> rows = loadPayslipsForApproval();
        tbl.getItems().setAll(rows);

        Label count = new Label(rows.size() + " payslip(s) found");
        count.setFont(Font.font("Segoe UI", 12));
        count.setTextFill(Color.web("#64748b"));

        layout.getChildren().addAll(header, sub, count, tbl);
        return layout;
    }

    private java.util.List<String[]> loadPayslipsForApproval() {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.ResultSet rs = conn.createStatement().executeQuery(
                "SELECT ep.payslip_no, ep.emp_id, ep.employee_name, ep.employee_position, ep.department, " +
                "CONCAT(DATE_FORMAT(ep.period_start_date,'%b %d'),' - ',DATE_FORMAT(ep.period_end_date,'%b %d, %Y')) AS period, " +
                "ep.gross_income, ep.take_home_pay, ep.generated_by, " +
                "COALESCE(ep.approval_status,'Pending') AS approval_status, " +
                "ep.approved_by " +
                "FROM employee_payslip ep " +
                "ORDER BY ep.period_end_date DESC, ep.employee_name ASC");
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("payslip_no"),
                    rs.getString("emp_id"),
                    rs.getString("employee_name"),
                    rs.getString("employee_position"),
                    rs.getString("department"),
                    rs.getString("period"),
                    String.format("%.2f", rs.getDouble("gross_income")),
                    String.format("%.2f", rs.getDouble("take_home_pay")),
                    rs.getString("generated_by") != null ? rs.getString("generated_by") : "System",
                    rs.getString("approval_status"),
                    rs.getString("approved_by") != null ? rs.getString("approved_by") : ""
                });
            }
        } catch (Exception e) {
            System.err.println("[BaseDashboard] loadPayslipsForApproval: " + e.getMessage());
        }
        return list;
    }

    private boolean applyPayslipApproval(String payslipNo, String empId, String status, String approver) {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE employee_payslip SET approval_status=?, approved_by=?, approval_date=NOW() " +
                "WHERE payslip_no=? AND emp_id=?");
            ps.setString(1, status);
            ps.setString(2, approver);
            ps.setString(3, payslipNo);
            ps.setString(4, empId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.err.println("[BaseDashboard] applyPayslipApproval: " + e.getMessage());
            showAlert("Error", "Could not update approval status: " + e.getMessage());
            return false;
        }
    }

    // ── IT Access Request Approval (IT Supervisor) ───────────────────────────

    private void ensureAccessRequestTable() {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            conn.createStatement().executeUpdate(
                "CREATE TABLE IF NOT EXISTS it_access_request (" +
                "  request_id    INT AUTO_INCREMENT PRIMARY KEY," +
                "  emp_id        VARCHAR(20)  NOT NULL," +
                "  employee_name VARCHAR(150)," +
                "  department    VARCHAR(100)," +
                "  system_name   VARCHAR(100) NOT NULL," +
                "  access_level  VARCHAR(50)  NOT NULL," +
                "  reason        TEXT," +
                "  status        VARCHAR(20)  NOT NULL DEFAULT 'Pending'," +
                "  requested_by  VARCHAR(100)," +
                "  requested_at  DATETIME     DEFAULT CURRENT_TIMESTAMP," +
                "  reviewed_by   VARCHAR(100)," +
                "  reviewed_at   DATETIME," +
                "  review_remarks TEXT" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        } catch (Exception e) {
            System.err.println("[BaseDashboard] ensureAccessRequestTable: " + e.getMessage());
        }
    }

    protected VBox createITAccessRequestApprovalView() {
        if (!currentUser.isSupervisor()) {
            VBox denied = new VBox(new Label("Access denied. This view requires IT supervisor access."));
            denied.setAlignment(Pos.CENTER);
            denied.setPadding(new Insets(40));
            return denied;
        }
        ensureAccessRequestTable();

        VBox layout = new VBox(18);
        layout.setPadding(new Insets(28, 36, 28, 36));
        layout.setStyle("-fx-background-color:#f8fafc;");

        HBox header = createStandardHeader("Back to Dashboard", "Access Request Review — Pending Authorisations", "#dc2626");
        ((Button) header.getChildren().get(0)).setOnAction(e -> navigateBackToDashboard());

        Label sub = new Label("Elevated access requests submitted by IT staff require supervisor authorisation.");
        sub.setFont(Font.font("Segoe UI", 13));
        sub.setTextFill(Color.web("#64748b"));

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Pending", "Approved", "Rejected", "All");
        statusFilter.setValue("Pending");
        statusFilter.setStyle("-fx-pref-width:140;");
        HBox filterRow = new HBox(10, new Label("Show:"), statusFilter);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        TableView<String[]> tbl = new TableView<>();
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tbl.setStyle("-fx-focus-color:transparent; -fx-faint-focus-color:transparent; -fx-border-color:#e2e8f0; -fx-border-radius:6;");
        tbl.setPrefHeight(400);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        Object[][] colDefs = {
            {"ID",           0,  50},
            {"Employee",     1, 130},
            {"Department",   3,  95},
            {"System",       4, 110},
            {"Access Level", 5,  90},
            {"Reason",       6, 130},
            {"Requested By", 7, 110},
            {"Status",       9,  75}
        };
        for (Object[] cd : colDefs) {
            String label = (String) cd[0];
            int idx = (int) cd[1];
            TableColumn<String[], String> col = new TableColumn<>(label);
            col.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().length > idx ? d.getValue()[idx] : ""));
            col.setPrefWidth((int) cd[2]);
            if ("Status".equals(label)) {
                col.setCellFactory(c -> new TableCell<String[], String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); setStyle(""); return; }
                        setText(v);
                        String colour = "Approved".equals(v) ? "#16a34a" : "Rejected".equals(v) ? "#dc2626" : "#f59e0b";
                        setStyle("-fx-text-fill:" + colour + "; -fx-font-weight:bold; -fx-alignment:CENTER;");
                    }
                });
            }
            tbl.getColumns().add(col);
        }

        TableColumn<String[], String> actCol = new TableColumn<>("Action");
        actCol.setPrefWidth(170);
        actCol.setCellFactory(c -> new TableCell<String[], String>() {
            final Button approveBtn = new Button("Approve");
            final Button rejectBtn  = new Button("Reject");
            {
                approveBtn.setStyle("-fx-background-color:#22c55e; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
                rejectBtn.setStyle("-fx-background-color:#ef4444; -fx-text-fill:white; -fx-font-size:11; -fx-padding:4 10; -fx-background-radius:4;");
            }
            @Override protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                String[] row = getTableView().getItems().get(getIndex());
                boolean isPending = "Pending".equals(row.length > 9 ? row[9] : "Pending");
                approveBtn.setDisable(!isPending); rejectBtn.setDisable(!isPending);
                approveBtn.setOpacity(isPending ? 1.0 : 0.4);
                rejectBtn.setOpacity(isPending ? 1.0 : 0.4);
                approveBtn.setOnAction(e -> {
                    if (applyAccessRequestDecision(row[0], "Approved", currentUser.getFullName(), "")) {
                        addTransactionToHistory("Access Request #" + row[0] + " Approved");
                        showAlert("Approved", "Access request for " + row[1] + " has been approved.");
                        navigateTo(createITAccessRequestApprovalView());
                    }
                });
                rejectBtn.setOnAction(e -> {
                    javafx.scene.control.TextInputDialog dlg = new javafx.scene.control.TextInputDialog();
                    dlg.setTitle("Reject Access Request");
                    dlg.setHeaderText("Provide a reason for rejection:");
                    dlg.setContentText("Remarks:");
                    dlg.showAndWait().ifPresent(remarks -> {
                        if (remarks.isBlank()) { showAlert("Required", "Rejection remarks are required."); return; }
                        if (applyAccessRequestDecision(row[0], "Rejected", currentUser.getFullName(), remarks)) {
                            addTransactionToHistory("Access Request #" + row[0] + " Rejected");
                            showAlert("Rejected", "Access request for " + row[1] + " has been rejected.");
                            navigateTo(createITAccessRequestApprovalView());
                        }
                    });
                });
                setGraphic(new HBox(6, approveBtn, rejectBtn));
            }
        });
        tbl.getColumns().add(actCol);

        Runnable loadRows = () -> {
            String filter = statusFilter.getValue();
            tbl.getItems().setAll(loadAccessRequests(filter));
        };
        statusFilter.setOnAction(e -> loadRows.run());
        loadRows.run();

        layout.getChildren().addAll(header, sub, filterRow, tbl);
        return layout;
    }

    protected void openSubmitAccessRequestDialog(Runnable onSuccess) {
        ensureAccessRequestTable();
        javafx.stage.Stage dialog = new javafx.stage.Stage();
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dialog.setTitle("Submit Access Request");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color:#f8fafc;");
        root.setPrefWidth(420);

        Label title = new Label("Request Elevated System Access");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        title.setTextFill(Color.web("#0f172a"));

        Label empLbl = new Label("Employee (Emp ID):");
        empLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        TextField empField = new TextField();
        empField.setPromptText("e.g. 10005");

        Label sysLbl = new Label("System / Application:");
        sysLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> sysBox = new ComboBox<>();
        sysBox.getItems().addAll("Payroll System", "HR System", "Database Server", "Network Admin", "File Server", "ERP System", "Other");
        sysBox.setValue("Payroll System");
        sysBox.setPrefWidth(300);

        Label lvlLbl = new Label("Access Level Requested:");
        lvlLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        ComboBox<String> lvlBox = new ComboBox<>();
        lvlBox.getItems().addAll("Read Only", "Read/Write", "Admin", "Super Admin");
        lvlBox.setValue("Read Only");
        lvlBox.setPrefWidth(300);

        Label reasonLbl = new Label("Reason / Business Justification:");
        reasonLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 12));
        javafx.scene.control.TextArea reasonArea = new javafx.scene.control.TextArea();
        reasonArea.setPromptText("Describe why this access is needed...");
        reasonArea.setPrefRowCount(3);
        reasonArea.setWrapText(true);

        Button submitBtn = new Button("Submit Request");
        submitBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-font-weight:bold; -fx-padding:8 20; -fx-background-radius:6;");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-padding:8 20;");
        cancelBtn.setOnAction(e -> dialog.close());

        submitBtn.setOnAction(e -> {
            String empId = empField.getText().trim();
            String reason = reasonArea.getText().trim();
            if (empId.isEmpty()) { showAlert("Required", "Employee ID is required."); return; }
            if (reason.isEmpty()) { showAlert("Required", "Please provide a reason for this request."); return; }
            String empName = resolveEmployeeName(empId);
            String dept    = resolveEmployeeDept(empId);
            if (submitAccessRequest(empId, empName, dept, sysBox.getValue(), lvlBox.getValue(), reason, currentUser.getFullName())) {
                dialog.close();
                if (onSuccess != null) onSuccess.run();
                showAlert("Request Submitted", "Access request for employee " + empId + " has been submitted for supervisor review.");
            }
        });

        HBox buttons = new HBox(10, submitBtn, cancelBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        root.getChildren().addAll(title, empLbl, empField, sysLbl, sysBox, lvlLbl, lvlBox, reasonLbl, reasonArea, buttons);

        dialog.setScene(new javafx.scene.Scene(root));
        dialog.show();
    }

    private String resolveEmployeeName(String empId) {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT CONCAT(first_name,' ',last_name) FROM employee WHERE emp_id=?");
            ps.setString(1, empId);
            java.sql.ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString(1);
        } catch (Exception e) { /* ignore */ }
        return empId;
    }

    private String resolveEmployeeDept(String empId) {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "SELECT d.department_name FROM employee e JOIN department d ON e.department_id=d.department_id WHERE e.emp_id=?");
            ps.setString(1, empId);
            java.sql.ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString(1);
        } catch (Exception e) { /* ignore */ }
        return "";
    }

    private boolean submitAccessRequest(String empId, String empName, String dept,
                                        String system, String level, String reason, String requestedBy) {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO it_access_request (emp_id, employee_name, department, system_name, access_level, reason, requested_by) " +
                "VALUES (?,?,?,?,?,?,?)");
            ps.setString(1, empId);
            ps.setString(2, empName);
            ps.setString(3, dept);
            ps.setString(4, system);
            ps.setString(5, level);
            ps.setString(6, reason);
            ps.setString(7, requestedBy);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.err.println("[BaseDashboard] submitAccessRequest: " + e.getMessage());
            showAlert("Error", "Could not submit access request: " + e.getMessage());
            return false;
        }
    }

    private java.util.List<String[]> loadAccessRequests(String statusFilter) {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            String sql = "SELECT request_id, employee_name, emp_id, department, system_name, access_level, reason, " +
                         "requested_by, requested_at, status, reviewed_by, review_remarks " +
                         "FROM it_access_request";
            if (!"All".equals(statusFilter)) sql += " WHERE status=?";
            sql += " ORDER BY requested_at DESC";
            java.sql.PreparedStatement ps = conn.prepareStatement(sql);
            if (!"All".equals(statusFilter)) ps.setString(1, statusFilter);
            java.sql.ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new String[]{
                    String.valueOf(rs.getInt("request_id")),
                    rs.getString("employee_name") != null ? rs.getString("employee_name") : rs.getString("emp_id"),
                    rs.getString("emp_id"),
                    rs.getString("department") != null ? rs.getString("department") : "",
                    rs.getString("system_name"),
                    rs.getString("access_level"),
                    rs.getString("reason") != null ? rs.getString("reason") : "",
                    rs.getString("requested_by") != null ? rs.getString("requested_by") : "",
                    rs.getString("requested_at") != null ? rs.getString("requested_at").toString().substring(0, 10) : "",
                    rs.getString("status"),
                    rs.getString("reviewed_by") != null ? rs.getString("reviewed_by") : ""
                });
            }
        } catch (Exception e) {
            System.err.println("[BaseDashboard] loadAccessRequests: " + e.getMessage());
        }
        return list;
    }

    private boolean applyAccessRequestDecision(String requestId, String status, String reviewer, String remarks) {
        try (java.sql.Connection conn = com.motorph.payroll.database.MySQLDatabaseConnection.getInstance().getNewConnection()) {
            java.sql.PreparedStatement ps = conn.prepareStatement(
                "UPDATE it_access_request SET status=?, reviewed_by=?, reviewed_at=NOW(), review_remarks=? WHERE request_id=?");
            ps.setString(1, status);
            ps.setString(2, reviewer);
            ps.setString(3, remarks);
            ps.setInt(4, Integer.parseInt(requestId));
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            System.err.println("[BaseDashboard] applyAccessRequestDecision: " + e.getMessage());
            showAlert("Error", "Could not update request: " + e.getMessage());
            return false;
        }
    }

    /**
     * Data model for payroll adjustment records
     */
    public static class PayrollAdjustmentRecord {
        private final String payslipNo;
        private final String employeeId;
        private final String employeeName;
        private final String department;
        private final String period;
        private final Double grossPay;
        private final Double netPay;
        private final String generatedBy;

        public PayrollAdjustmentRecord(String payslipNo, String employeeId, String employeeName,
                                      String department, String period, Double grossPay, Double netPay,
                                      String generatedBy) {
            this.payslipNo = payslipNo;
            this.employeeId = employeeId;
            this.employeeName = employeeName;
            this.department = department;
            this.period = period;
            this.grossPay = grossPay;
            this.netPay = netPay;
            this.generatedBy = generatedBy;
        }

        public String getPayslipNo() { return payslipNo; }
        public String getEmployeeId() { return employeeId; }
        public String getEmployeeName() { return employeeName; }
        public String getDepartment() { return department; }
        public String getPeriod() { return period; }
        public Double getGrossPay() { return grossPay; }
        public Double getNetPay() { return netPay; }
        public String getGeneratedBy() { return generatedBy; }
    }
}
