package com.motorph.payroll.javafx;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class HistoryViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(HistoryViews.class);

    private final BaseDashboard d;

    HistoryViews(BaseDashboard d) {
        this.d = d;
    }

    void refreshRecentHistoryPanel() {
        if (d.currentHistoryPanel != null) {
            javafx.scene.Node historyItemsNode = d.currentHistoryPanel.lookup("#historyItemsContainer");
            if (historyItemsNode instanceof VBox) {
                VBox historyItems = (VBox) historyItemsNode;
                loadHistoryFromDatabase(historyItems);
            }
        }
    }

    VBox createRecentHistoryPanel() {
        VBox historyPanel = new VBox(15);
        historyPanel.setPadding(new Insets(20));
        historyPanel.setPrefWidth(340);
        historyPanel.setMaxWidth(340);
        historyPanel.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-width: 1; -fx-border-radius: 10; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.1), 5, 0, 0, 3);");
        
        // Store reference for auto-refresh
        d.currentHistoryPanel = historyPanel;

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

    void loadHistoryFromDatabase(VBox historyItems) {
        historyItems.getChildren().clear();
        java.util.List<String[]> dbHistory = com.motorph.payroll.service.DashboardDataService
            .getAuditLogForEmployee(d.currentUser.getEmployeeId(), 10);
        
        if (!dbHistory.isEmpty()) {
            // Sync in-memory list with DB
            d.recentHistory.clear();
            for (String[] row : dbHistory) {
                String performedAt = row[3] != null ? row[3] : "";
                String action = row[2] != null ? row[2] : "";
                String color = d.getTransactionColor(action);
                d.recentHistory.add(new String[]{performedAt, action, color});
            }
        }
        
        int itemsToShow = Math.min(5, d.recentHistory.size());
        for (int i = 0; i < itemsToShow; i++) {
            String[] historyEntry = d.recentHistory.get(i);
            String time = historyEntry[0];
            String description = historyEntry[1];
            String color = historyEntry[2];
            VBox item = createDynamicHistoryItem(description, time, color);
            historyItems.getChildren().add(item);
        }
        
        if (d.recentHistory.isEmpty()) {
            VBox placeholderItem = createDynamicHistoryItem("No recent activity", "", "#94a3b8");
            historyItems.getChildren().add(placeholderItem);
        }
    }

    VBox createDynamicHistoryItem(String description, String time, String color) {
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

    void showFullHistory() {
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
            .getAuditLogForEmployee(d.currentUser.getEmployeeId(), 50);
        
        if (fullHistory.isEmpty()) {
            Label emptyLabel = new Label("No recent activity to display.");
            emptyLabel.setFont(Font.font("Segoe UI", 14));
            emptyLabel.setTextFill(Color.web("#64748b"));
            historyList.getChildren().add(emptyLabel);
        } else {
            for (String[] row : fullHistory) {
                String performedAt = row[3] != null ? row[3] : "";
                String action = row[2] != null ? row[2] : "";
                String color = d.getTransactionColor(action);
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

    VBox createHistoryItem(String title, String description, String time, AppIcons icon) {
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
}
