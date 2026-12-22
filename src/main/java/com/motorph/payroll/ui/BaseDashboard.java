package com.motorph.payroll.ui;

import com.motorph.payroll.model.auth.User;
import com.motorph.payroll.model.auth.Role;
import com.motorph.payroll.database.MySQLDatabaseConnection;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.motorph.payroll.service.DashboardDataService;
import com.motorph.payroll.service.PayrollService;
import com.motorph.payroll.service.impl.PayrollServiceImpl;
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
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BaseDashboard.class);


    protected final User currentUser;
    protected Stage stage;
    protected final com.motorph.payroll.database.IDatabaseConnection db = MySQLDatabaseConnection.getInstance();
    final PayrollService payrollService = new PayrollServiceImpl(db);
    private final ITFeatureViews itViews = new ITFeatureViews(this);
    private final HREmployeeRelationsViews hrViews = new HREmployeeRelationsViews(this);
    private final AdminViews adminViews = new AdminViews(this);
    private final ManagementViews mgmtViews = new ManagementViews(this);
    private final StakeholderViews stkViews = new StakeholderViews(this);
    private final HelpViews helpViews = new HelpViews(this);
    private final DirectoryViews dirViews = new DirectoryViews(this);
    private final PayrollViews prViews = new PayrollViews(this);
    private final HRModuleViews hrModuleViews = new HRModuleViews(this);
    private final EmployeeFormViews empFormViews = new EmployeeFormViews(this);
    private final EmployeeSelfServiceViews empViews = new EmployeeSelfServiceViews(this);
    private final ProfileViews profViews = new ProfileViews(this);
    private final HistoryViews histViews = new HistoryViews(this);

    LocalDate parseDateField(javafx.scene.control.TextField tf) {
        return empFormViews.parseDateField(tf);
    }

    // Shared stat/info card builders living in AdminViews; kept here for other clusters.
    VBox buildMaintStatCard(String title, Label valueLbl, String color) {
        return adminViews.buildMaintStatCard(title, valueLbl, color);
    }
    VBox buildMaintInfoCard(String heading, String color, String[][] rows) {
        return adminViews.buildMaintInfoCard(heading, color, rows);
    }
    HBox buildMaintActionRow(String title, String desc, String color,
                             javafx.event.EventHandler<javafx.event.ActionEvent> action) {
        return adminViews.buildMaintActionRow(title, desc, color, action);
    }
    final com.motorph.payroll.dao.AttendanceDAO attendanceDAO =
        new com.motorph.payroll.dao.impl.AttendanceDAOImpl(db);
    final com.motorph.payroll.dao.PayrollDAO payrollDAO =
        new com.motorph.payroll.dao.impl.PayrollDAOImpl(db);
    final com.motorph.payroll.database.SchemaMigrator schemaMigrator =
        new com.motorph.payroll.database.SchemaMigrator(db);
    final com.motorph.payroll.dao.EmployeeDAO employeeDAO =
        new com.motorph.payroll.dao.impl.EmployeeDAOImpl(db);

    // Employee dashboard navigation references (for embedded content switching)
    StackPane employeeContentArea;
    VBox employeeDashboardPanel;
    
    // Editable field references for profile editing
    Map<String, TextField> editableFields = new HashMap<>();

    // Leave balance mini-stat card label (updated immediately after cancellation/approval)
    Label leaveBalanceMiniLabel = null;
    // Leave status mini-stat card label (updated immediately after submit/cancel/HR action)
    Label leaveStatusMiniLabel = null;
    
    // Security: Track failed password attempts for personal account access
    private int failedPasswordAttempts = 0;
    
    // Employee Management Form Fields
    TextField addEmployee_employeeID;
    TextField addEmployee_firstName;
    TextField addEmployee_lastName;
    ComboBox<String> addEmployee_gender;
    ComboBox<String> addEmployee_civilStatus;
    TextField addEmployee_position;
    TextField addEmployee_salary;
    ComboBox<String> addEmployee_taxStatus;
    TextField addEmployee_phoneNum;
    
    // Auto-refresh scheduler for dashboard statistics
    private ScheduledExecutorService dashboardScheduler;
    private LocalDate lastRefreshDate;
    
    // PayslipView reference for auto-refresh
    PayslipView employeePayslipView;
    
    @SuppressFBWarnings("EI_EXPOSE_REP2")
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
            log.error("Error refreshing dashboard statistics: " + e.getMessage());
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
    @SuppressFBWarnings("EI_EXPOSE_REP2")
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
        scrollPane.setStyle("-fx-background-color: #f5f7fa; -fx-border-color: transparent;");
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
                BaseDashboard.class.getResource("/css/professional-dashboard.css").toExternalForm()
            );
        } catch (Exception e) { log.error("[BaseDashboard] " + e.getMessage()); }
        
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
        selfServiceTab.setContent(empViews.createEmployeeSelfServicePanel());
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
                    finalSelfServiceTab.setContent(empViews.createEmployeeSelfServicePanel());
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
    
    
    
    
    // Create clickable module card — delegates to DashboardWidgetFactory
    protected VBox createHRModuleCard(String title, String description, AppIcons icon, Color accentColor, Runnable onAction) {
        return hrModuleViews.createHRModuleCard(title, description, icon, accentColor, onAction);
    }

    
    
    
    
    
    
    
    
    /**
     * Create Employee Profile content panel
     */
    
    /**
     * Create info row for profile
     */
    
    /**
     * Create Employee Payslip content panel
     */
    
    /**
     * Create Employee Leave content panel
     */
    
    /**
     * Create Employee Attendance content panel
     */
    
    /**
     * Combined Attendance view with two tabs: Clock In/Out and My Timecard.
     */

    /**
     * Clock In/Out panel embedded (extracted from openAttendanceView).
     */

    /**
     * My Attendance view — full timecard with real DB data, date range filter, and Export PDF.
     * Embedded in tab, so no back button needed.
     */

    /**
     * Create Employee Benefits content panel
     */
    
    /**
     * Get employee-specific modules
     */
    
    /**
     * Create modern module card for employee dashboard
     */
    
    // Recent history storage
    List<String[]> recentHistory = new ArrayList<>();
    VBox currentHistoryPanel = null; // Reference to current history panel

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
        histViews.refreshRecentHistoryPanel();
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

    /**
     * Handle module card click - implement business logic
     */
    void handleModuleClick(String moduleTitle) {
        // Add to recent history
        addTransactionToHistory(moduleTitle);

        switch (moduleTitle) {
            // Employee modules
            case "My Profile":
                profViews.showProfilePopup();
                break;
            case "My Payslips":
                // Track payslip access
                addTransactionToHistory("Payslip History Accessed");
                empViews.openPayslipView();
                break;
            case "Leave":
                // Show leave history with option to request new leave
                empViews.showLeaveStatusHistory();
                break;
            case "Attendance":
                navigateInCurrentTab(empViews.createCombinedAttendanceView());
                break;
            case "Password Management":
                // Track password management access
                addTransactionToHistory("Password Settings Accessed");
                helpViews.showPasswordManagementDialog();
                break;
            case "Help & Support":
                addTransactionToHistory("Help Resources Viewed");
                navigateInCurrentTab(helpViews.createEmployeeHelpView());
                break;
            default:
                showAlert("Module", "Opening " + moduleTitle + " module...");
                break;
        }
    }
    
    // Embedded content creators


    @SuppressFBWarnings("BC_VACUOUS_INSTANCEOF")

    // Employee Leave Management page
    /**
     * Main leave page shown when the "Leave" sidebar button is clicked.
     * Shows leave balance stats, leave history with attachment + cancel, and Apply button.
     */

    /**
     * Leave application form. Cancel/submit both return to the Leave Management page.
     */



    // Legacy stage-based openers (kept as fallback)

    /**
     * Open Employee Profile module
     */
    
    /**
     * Get Latest Payslip Information using PayslipService
     */

    /**
     * Returns [statusText, colorHex] for the current employee's latest leave request.
     * Status flow: Sent → Received → Approved / Rejected
     */

    /**
     * Show employee's full leave request history as a full-page view with back button.
     * Includes cancel functionality for leaves 3+ days before start date.
     */
    
    /**
     * Cancel a leave request if it's 3+ days before the start date
     */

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
            log.error("Error in " + getClass().getSimpleName() + ": " + ex.getMessage());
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
            log.error("navigateTo: could not patch back button — " + ignored.getMessage());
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
        } catch (Exception ignored) { log.error("Ignored exception: " + ignored.getMessage()); }
        return false;
    }

    /**
     * Navigate back to whichever home screen belongs to the currently active tab:
     * - My Account tab  → employee self-service panel
     * - Role tab        → role dashboard (polymorphic)
     */
    private void navigateBackToCurrentHome() {
        if (isInSelfServiceTab()) {
            navigateInCurrentTab(empViews.createEmployeeSelfServicePanel());
        } else {
            navigateInCurrentTab(createDashboardContent());
        }
    }

    /**
     * Navigate back to employee self-service dashboard within current tab.
     */
    void navigateBackToEmployeeSelfService() {
        navigateInCurrentTab(empViews.createEmployeeSelfServicePanel());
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
    void navigateBackToDashboard() {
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
        return hrModuleViews.createHRLeaveManagementView();
    }

    // HR Attendance Tracking View

    /**
     * Full HR attendance tracking panel showing all employees' attendance records.
     * Called from the HR dashboard "Attendance Tracking" module card.
     */
    protected VBox createHRAttendanceTrackingView() {
        return hrModuleViews.createHRAttendanceTrackingView();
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


    /**
     * Get current employee's leave balance from the authoritative employee_leave_balances table.
     * Sums available days (total_allocated - days_used) per leave type for the current year.
     */
    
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

    /**
     * Create Leave Balance Card
     */
    VBox createLeaveBalanceCard(String leaveType, String balance, String color, AppIcons icon) {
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

    /**
     * Open Payslip View module
     */
    
    /**
     * Open Leave Request module: full form with leave type selectable by the user.
     * Called from the main Leave module card on the dashboard.
     */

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
    
    /**
     * Open Attendance View module with Clock In/Clock Out, Lunch Break, Overbreak Tracking,
     * DB persistence, overtime column, coloured status text, and minimize-button support.
     */
    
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

    /**
     * Modal dialog that prompts the employee to type an explanatory note for a
     * Late / Overtime / Undertime / Overbreak attendance record.
     * The existing note (if any) is pre-loaded from the DB.
     */

    /**
     * Open Benefits View module
     */
    
    /**
     * Open Help View module
     */
    
    /**
     * Open Employee Management module (HR)
     */
    
    /**
     * Open Attendance Tracking module (HR)
     */
    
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
    
    /**
     * Open Payroll Processing module (HR) - Placeholder for HR role
     * Finance dashboard uses the comprehensive openPayrollProcessing() implementation
     */
    
    /**
     * Create report card for HR Reports
     */
    
    /**
     * Open Performance Management module (HR)
     */
    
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
            default:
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
            default:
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

    /**
     * Handle click on stakeholder card - open department modules
     */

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

        String[] latestPayslipInfo = empViews.getLatestPayslipInfo();
        VBox payslipStat = createMiniStatCard("Latest Payslip", latestPayslipInfo[0], AppIcons.RECEIPT, "#008080");
        payslipStat.setOnMouseClicked(e -> {
            addTransactionToHistory("Latest Payslip Viewed");
            empViews.openLatestPayslip();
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
                            String[] info = empViews.getLatestPayslipInfo();
                            Platform.runLater(() -> {
                                if (payslipStat.getScene() == null) return;
                                payslipValueLabel.setText(info[0]);
                            });
                        } catch (Exception ex) {
                            log.error("Error refreshing latest payslip stat: " + ex.getMessage());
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
            log.error("Could not attach payslip refresh timer: " + e.getMessage());
        }

        // Leave balance stat card with real-time refresh
        VBox leaveStat = createMiniStatCard("Leave Balance", String.format("%.0f days", empViews.getCurrentEmployeeLeaveBalance().getTotalBalance()), AppIcons.LEAVE, "#22c55e");

        // Structure: VBox(card) > [0] HBox(topRow) > [1] Label(valueLabel)
        final Label[] leaveBalanceLabel = new Label[1];

        try {
            HBox topRow = (HBox) leaveStat.getChildren().get(0);
            leaveBalanceLabel[0] = (Label) topRow.getChildren().get(1);
            leaveBalanceMiniLabel = leaveBalanceLabel[0];
        } catch (Exception e) {
            log.error("Error finding leave balance label: " + e.getMessage());
        }
        
        final double[] lastKnownBalance = { -1.0 }; // -1 indicates no previous value

        // Auto-refresh leave balance every 10 seconds on a background thread
        javafx.animation.Timeline leaveBalanceRefreshTimer = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(10), event -> {
                if (leaveStat.getScene() == null) return;
                Thread t = new Thread(() -> {
                    try {
                        LeaveBalanceData currentBalance = empViews.getCurrentEmployeeLeaveBalance();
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
                        log.error("Error checking leave balance: " + e.getMessage());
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
            empViews.showLeaveBalanceDetails();
        });
        leaveStat.setCursor(javafx.scene.Cursor.HAND);

        // Dynamic Leave Status: reads latest request from DB
        String[] latestLeaveInfo = empViews.getLatestLeaveStatusInfo();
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
                        String[] info = empViews.getLatestLeaveStatusInfo();
                        Platform.runLater(() -> {
                            if (leaveStatusStat.getScene() == null) return;
                            leaveStatusValueLabel.setText(info[0]);
                            leaveStatusValueLabel.setTextFill(Color.web(info[1]));
                        });
                    } catch (Exception ignored) { log.error("Ignored exception: " + ignored.getMessage()); }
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
                empViews.showLeaveStatusHistory();
            } catch (Exception ex) {
                log.error("ERROR: Failed to open leave status history: " + ex.getMessage());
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

        List<ModuleCard> employeeModules = empViews.getEmployeeModules();
        int col = 0, row = 0;
        for (ModuleCard module : employeeModules) {
            VBox moduleCard = empViews.createModernModuleCard(module);
            moduleCard.setOnMouseClicked(e -> handleModuleClick(module.getTitle()));
            cardGrid.add(moduleCard, col, row);
            col++;
            if (col > 2) {
                col = 0;
                row++;
            }
        }

        cardsContainer.getChildren().add(cardGrid);

        VBox historyPanel = histViews.createRecentHistoryPanel();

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
    
    /** Loads audit history from DB for the current employee into the given VBox. */
    
    /**
     * Create a dynamic history item
     */

    /**
     * Show full history dialog - loads all entries from DB for current employee
     */
    
    /**
     * Create a history item
     */

    /**
     * Create a mini stat card for the side panel
     */
    protected VBox createMiniStatCard(String title, String value, AppIcons icon, String color) {
        return DashboardWidgetFactory.createMiniStatCard(title, value, icon, color);
    }

    /**
     * Create an editable field for profile editing
     */
    
    /**
     * Create a label that can be toggled with an editable field
     */
    
    /**
     * Toggle edit mode for profile fields
     */
    
    /**
     * Save profile changes to database
     */

    /**
     * Show Profile as a popup dialog
     */
    
    /**
     * Create the profile content card (reusable for both popup and full view)
     */

    /**
     * Create Profile View with back button (kept for compatibility)
     */
    
    
    protected String formatCurrency(double amount) {
        return "₱" + String.format("%,.2f", amount);
    }
    
    
    /**
     * Create an info label for profile sections
     */
    Label createInfoLabel(String text) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", 13));
        label.setTextFill(Color.web("#64748b"));
        label.setMinWidth(140);
        return label;
    }
    
    /**
     * Create a value label for profile sections
     */
    Label createValueLabel(String text) {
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
                log.info("Employee dashboard stats refreshed");
            }
            
        } catch (Exception ex) {
            log.error("Error refreshing dashboard stats: " + ex.getMessage());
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
        hrModuleViews.openHRReports();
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
        maritalCol.setCellValueFactory(d -> { String[] r = d.getValue(); if (r.length <= 7) { log.error("SHORT ROW[maritalCol] len=" + r.length + " row=" + java.util.Arrays.toString(r)); return new javafx.beans.property.SimpleStringProperty(""); } return new javafx.beans.property.SimpleStringProperty(r[7]); });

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
    
    /**
     * Helper method to add phone number input filter
     */
    
    /**
     * Shared method to setup input filters for employee fields (used by both ADD and UPDATE dialogs)
     */

    /**
     * Shared validation method for employee data (used by both ADD and UPDATE dialogs)
     */

    /**
     * Add Employee dialog
     * Sections: Personal Info, Address, Employment, Government IDs, Compensation.
     */
    protected void openAddEmployeeDialog(TableView<String[]> table, java.util.List<String[]> allEmployees) {
        empFormViews.openAddEmployeeDialog(table, allEmployees);
    }
    

    protected void openUpdateEmployeeDialog(String[] employee, TableView<String[]> table, java.util.List<String[]> allEmployees) {
        empFormViews.openUpdateEmployeeDialog(employee, table, allEmployees);
    }
    

    protected void openEmployeeProfileDialog(String employeeId) {
        empFormViews.openEmployeeProfileDialog(employeeId);
    }

    protected void openEmployeeProfileDialog(String employeeId, boolean showSalary) {
        empFormViews.openEmployeeProfileDialog(employeeId, showSalary);
    }
    

    protected VBox createProfileSection(String title, String[][] fields) {
        return empFormViews.createProfileSection(title, fields);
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

        VBox historyPanel = histViews.createRecentHistoryPanel();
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
        } catch (Exception ignored) { log.error("Ignored exception: " + ignored.getMessage()); }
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


    /**
     * IT Help Desk: full ticket management view for IT staff.
     * @param initialStatus pre-set status filter, or null for "All"
     */
    protected VBox createITHelpDeskView(String initialStatus) {
        return itViews.createITHelpDeskView(initialStatus);
    }

    protected HBox createItStatChip(String label, String value, String color) {
        return itViews.createItStatChip(label, value, color);
    }

    protected void openTicketUpdateDialog(String[] row, TableView<String[]> table, Runnable onSaved) {
        itViews.openTicketUpdateDialog(row, table, onSaved);
    }


    /** IT System Monitor: real-time system health view. */
    protected VBox createITSystemMonitorView() {
        return itViews.createITSystemMonitorView();
    }

    protected VBox createSysMetricCard(String title, String value, String color) {
        return itViews.createSysMetricCard(title, value, color);
    }

    protected boolean testDbConnection() {
        return com.motorph.payroll.service.DashboardDataService.testDbConnection();
    }

    /** IT Database Admin: table browser with analyze and optimize operations. */
    protected VBox createITDatabaseAdminView() {
        return itViews.createITDatabaseAdminView();
    }



    /** IT Security: full credential and account management with TabPane. */
    protected VBox createITSecurityView() {
        return itViews.createITSecurityView();
    }


    /** Creates system_audit_log table if it does not yet exist. */

    /** Tab 1: employees without credentials. IT provisions their initial account here. */
    protected ScrollPane buildNewHireSetupPane() {
        return itViews.buildNewHireSetupPane();
    }

    /** Tab 2: all accounts. IT can reset passwords and enable/disable accounts. */
    protected ScrollPane buildAccountMgmtPane() {
        return itViews.buildAccountMgmtPane();
    }

    protected void openCreateAccountDialog(String[] empRow, Runnable onSuccess) {
        itViews.openCreateAccountDialog(empRow, onSuccess);
    }

    protected void openResetPasswordDialog(String empId, String empName, TableView<String[]> table) {
        itViews.openResetPasswordDialog(empId, empName, table);
    }

    /**
     * Generic IT "Coming Soon" feature preview: shows overview and planned features.
     */
    protected VBox createItFeaturePreviewView(String moduleTitle, String description, String color, String[][] features) {
        return itViews.createItFeaturePreviewView(moduleTitle, description, color, features);
    }

    /** HR Employee Relations: grievances, disciplinary actions, recognition cases. */
    protected VBox createHREmployeeRelationsView() {
        return hrViews.createHREmployeeRelationsView();
    }




    /**
     * Admin Dashboard: full system access across all departments.
     * HR: Employee Management (full CRUD), Attendance, Leave.
     * Finance: Payroll Processing, Adjustments, Reports.
     * IT: Help Desk, Security & Accounts, System Maintenance.
     * Reports: Department Reports, Management Overview, Audit Trail.
     */
    protected VBox createAdminDashboard() {
        return adminViews.createAdminDashboard();
    }

    /**
     * Full-height activity log panel for the Admin dashboard.
     * Reads ALL employees' actions from system_audit_log (DB-backed),
     * ordered most-recent-first. Auto-refreshes every 20 seconds.
     */
    protected VBox createAdminActivityPanel() {
        return adminViews.createAdminActivityPanel();
    }

    /**
     * Full-page Audit Trail view: shows all system_audit_log entries with
     * live search/filter controls and a refresh button.
     * Called from the "Audit Trail" module card and the "View All Logs" button.
     */
    protected VBox createAuditTrailView() {
        return adminViews.createAuditTrailView();
    }

    /** Admin System Maintenance: DB status, system health metrics and maintenance actions. */
    protected VBox createSystemMaintenanceView() {
        return adminViews.createSystemMaintenanceView();
    }




    /**
     * Builds a colored section block for the Admin dashboard.
     * Shows a pill-styled header row followed by an HBox of module cards.
     */
    protected VBox createAdminSection(String title, String color, java.util.List<ModuleCfg> modules) {
        return adminViews.createAdminSection(title, color, modules);
    }

    /**
     * Navigate to a sub-view from the Admin Dashboard, patching its back
     * button to return to the Admin Dashboard.
     */
    /** @deprecated Use navigateTo(VBox): delegates to unified polymorphic navigator. */
    protected void navigateAdminTo(VBox view) {
        adminViews.navigateAdminTo(view);
    }

    /** Returns total number of departments from the department table. */
    protected int getDepartmentCount() {
        return adminViews.getDepartmentCount();
    }

    /**
     * Create Management Dashboard for Managers, Directors, Team Leads, and Supervisors.
     * Focuses on team/department oversight: attendance, leave approvals, performance.
     */
    protected VBox createManagementDashboard() {
        return mgmtViews.createManagementDashboard();
    }

    /**
     * Navigate to a sub-view from the Management Dashboard, patching its back
     * button to return to the Management Dashboard instead of the HR Dashboard.
     */
    /** @deprecated Use navigateTo(VBox) instead. */
    protected void navigateMgmtView(VBox view) {
        mgmtViews.navigateMgmtView(view);
    }

    /** Management: Performance Review — team appraisals per quarter. */
    protected VBox createPerformanceReviewView() {
        return mgmtViews.createPerformanceReviewView();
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
        return stkViews.createStakeholderDashboard();
    }

    /**
     * Create quick stat pill for dashboard header
     */

    /**
     * Create activity panel for dashboard bottom section
     */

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
    
    /** Employee Help module: submit IT support tickets and track personal ticket history. */

    /**
     * Management Help & Support view: submit Individual or Team/Group IT tickets,
     * track ticket history, and view key escalation contacts.
     */
    protected VBox createManagementHelpView() {
        return helpViews.createManagementHelpView();
    }

    /**
     * Unified Employee Directory View - adapts based on user role
     * Admin: Full access with salary info and management actions
     * Management: Read-only access without salary info
     */
    protected VBox createUnifiedEmployeeDirectoryView(String userRole) {
        return dirViews.createUnifiedEmployeeDirectoryView(userRole);
    }

    /**
     * Load employee directory data with role-specific access
     */
    protected void loadEmployeeDirectoryData(TableView<String[]> table, Button viewBtn,  TextField searchField, Button searchBtn, Button clearBtn, String userRole) {
        dirViews.loadEmployeeDirectoryData(table, viewBtn, searchField, searchBtn, clearBtn, userRole);
    }

    /**
     * Management Employee Directory: view-only access to employee details.
     * Salary/compensation is hidden (confidential). No Add/Edit/Delete actions.
     */
    protected VBox createManagementEmployeeDirectoryView() {
        return dirViews.createManagementEmployeeDirectoryView();
    }

    /**
     * Management Department Reports view: generates real reports across departments.
     * Report types: Headcount, Attendance Summary, Leave Summary, Productivity Overview.
     */
    protected VBox createManagementDepartmentReportsView() {
        return dirViews.createManagementDepartmentReportsView();
    }

    /** Small contact info block for the Quick Contacts card. */
    protected VBox createContactItem(String dept, String email, String phone) {
        return helpViews.createContactItem(dept, email, phone);
    }

    protected void showWorkInProgressDialog(String featureName) {
        DashboardWidgetFactory.showWorkInProgressDialog(featureName);
    }

    /**
     * Show Help Dialog
     */

    // Employee Information CRUD Methods

    /**
     * Add Employee method
     */

    /**
     * Clear Employee method
     */

    /**
     * Initialize employee form fields
     */

    /**
     * @deprecated replaced by openAddEmployeeDialog(TableView, List) above
     */
    // removed: use openAddEmployeeDialog(TableView, List) instead
    
    // Helper Methods



private String formatSupervisor(String firstName, String lastName) {
        if (firstName == null || lastName == null || (firstName.isEmpty() && lastName.isEmpty())) {
            return "Not specified";
        }
        return firstName + " " + lastName;
    }
    
    
    /**
     * Helper method to create a section box with title
     */
    
    /**
     * Helper method to check if position is top-level (no direct supervisor)
     */
    
    /**
     * Helper method to add a form field to a grid
     */

    
    

    /**
     * Custom Date Picker with Year Range -> Year -> Month -> Date cascade
     * Opens a popup showing year ranges first, then expands to months, then dates
     */
    void showCustomDatePicker(javafx.scene.control.TextField targetField, javafx.stage.Window owner) {
        empFormViews.showCustomDatePicker(targetField, owner);
    }
    
    /**
     * Payroll Processing view (in-tab), with back button to Finance dashboard.
     * Implements comprehensive payroll calculations with actual attendance data,
     * SSS brackets, PhilHealth, Pag-IBIG, and progressive tax deductions.
     */
    protected VBox createPayrollProcessingView() {
        return prViews.createPayrollProcessingView();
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
    
    /**
     * Financial Reports: Payroll Monthly Summary Report.
     * Style mirrors Hopya Monthly Summary Report tab.
     * Grouped column headers: SSS / PhilHealth / Pag-IBIG / BIR.
     */
    @SuppressWarnings("unchecked")
    protected VBox createFinancialReportsView() {
        return prViews.createFinancialReportsView();
    }


    /** Builds a String[]-backed leaf TableColumn for the payroll summary report. */

    /**
     * Attendance Timecard Report
     * Generates employee timecard PDF with attendance records
     */
    protected VBox createAttendanceTimecardView() {
        return prViews.createAttendanceTimecardView();
    }

    /**
     * Open Payroll Adjustments module
     * Allows authorized users to search, view, and delete payroll records
     * Supports filtering by department, individual employee, or company-wide
     */
    protected VBox createPayrollAdjustmentsView() {
        return prViews.createPayrollAdjustmentsView();
    }
    
    /**
     * Verify user password before allowing access to personal account
     * Prevents unauthorized access when colleagues are helping
     * Implements account lockout after 3 failed attempts
     */
    boolean verifyPasswordForPersonalAccess() {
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
        return prViews.createBudgetPlanningView();
    }

    // ── Payroll Approval (Finance Supervisor) ───────────────────────────────


    protected VBox createPayrollApprovalView() {
        return prViews.createPayrollApprovalView();
    }



    // ── IT Access Request Approval (IT Supervisor) ───────────────────────────


    protected VBox createITAccessRequestApprovalView() {
        return prViews.createITAccessRequestApprovalView();
    }

    protected void openSubmitAccessRequestDialog(Runnable onSuccess) {
        prViews.openSubmitAccessRequestDialog(onSuccess);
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
