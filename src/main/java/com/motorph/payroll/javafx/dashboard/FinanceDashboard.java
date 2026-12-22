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
 * Finance / Payroll department dashboard.
 * Owns only the Finance homepage; payroll processing and financial reports
 * views are inherited from BaseDashboard.
 */
public class FinanceDashboard extends BaseDashboard implements RoleDashboard {

    public FinanceDashboard(User user) {
        super(user);
    }

    @Override public VBox createDashboardContent()   { return buildFinanceHomepage(); }
    @Override public String getTabTitle()             { return "Finance Dashboard"; }
    @Override public ImageView getTabIcon()           { return AppIcons.MONEY.toImageView(16); }
    @Override public String getDashboardTabTitle()    { return getTabTitle(); }
    @Override public ImageView getDashboardTabIcon()  { return getTabIcon(); }

    private VBox buildFinanceHomepage() {
        double[] ps = getMonthlyPayrollStats();
        String gFmt = ps[0] > 0 ? "\u20b1" + fmtCompact(ps[0]) : "\u2014";
        String dFmt = ps[1] > 0 ? "\u20b1" + fmtCompact(ps[1]) : "\u2014";
        String nFmt = ps[2] > 0 ? "\u20b1" + fmtCompact(ps[2]) : "\u2014";

        List<StatCardCfg> stats = List.of(
            new StatCardCfg("Monthly Payroll", gFmt, AppIcons.MONEY, "#3b82f6",
                () -> {
                    double[] s = getMonthlyPayrollStats();
                    String mon = java.time.YearMonth.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy"));
                    Alert a = new Alert(Alert.AlertType.CONFIRMATION);
                    a.setTitle("Monthly Payroll \u2014 " + mon);
                    a.setHeaderText("Payroll Summary for " + mon);
                    a.setContentText(
                        "Gross Payroll    :  \u20b1" + String.format("%,.2f", s[0]) + "\n" +
                        "Total Deductions :  \u20b1" + String.format("%,.2f", s[1]) + "\n" +
                        "Net Payroll      :  \u20b1" + String.format("%,.2f", s[2]) + "\n\n" +
                        (s[0] == 0 ? "\u26a0 No payroll data. Run Payroll Processing first.\n\n" : "") +
                        "Open Payroll Processing?");
                    a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    a.showAndWait().ifPresent(r -> {
                        if (r == ButtonType.YES) navigateInCurrentTab(createPayrollProcessingView());
                    });
                },
                () -> { double[] s = getMonthlyPayrollStats(); return s[0] > 0 ? "\u20b1" + fmtCompact(s[0]) : "\u2014"; }),

            new StatCardCfg("Total Deductions", dFmt, AppIcons.GOVERNMENT, "#22c55e",
                () -> {
                    double[] s = getMonthlyPayrollStats();
                    Alert a = new Alert(Alert.AlertType.CONFIRMATION);
                    a.setTitle("Deductions This Month");
                    a.setHeaderText("Statutory Deductions Summary");
                    a.setContentText(
                        "Total Deductions :  \u20b1" + String.format("%,.2f", s[1]) + "\n\n" +
                        "Includes: SSS, PhilHealth, Pag-IBIG, Withholding Tax\n\n" +
                        (s[1] == 0 ? "\u26a0 No deduction data. Run Payroll Processing first.\n\n" : "") +
                        "Open Financial Reports?");
                    a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    a.showAndWait().ifPresent(r -> {
                        if (r == ButtonType.YES) navigateInCurrentTab(createFinancialReportsView());
                    });
                },
                () -> { double[] s = getMonthlyPayrollStats(); return s[1] > 0 ? "\u20b1" + fmtCompact(s[1]) : "\u2014"; }),

            new StatCardCfg("Net Payroll", nFmt, AppIcons.ANALYTICS, "#8b5cf6",
                () -> {
                    double[] s = getMonthlyPayrollStats();
                    Alert a = new Alert(Alert.AlertType.CONFIRMATION);
                    a.setTitle("Net Payroll This Month");
                    a.setHeaderText("Net Payroll Disbursement");
                    a.setContentText(
                        "Net Payroll      :  \u20b1" + String.format("%,.2f", s[2]) + "\n" +
                        "Gross            :  \u20b1" + String.format("%,.2f", s[0]) + "\n" +
                        "Deductions       :  \u20b1" + String.format("%,.2f", s[1]) + "\n\n" +
                        (s[2] == 0 ? "\u26a0 No net payroll data. Run Payroll Processing first.\n\n" : "") +
                        "Open Financial Reports?");
                    a.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
                    a.showAndWait().ifPresent(r -> {
                        if (r == ButtonType.YES) navigateInCurrentTab(createFinancialReportsView());
                    });
                },
                () -> { double[] s = getMonthlyPayrollStats(); return s[2] > 0 ? "\u20b1" + fmtCompact(s[2]) : "\u2014"; })
        );

        List<ModuleCfg> modules = new java.util.ArrayList<>(List.of(
            new ModuleCfg(AppIcons.MONEY,     "Payroll Processing",  "Calculate and process salaries",     "#3b82f6",
                () -> { addTransactionToHistory("Payroll Processing Accessed");  navigateInCurrentTab(createPayrollProcessingView()); }),
            new ModuleCfg(AppIcons.SETTINGS,  "Payroll Adjustments", "Correct and adjust payroll records", "#22c55e",
                () -> { addTransactionToHistory("Payroll Adjustments Accessed"); navigateTo(createPayrollAdjustmentsView()); }),
            new ModuleCfg(AppIcons.ANALYTICS, "Budget Planning",     "Department budget allocation",       "#d97706",
                () -> { addTransactionToHistory("Budget Planning Accessed");     navigateInCurrentTab(createBudgetPlanningView()); }),
            new ModuleCfg(AppIcons.DOCUMENT,  "Financial Reports",   "P&L, balance sheets",               "#8b5cf6",
                () -> { addTransactionToHistory("Financial Reports Accessed");   navigateInCurrentTab(createFinancialReportsView()); })
        ));

        if (currentUser.isSupervisor()) {
            modules.add(new ModuleCfg(AppIcons.APPROVAL, "Payroll Approval",
                "Review and authorise payroll disbursements", "#0891b2",
                () -> { addTransactionToHistory("Payroll Approval Accessed");
                        navigateTo(createPayrollApprovalView()); }));
        }

        String title = currentUser.isSupervisor()
            ? "Financial Management & Payroll Oversight"
            : "Financial Management & Payroll Processing";
        return createRoleCardDashboard(title, stats, modules);
    }
}
