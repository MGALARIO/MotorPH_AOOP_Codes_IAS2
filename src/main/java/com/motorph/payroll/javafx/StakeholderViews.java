package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import com.motorph.payroll.javafx.BaseDashboard.StakeholderCard;

/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class StakeholderViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StakeholderViews.class);

    private final BaseDashboard d;

    StakeholderViews(BaseDashboard d) {
        this.d = d;
    }

    VBox createStakeholderDashboard() {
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

    HBox createQuickStat(String label, String value, String color) {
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

    VBox createActivityPanel() {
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

    VBox createStakeholderCard(StakeholderCard card) {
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

    void handleStakeholderCardClick(StakeholderCard card) {
        javafx.scene.Node content = null;
        switch (card.getDepartmentCode()) {
            case "HR":        content = d.createHRDepartmentDashboard();        break;
            case "FINANCE":   content = d.createFinanceDepartmentDashboard();   break;
            // case "EMPLOYEES": content = createEmployeeDashboardPanel();       break;
            case "IT":        content = d.createITDepartmentDashboard();        break;
            case "EXECUTIVE": content = d.createAdminDashboard(); break;
            default: break;
        }
        if (content != null) d.navigateInCurrentTab(content);
    }
}
