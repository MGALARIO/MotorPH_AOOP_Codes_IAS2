package com.motorph.payroll.javafx.dashboard;

import com.motorph.payroll.javafx.AppIcons;
import com.motorph.payroll.javafx.BaseDashboard;
import com.motorph.payroll.model.auth.User;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

/**
 * Dashboard for the EMPLOYEE role.
 * The employee screen has no dedicated role tab; BaseDashboard.createContentArea()
 * handles the EMPLOYEE case directly. This class satisfies the role hierarchy
 * so DashboardFactory can treat all roles uniformly.
 */
public class EmployeeDashboard extends BaseDashboard implements RoleDashboard {

    public EmployeeDashboard(User user) {
        super(user);
    }

    @Override
    public VBox createDashboardContent() {
        return createEmployeeCardDashboard();
    }

    @Override
    public String getTabTitle() { return "My Dashboard"; }

    @Override
    public ImageView getTabIcon() { return AppIcons.PROFILE.toImageView(16); }

    @Override
    public String getDashboardTabTitle() { return getTabTitle(); }

    @Override
    public ImageView getDashboardTabIcon() { return getTabIcon(); }
}
