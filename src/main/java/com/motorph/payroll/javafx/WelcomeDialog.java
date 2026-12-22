package com.motorph.payroll.javafx;

import com.motorph.payroll.model.auth.User;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * WelcomeDialog - Displays a welcome screen after successful login
 * Automatically transitions to dashboard after a few seconds with loading indicator
 */
public class WelcomeDialog {
    
    private Stage welcomeStage;
    private boolean continueToDashboard = false;
    private PauseTransition autoCloseTransition;
    
    public WelcomeDialog(User user) {
        createWelcomeDialog(user);
    }
    
    /**
     * Creates and configures the welcome dialog
     */
    private void createWelcomeDialog(User user) {
        welcomeStage = new Stage();
        welcomeStage.initModality(Modality.APPLICATION_MODAL);
        welcomeStage.initStyle(StageStyle.DECORATED);
        welcomeStage.setTitle("Welcome to MotorPH Payroll System");
        welcomeStage.setResizable(false);
        
        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(30));
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setStyle("-fx-background-color: #006868; -fx-background-radius: 10;");
        
        VBox contentContainer = new VBox(15);
        contentContainer.setPadding(new Insets(25));
        contentContainer.setAlignment(Pos.CENTER);
        contentContainer.setStyle("-fx-background-color: white; -fx-background-radius: 8;");
        
        ImageView logoView = new ImageView();
        try {
            Image logo = new Image(getClass().getResourceAsStream("/images/motorph-logo.png"));
            logoView.setImage(logo);
            logoView.setFitWidth(80);
            logoView.setFitHeight(80);
        } catch (Exception e) {
            // Fallback text logo when the image resource is missing
            Label logoLabel = new Label("MP");
            logoLabel.setFont(Font.font("Arial", FontWeight.BOLD, 48));
            logoLabel.setTextFill(javafx.scene.paint.Color.web("#006868"));
            contentContainer.getChildren().add(logoLabel);
        }
        
        Label welcomeLabel = new Label("Welcome to MotorPH Payroll System");
        welcomeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        welcomeLabel.setTextFill(javafx.scene.paint.Color.web("#006868"));
        welcomeLabel.setTextAlignment(TextAlignment.CENTER);
        welcomeLabel.setAlignment(Pos.CENTER);
        welcomeLabel.setWrapText(true);
        welcomeLabel.setMaxWidth(420);
        
        Label userInfoLabel = new Label("Logged in as: " + user.getFullName() + "\nRole: " + user.getRole().getDisplayName());
        userInfoLabel.setFont(Font.font("Segoe UI", 14));
        userInfoLabel.setTextFill(javafx.scene.paint.Color.web("#333333"));
        userInfoLabel.setTextAlignment(TextAlignment.CENTER);
        userInfoLabel.setAlignment(Pos.CENTER);
        
        Label systemInfoLabel = new Label("You are now accessing the secure payroll management system.\nPlease ensure you have proper authorization to proceed.");
        systemInfoLabel.setFont(Font.font("Segoe UI", 12));
        systemInfoLabel.setTextFill(javafx.scene.paint.Color.web("#666666"));
        systemInfoLabel.setTextAlignment(TextAlignment.CENTER);
        systemInfoLabel.setAlignment(Pos.CENTER);
        systemInfoLabel.setWrapText(true);
        systemInfoLabel.setMaxWidth(420);
        
        ProgressIndicator loadingIndicator = new ProgressIndicator();
        loadingIndicator.setPrefSize(40, 40);
        loadingIndicator.setStyle("-fx-progress-color: #006868;");
        
        Label loadingLabel = new Label("Loading dashboard...");
        loadingLabel.setFont(Font.font("Segoe UI", 12));
        loadingLabel.setTextFill(javafx.scene.paint.Color.web("#006868"));
        loadingLabel.setTextAlignment(TextAlignment.CENTER);
        loadingLabel.setAlignment(Pos.CENTER);
        
        autoCloseTransition = new PauseTransition(Duration.seconds(3));
        autoCloseTransition.setOnFinished(e -> {
            continueToDashboard = true;
            welcomeStage.close();
        });
        
        if (logoView.getImage() != null) {
            contentContainer.getChildren().addAll(logoView, welcomeLabel, userInfoLabel, systemInfoLabel, loadingIndicator, loadingLabel);
        } else {
            contentContainer.getChildren().addAll(welcomeLabel, userInfoLabel, systemInfoLabel, loadingIndicator, loadingLabel);
        }
        
        mainContainer.getChildren().add(contentContainer);
        Scene scene = new Scene(mainContainer, 500, 420);
        welcomeStage.setScene(scene);
        welcomeStage.centerOnScreen();
        
        welcomeStage.setOnShown(e -> autoCloseTransition.play());
    }
    
    /**
     * Shows the welcome dialog and waits for auto-close
     * @return true if auto-completed, false if dialog was closed manually
     */
    public boolean showAndWait() {
        welcomeStage.showAndWait();
        return continueToDashboard;
    }
    
    /**
     * Closes the welcome dialog
     */
    public void close() {
        if (autoCloseTransition != null) {
            autoCloseTransition.stop();
        }
        if (welcomeStage != null) {
            welcomeStage.close();
        }
    }
}
