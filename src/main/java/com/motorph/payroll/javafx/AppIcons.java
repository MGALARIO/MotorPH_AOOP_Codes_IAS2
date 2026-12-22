package com.motorph.payroll.javafx;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Centralised icon registry for the MotorPH Payroll System.
 *
 * Each constant maps a logical icon name to its PNG resource path under
 * /icons/emoji/.  Use {@link #toImageView(double)} to get a sized ImageView
 * that can be placed directly in any JavaFX layout.
 *
 * Adding a new icon: drop the PNG into src/main/resources/icons/emoji/,
 * then add an enum constant here pointing to it.
 */
public enum AppIcons {

    // Branding
    MOTORCYCLE       ("/icons/emoji/motorcycle-1f3cd.png"),
    MOTORCYCLE_WHITE ("/icons/emoji/motorcycle-white.png"),

    // People
    PROFILE     ("/icons/emoji/profile-1f464.png"),
    TEAM        ("/icons/emoji/team-1f465.png"),

    // Documents & Payroll
    DOCUMENT    ("/icons/emoji/payslip-1f4c4.png"),
    RECEIPT     ("/icons/emoji/receipt-1f9fe.png"),

    // Time & Scheduling
    ATTENDANCE  ("/icons/emoji/attendance-calendar-1f4c5.png"),
    LEAVE       ("/icons/emoji/leave-beach-1f3d6.png"),
    CLOCK       ("/icons/fontawesome/clock.svg"),        // no emoji equivalent; uses FontAwesome
    EXIT        ("/icons/emoji/settings-2699.png"),      // no exit-door emoji; reuses settings icon

    // Finance
    MONEY       ("/icons/emoji/benefits-moneybag-1f4b0.png"),
    CREDIT_CARD ("/icons/emoji/credit-card-1f4b3.png"),

    // Analytics & Reporting
    ANALYTICS   ("/icons/emoji/analytics-1f4ca.png"),
    TRENDING_UP ("/icons/emoji/trending-1f4c8.png"),

    // System & Administration
    SETTINGS    ("/icons/emoji/settings-2699.png"),
    TOOL        ("/icons/emoji/tool-1f527.png"),
    DATABASE    ("/icons/emoji/database-1f4be.png"),
    SECURITY    ("/icons/emoji/security-1f512.png"),
    SHIELD      ("/icons/emoji/shield-1f6e1.png"),
    INTEGRATION ("/icons/emoji/integration-1f517.png"),
    BUILDING    ("/icons/emoji/building-1f3e2.png"),
    GLOBE       ("/icons/emoji/globe-1f310.png"),
    CLIPBOARD   ("/icons/emoji/clipboard-1f4cb.png"),

    // Actions
    APPROVAL    ("/icons/emoji/approval-2705.png"),
    TARGET      ("/icons/emoji/target-1f3af.png"),
    CALCULATION ("/icons/emoji/calculation-1f9ee.png"),
    GOVERNMENT  ("/icons/emoji/government-1f3db.png"),

    // General UI
    HOME        ("/icons/emoji/home-1f3e0.png"),
    BOOKS       ("/icons/emoji/books-1f4da.png"),
    HELP        ("/icons/emoji/help-question-2753.png"),
    WARNING     ("/icons/emoji/warning-26a0.png"),
    CHECKMARK   ("/icons/emoji/checkmark-2713.png"),
    CROSS       ("/icons/emoji/cross-274c.png"),
    PAPERCLIP   ("/icons/emoji/paperclip-1f4ce.png"),
    CALENDAR    ("/icons/emoji/calendar-1f4c5.png"),
    CHART       ("/icons/emoji/chart-1f4ca.png"),
    PEOPLE      ("/icons/emoji/people-1f465.png"),
    WAVE        ("/icons/emoji/wave-1f44b.png");

    private final String resourcePath;

    AppIcons(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    /**
     * Returns a new {@link ImageView} loaded from the icon's resource path,
     * sized to {@code size × size} pixels with aspect-ratio preservation.
     *
     * @param size desired width and height in pixels
     * @return a ready-to-use ImageView, or an empty one if the resource is missing
     */
    public ImageView toImageView(double size) {
        try {
            Image image = new Image(
                AppIcons.class.getResourceAsStream(resourcePath),
                size, size, true, true
            );
            ImageView view = new ImageView(image);
            view.setFitWidth(size);
            view.setFitHeight(size);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            return view;
        } catch (Exception e) {
            return new ImageView();
        }
    }
}
