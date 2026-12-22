package com.motorph.payroll.javafx.dashboard;

import com.motorph.payroll.javafx.AppIcons;
import com.motorph.payroll.javafx.BaseDashboard;
import com.motorph.payroll.model.auth.User;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * IT Department dashboard.
 * Owns only the IT homepage; all shared views (help desk, security) are inherited
 * from BaseDashboard.
 */
public class ITDashboard extends BaseDashboard implements RoleDashboard {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ITDashboard.class);


    public ITDashboard(User user) {
        super(user);
    }

    @Override public VBox createDashboardContent()   { return buildITHomepage(); }
    @Override public String getTabTitle()             { return "IT Dashboard"; }
    @Override public ImageView getTabIcon()           { return AppIcons.SECURITY.toImageView(16); }
    @Override public String getDashboardTabTitle()    { return getTabTitle(); }
    @Override public ImageView getDashboardTabIcon()  { return getTabIcon(); }

    /**
     * Builds the IT homepage: 3 ticket-count stat cards and 6 module cards.
     * A 10-second auto-refresh Timeline updates the ticket counts without rebuilding
     * the entire view. The timeline stops when the VBox leaves the scene to prevent
     * resource leaks during navigation.
     */
    private VBox buildITHomepage() {
        int[] tc = getItTicketCounts();

        List<StatCardCfg> stats = List.of(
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

        List<ModuleCfg> modules = new java.util.ArrayList<>(List.of(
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
        ));

        if (currentUser.isSupervisor()) {
            modules.add(new ModuleCfg(AppIcons.APPROVAL, "Access Request Review",
                "Review and approve elevated access requests", "#dc2626",
                () -> { addTransactionToHistory("Access Request Review Accessed");
                        navigateInCurrentTab(createITAccessRequestApprovalView()); }));
        }

        String itTitle = currentUser.isSupervisor()
            ? "IT Management & System Administration"
            : "System Administration & IT Support";
        VBox itDash = createRoleCardDashboard(itTitle, stats, modules);

        // Crawl the VBox structure produced by createRoleCardDashboard() to obtain
        // the three value Labels and wire up the 10-second auto-refresh.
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
        } catch (Exception ignored) {
            log.error("ITDashboard: could not wire auto-refresh — " + ignored.getMessage());
        }

        return itDash;
    }
}
