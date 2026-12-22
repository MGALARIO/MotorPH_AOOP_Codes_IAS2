package com.motorph.payroll.javafx.dashboard;

import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

/**
 * Contract for every role-specific dashboard.
 * Each role (HR, Finance, IT, Admin, Management, Employee) provides its own
 * implementation so that the orchestrator (BaseDashboard) can treat
 * them uniformly, satisfying the Open/Closed and Dependency Inversion
 * principles.
 */
public interface RoleDashboard {

    /**
     * Build and return the root content node for this role's dashboard tab.
     */
    VBox createDashboardContent();

    /**
     * Human-readable label shown on the dashboard tab.
     */
    String getTabTitle();

    /**
     * Optional icon shown beside the tab title.
     * Implementations may return {@code null} to omit an icon.
     */
    ImageView getTabIcon();

    /**
     * Title displayed on the main dashboard tab header.
     * Defaults to {@link #getTabTitle()} so existing subclasses need not override.
     */
    default String getDashboardTabTitle() {
        return getTabTitle();
    }

    /**
     * Icon displayed on the main dashboard tab header.
     * Defaults to {@link #getTabIcon()} so existing subclasses need not override.
     */
    default ImageView getDashboardTabIcon() {
        return getTabIcon();
    }
}
