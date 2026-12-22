package com.motorph.payroll.javafx.dashboard;

import com.motorph.payroll.javafx.AppIcons;
import com.motorph.payroll.javafx.BaseDashboard;
import com.motorph.payroll.model.auth.User;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * HR Department dashboard.
 * Owns only the HR homepage; all shared views (leave, attendance) are inherited
 * from BaseDashboard. Navigation uses the inherited navigateTo() so back buttons
 * return here polymorphically regardless of which shared view is opened.
 */
public class HRDashboard extends BaseDashboard implements RoleDashboard {

    public HRDashboard(User user) {
        super(user);
    }

    @Override
    public VBox createDashboardContent() {
        return buildHRHomepage();
    }

    @Override public String getTabTitle()         { return "HR Dashboard"; }
    @Override public ImageView getTabIcon()        { return AppIcons.TEAM.toImageView(16); }
    @Override public String getDashboardTabTitle() { return getTabTitle(); }
    @Override public ImageView getDashboardTabIcon(){ return getTabIcon(); }

    /**
     * Builds the HR homepage: 3 stat cards and 6 module cards.
     * Shared sub-views (leave, attendance) are inherited from BaseDashboard.
     */
    private VBox buildHRHomepage() {
        int[] _hs = com.motorph.payroll.service.DashboardDataService.getBatchedHRStats();
        int actualEmployeeCount = _hs[0], employeesOnLeave = _hs[1];

        List<StatCardCfg> stats = new java.util.ArrayList<>(List.of(
            new StatCardCfg("Total Employees", String.valueOf(actualEmployeeCount),
                AppIcons.TEAM, "#008080",
                () -> {
                    addTransactionToHistory("Employee Management Accessed");
                    navigateTo(createEmployeeManagementCardWithBack());
                },
                () -> String.valueOf(getActualEmployeeCount())),

            new StatCardCfg("Present Today", String.valueOf(getEmployeesPresentToday()),
                AppIcons.ATTENDANCE, "#22c55e",
                () -> {
                    addTransactionToHistory("Attendance Details Viewed");
                    int clocked = getEmployeesPresentToday();
                    int lv      = getEmployeesOnLeaveToday();
                    int tot     = getActualEmployeeCount();
                    int absent  = Math.max(0, tot - clocked - lv);
                    Alert a = new Alert(Alert.AlertType.CONFIRMATION);
                    a.setTitle("Attendance \u2014 Today");
                    a.setHeaderText("Today's Attendance Summary");
                    a.setContentText(
                        "Clocked In Today :  " + clocked + " employee(s)\n" +
                        "On Approved Leave:  " + lv      + " employee(s)\n" +
                        "Not Yet Arrived  :  " + absent  + " employee(s)\n" +
                        "Total Active     :  " + tot     + " employee(s)\n\n" +
                        "\u26a0 Attendance is tracked via clock-in/clock-out,\n" +
                        "  not by system logins.\n\nOpen Attendance Tracking?");
                    a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    a.showAndWait().ifPresent(r -> {
                        if (r == ButtonType.YES) navigateTo(createHRAttendanceTrackingView());
                    });
                },
                () -> String.valueOf(getEmployeesPresentToday())),

            new StatCardCfg("On Leave Today", String.valueOf(employeesOnLeave),
                AppIcons.LEAVE, "#d97706",
                () -> {
                    addTransactionToHistory("Leave Details Viewed");
                    showAlert("Leave Today",
                        "On Leave Today: " + getEmployeesOnLeaveToday() + " employees");
                },
                () -> String.valueOf(getEmployeesOnLeaveToday()))
        ));

        if (currentUser.isSupervisor()) {
            stats.add(new StatCardCfg("Pending Approvals", String.valueOf(getPendingLeaveCount()),
                AppIcons.APPROVAL, "#f59e0b",
                () -> {
                    addTransactionToHistory("Leave Approvals Accessed");
                    navigateTo(createHRLeaveManagementView());
                },
                () -> String.valueOf(getPendingLeaveCount())));
        }

        List<ModuleCfg> modules = new java.util.ArrayList<>(List.of(
            new ModuleCfg(AppIcons.TEAM,      "Employee Management", "Add, edit, delete employees",    "#008080",
                () -> { addTransactionToHistory("Employee Management Accessed");
                        navigateTo(createEmployeeManagementCardWithBack()); }),
            new ModuleCfg(AppIcons.ATTENDANCE,"Attendance Tracking", "Monitor time and attendance",    "#22c55e",
                () -> { addTransactionToHistory("Attendance Tracking Accessed");
                        navigateTo(createHRAttendanceTrackingView()); }),
            new ModuleCfg(AppIcons.LEAVE,     "Leave Management",    "Process leave requests",         "#d97706",
                () -> { addTransactionToHistory("Leave Management Accessed");
                        navigateTo(createHRLeaveManagementView()); }),
            new ModuleCfg(AppIcons.TEAM,      "Employee Relations",  "Manage employee relations",      "#3b82f6",
                () -> { addTransactionToHistory("Employee Relations Accessed");
                        navigateTo(createHREmployeeRelationsView()); }),
            new ModuleCfg(AppIcons.ANALYTICS, "HR Reports",          "Generate analytics and reports", "#8b5cf6",
                () -> { addTransactionToHistory("HR Reports Accessed");
                        navigateTo(createManagementDepartmentReportsView()); }),
            new ModuleCfg(AppIcons.CLIPBOARD, "Performance",         "Employee evaluations",           "#dc2626",
                () -> { addTransactionToHistory("Performance Accessed");
                        navigateTo(createPerformanceReviewView()); })
        ));

        String title = currentUser.isSupervisor()
            ? "HR Management Dashboard"
            : "HR Department Dashboard";
        return createRoleCardDashboard(title, stats, modules);
    }
}
