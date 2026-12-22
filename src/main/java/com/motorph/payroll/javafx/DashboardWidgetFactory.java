package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Stateless factory for reusable dashboard UI widgets.
 *
 * Extracted from BaseDashboard to apply the Single Responsibility Principle:
 * this class owns only the creation of shared visual components (cards,
 * buttons, headers, dialogs). BaseDashboard delegates to it so that the
 * widget-building logic is centralised and testable without a live Stage.
 *
 * All methods are static — no instance is ever needed.
 */
public final class DashboardWidgetFactory {

    private DashboardWidgetFactory() {}

    /**
     * Creates a clickable module card used on HR, Finance, IT and Management dashboards.
     */
    public static VBox createHRModuleCard(String title, String description,
                                          AppIcons icon, Color accentColor,
                                          Runnable onAction) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(22));
        card.setSpacing(10);
        card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; " +
                      "-fx-cursor: hand; -fx-border-color: #e2e8f0; " +
                      "-fx-border-width: 1; -fx-border-radius: 10;");
        card.setPrefSize(240, 155);
        card.setMaxSize(240, 155);
        card.setAlignment(Pos.CENTER);

        ImageView iconView = icon.toImageView(32);

        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        titleLabel.setTextFill(Color.rgb(30, 41, 59));
        titleLabel.setAlignment(Pos.CENTER);

        Label descLabel = new Label(description);
        descLabel.setFont(Font.font("Segoe UI", 12));
        descLabel.setTextFill(Color.rgb(100, 116, 139));
        descLabel.setWrapText(false);
        descLabel.setMaxWidth(180);
        descLabel.setAlignment(Pos.CENTER);

        card.getChildren().addAll(iconView, titleLabel, descLabel);

        String accentHex = String.format("#%02x%02x%02x",
            (int)(accentColor.getRed() * 255),
            (int)(accentColor.getGreen() * 255),
            (int)(accentColor.getBlue() * 255));

        card.setOnMouseEntered(e ->
            card.setStyle("-fx-background-color: #e0f2f1; -fx-background-radius: 10; " +
                          "-fx-cursor: hand; -fx-border-color: " + accentHex + "; " +
                          "-fx-border-width: 1; -fx-border-radius: 10; " +
                          "-fx-effect: dropshadow(gaussian, rgba(0,128,128,0.25), 12, 0, 0, 4);"));
        card.setOnMouseExited(e ->
            card.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 10; " +
                          "-fx-cursor: hand; -fx-border-color: #e2e8f0; " +
                          "-fx-border-width: 1; -fx-border-radius: 10;"));
        card.setOnMouseClicked(e -> onAction.run());

        return card;
    }

    /**
     * Creates a summary stat card with an accent bar on the left edge.
     */
    public static VBox createSummaryCard(String title, String value,
                                         AppIcons icon, String accentColor) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(178);
        card.setMinWidth(150);
        card.setStyle(
            "-fx-background-color: " + accentColor + ", white;" +
            "-fx-background-insets: 0, 0 0 0 4;" +
            "-fx-background-radius: 8, 4 8 8 4;" +
            "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.07), 5, 0, 0, 2);"
        );

        HBox topRow = new HBox(10);
        topRow.setAlignment(Pos.CENTER_LEFT);
        ImageView iconView = icon.toImageView(26);
        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 26));
        valueLabel.setTextFill(Color.web("#1e293b"));
        topRow.getChildren().addAll(iconView, valueLabel);

        Label titleLabel = new Label(title.toUpperCase());
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 10));
        titleLabel.setTextFill(Color.web("#64748b"));
        titleLabel.setWrapText(true);

        card.getChildren().addAll(topRow, titleLabel);
        return card;
    }

    /**
     * Creates a compact mini stat chip for sidebars and header rows.
     */
    public static VBox createMiniStatCard(String title, String value,
                                          AppIcons icon, String color) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(15));
        card.setPrefSize(180, 90);
        card.setMaxSize(180, 90);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 10;" +
                     "-fx-border-color: " + color + "40; -fx-border-width: 1; -fx-border-radius: 10;" +
                     "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 8, 0, 0, 2);");
        card.setAlignment(Pos.CENTER);

        HBox topRow = new HBox(10);
        topRow.setAlignment(Pos.CENTER);

        StackPane iconCircle = new StackPane();
        iconCircle.setMinSize(32, 32);
        iconCircle.setMaxSize(32, 32);
        iconCircle.setStyle("-fx-background-color: " + color + "15; -fx-background-radius: 16;");
        ImageView iconView = icon.toImageView(16);
        iconCircle.getChildren().add(iconView);

        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        valueLabel.setTextFill(Color.web(color));

        topRow.getChildren().addAll(iconCircle, valueLabel);

        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", 12));
        titleLabel.setTextFill(Color.web("#64748b"));
        titleLabel.setAlignment(Pos.CENTER);

        card.getChildren().addAll(topRow, titleLabel);

        card.setOnMouseEntered(e ->
            card.setStyle("-fx-background-color: white; -fx-background-radius: 10;" +
                         "-fx-border-color: " + color + "60; -fx-border-width: 1.5; -fx-border-radius: 10;" +
                         "-fx-effect: dropshadow(gaussian, " + color + "30, 10, 0, 0, 3);"));
        card.setOnMouseExited(e ->
            card.setStyle("-fx-background-color: white; -fx-background-radius: 10;" +
                         "-fx-border-color: " + color + "40; -fx-border-width: 1; -fx-border-radius: 10;" +
                         "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 8, 0, 0, 2);"));

        return card;
    }

    /**
     * Creates a professionally styled back/navigation button.
     */
    public static Button createStandardBackButton(String buttonText) {
        Button backBtn = new Button(buttonText);
        final String baseStyle =
            "-fx-background-color: #6b7280; " +
            "-fx-text-fill: #ffffff; " +
            "-fx-font-family: 'Segoe UI', Arial, sans-serif; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: 600; " +
            "-fx-padding: 8px 16px; " +
            "-fx-background-radius: 6px; " +
            "-fx-border-color: #4b5563; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 6px; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(107, 114, 128, 0.25), 3, 0, 0, 1);";
        final String hoverStyle =
            "-fx-background-color: #4b5563; " +
            "-fx-text-fill: #ffffff; " +
            "-fx-font-family: 'Segoe UI', Arial, sans-serif; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: 600; " +
            "-fx-padding: 8px 16px; " +
            "-fx-background-radius: 6px; " +
            "-fx-border-color: #374151; " +
            "-fx-border-width: 1px; " +
            "-fx-border-radius: 6px; " +
            "-fx-cursor: hand; " +
            "-fx-effect: dropshadow(gaussian, rgba(75, 85, 99, 0.35), 4, 0, 0, 1);";

        backBtn.setStyle(baseStyle);
        backBtn.setOnMouseEntered(e -> backBtn.setStyle(hoverStyle));
        backBtn.setOnMouseExited(e -> backBtn.setStyle(baseStyle));
        return backBtn;
    }

    /**
     * Creates a standard page header: back button on the left, title on the right.
     */
    public static HBox createStandardHeader(String backButtonText,
                                            String titleText,
                                            String titleColor) {
        Button backBtn = createStandardBackButton(backButtonText);

        Label title = new Label(titleText);
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        title.setStyle("-fx-text-fill: " + (titleColor != null ? titleColor : "#1e293b") + ";");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(backBtn, spacer, title);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-padding: 0 0 20px 0;");
        return header;
    }

    /**
     * Shows a modal "Oops, you caught me!" work-in-progress dialog.
     */
    public static void showWorkInProgressDialog(String featureName) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(featureName);
        dialog.setWidth(420);
        dialog.setHeight(175);
        dialog.setResizable(false);

        VBox layout = new VBox(14);
        layout.setPadding(new Insets(36, 40, 28, 40));
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-background-color:#f8fafc;");

        Label headline = new Label("Oops, you caught me!");
        headline.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        headline.setTextFill(Color.web("#0f172a"));
        headline.setAlignment(Pos.CENTER);

        Label sub = new Label("Just an additional feature here.\nStill a work in progress. Check back soon!");
        sub.setFont(Font.font("Segoe UI", 13));
        sub.setTextFill(Color.web("#0f172a"));
        sub.setAlignment(Pos.CENTER);
        sub.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        layout.getChildren().addAll(headline, sub);
        dialog.setScene(new Scene(layout));
        dialog.show();
    }
}
