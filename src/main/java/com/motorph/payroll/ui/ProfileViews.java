package com.motorph.payroll.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Separator;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.util.Map;
/**
 * Views extracted from {@link BaseDashboard}. Same package gives
 * access to the host's protected shell helpers via {@link #d}.
 */
class ProfileViews {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ProfileViews.class);

    private final BaseDashboard d;

    ProfileViews(BaseDashboard d) {
        this.d = d;
    }

    TextField createEditableField(String fieldName, String initialValue) {
        TextField field = new TextField(initialValue);
        field.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        field.setMaxWidth(350);
        field.setPadding(new Insets(5, 8, 5, 8));
        field.setStyle("-fx-background-color: white; -fx-background-radius: 6; -fx-border-color: #008080; -fx-border-width: 2; -fx-border-radius: 6; -fx-focus-color: #008080; -fx-faint-focus-color: rgba(0,128,128,0.1);");
        field.setMinHeight(40);
        field.setVisible(false);
        field.setManaged(false);
        
        d.editableFields.put(fieldName, field);
        return field;
    }

    VBox createEditableFieldContainer(String fieldName, String initialValue, String labelText) {
        VBox container = new VBox(2);

        Label label = d.createValueLabel(initialValue);

        TextField editableField = createEditableField(fieldName, initialValue);
        
        container.getChildren().addAll(label, editableField);
        return container;
    }

    void toggleEditMode(boolean isEditing) {
        for (Map.Entry<String, TextField> entry : d.editableFields.entrySet()) {
            TextField field = entry.getValue();
            field.setVisible(isEditing);
            field.setManaged(isEditing);

            if (!(field.getParent() instanceof VBox)) continue;
            VBox parent = (VBox) field.getParent();
            if (parent != null && parent.getChildren().size() >= 2) {
                // Toggle the read-only label (child 0)
                Label label = (Label) parent.getChildren().get(0);
                label.setVisible(!isEditing);
                label.setManaged(!isEditing);

                // Always hide live-preview pane (child 2, address only).
                // The focusedProperty listener on the address field controls when it appears.
                if (parent.getChildren().size() >= 3) {
                    javafx.scene.Node previewPane = parent.getChildren().get(2);
                    previewPane.setVisible(false);
                    previewPane.setManaged(false);
                }
            }
        }
    }

    boolean saveProfileChanges() {
        TextField phoneField   = d.editableFields.get("phone_number");
        TextField addressField = d.editableFields.get("address");
        String phone      = phoneField   != null ? phoneField.getText()   : null;
        String streetName = addressField != null ? addressField.getText() : null;
        return com.motorph.payroll.service.DashboardDataService.saveProfileChanges(
            d.currentUser.getUsername(), phone, streetName);
    }

    void showProfilePopup() {
        d.editableFields.clear();

        // No owner or modality: required so Windows enables the minimize button
        Stage popupStage = new Stage();
        popupStage.setTitle("My Profile");
        popupStage.initStyle(StageStyle.DECORATED);
        popupStage.setResizable(true);
        popupStage.setMinWidth(650);
        popupStage.setMinHeight(550);

        VBox container = new VBox(0);
        container.setPadding(new Insets(0));
        container.setStyle("-fx-background-color: #f8fafc;");

        VBox profileCard = createProfileContentCard();
        profileCard.setPrefWidth(650);
        profileCard.setMaxWidth(Double.MAX_VALUE);

        ScrollPane scrollPane = new ScrollPane(profileCard);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #f8fafc; -fx-background-color: #f8fafc;");
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        container.getChildren().add(scrollPane);

        Scene popupScene = new Scene(container, 650, 550);
        popupStage.setScene(popupScene);
        popupStage.centerOnScreen();
        popupStage.show();
    }

    VBox createProfileContentCard() {
        java.util.Map<String, String> data = fetchEmployeeProfileData(d.currentUser.getUsername());

        VBox profileCard = new VBox(20);
        profileCard.setPadding(new Insets(30));
        profileCard.setStyle("-fx-background-color: white; -fx-background-radius: 12;" +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");
        profileCard.setMaxWidth(700);

        // Profile header with avatar
        HBox profileHeader = new HBox(20);
        profileHeader.setAlignment(Pos.CENTER_LEFT);
        
        // Avatar with initials
        String[] nameParts = d.currentUser.getFullName().split(" ");
        String initials = nameParts.length >= 2
            ? String.valueOf(nameParts[0].charAt(0)) + nameParts[nameParts.length - 1].charAt(0)
            : String.valueOf(nameParts[0].charAt(0));
        
        StackPane avatarCircle = new StackPane();
        avatarCircle.setMinSize(80, 80);
        avatarCircle.setMaxSize(80, 80);
        avatarCircle.setStyle("-fx-background-color: #008080; -fx-background-radius: 40;");
        Label avatarLabel = new Label(initials.toUpperCase());
        avatarLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        avatarLabel.setTextFill(Color.WHITE);
        avatarCircle.getChildren().add(avatarLabel);
        
        VBox nameBox = new VBox(5);
        Label nameLabel = new Label(d.currentUser.getFullName());
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        nameLabel.setTextFill(Color.web("#1e293b"));

        Label roleLabel = new Label(d.currentUser.getRole().getDisplayName());
        roleLabel.setFont(Font.font("Segoe UI", 14));
        roleLabel.setTextFill(Color.web("#64748b"));

        Label statusLabel = new Label("● Active");
        statusLabel.setFont(Font.font("Segoe UI", 12));
        statusLabel.setTextFill(Color.web("#22c55e"));

        nameBox.getChildren().addAll(nameLabel, roleLabel, statusLabel);

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        final boolean[] isEditing = {false};

        // Cancel button: hidden until edit mode starts
        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: #64748b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        cancelBtn.setMinWidth(100);
        cancelBtn.setPrefWidth(100);
        cancelBtn.setVisible(false);
        cancelBtn.setManaged(false);

        // Edit/Save toggle button
        Button editSaveBtn = new Button("Edit Profile");
        editSaveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        editSaveBtn.setMinWidth(140);
        editSaveBtn.setPrefWidth(140);

        // Capture original so Cancel can restore it
        final String originalAddress = data.getOrDefault("address", "N/A");

        cancelBtn.setOnAction(e -> {
            d.addTransactionToHistory("Profile Edit Cancelled");

            TextField af = d.editableFields.get("address");
            if (af != null) af.setText(originalAddress);
            isEditing[0] = false;
            editSaveBtn.setText("Edit Profile");
            editSaveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
            cancelBtn.setVisible(false);
            cancelBtn.setManaged(false);
            toggleEditMode(false);
        });

        editSaveBtn.setOnAction(e -> {
            if (!isEditing[0]) {
                d.addTransactionToHistory("Profile Edit Started");
                
                isEditing[0] = true;
                editSaveBtn.setText("Save Profile");
                editSaveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
                cancelBtn.setVisible(true);
                cancelBtn.setManaged(true);
                toggleEditMode(true);
            } else {
                if (saveProfileChanges()) {
                    d.addTransactionToHistory("Profile Changes Saved");
                    
                    isEditing[0] = false;
                    editSaveBtn.setText("Edit Profile");
                    editSaveBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
                    cancelBtn.setVisible(false);
                    cancelBtn.setManaged(false);
                    toggleEditMode(false);
                    d.showAlert("Success", "Profile changes saved successfully!");
                } else {
                    d.showAlert("Error", "Failed to save profile changes. Please try again.");
                }
            }
        });

        HBox btnGroup = new HBox(8, cancelBtn, editSaveBtn);
        btnGroup.setAlignment(Pos.CENTER_RIGHT);
        profileHeader.getChildren().addAll(avatarCircle, nameBox, spacer, btnGroup);
        
        // Separator
        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #e2e8f0;");
        
        Label personalInfoLabel = new Label("Personal Information");
        personalInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        personalInfoLabel.setTextFill(Color.web("#1e293b"));

        GridPane personalInfoGrid = new GridPane();
        personalInfoGrid.setHgap(40);
        personalInfoGrid.setVgap(15);

        personalInfoGrid.add(d.createInfoLabel("Employee ID:"), 0, 0);
        personalInfoGrid.add(d.createValueLabel(d.currentUser.getUsername()), 1, 0);
        personalInfoGrid.add(d.createInfoLabel("Full Name:"), 0, 1);
        personalInfoGrid.add(d.createValueLabel(d.currentUser.getFullName()), 1, 1);
        personalInfoGrid.add(d.createInfoLabel("Date of Birth:"), 0, 2);
        personalInfoGrid.add(d.createValueLabel(data.getOrDefault("birth_date", "N/A")), 1, 2);
        personalInfoGrid.add(d.createInfoLabel("Gender:"), 0, 3);
        personalInfoGrid.add(d.createValueLabel(data.getOrDefault("gender", "N/A")), 1, 3);
        personalInfoGrid.add(d.createInfoLabel("Marital Status:"), 0, 4);
        personalInfoGrid.add(d.createValueLabel(data.getOrDefault("marital_status", "N/A")), 1, 4);

        Label contactInfoLabel = new Label("Contact Information");
        contactInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        contactInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(contactInfoLabel, new Insets(15, 0, 0, 0));

        GridPane contactInfoGrid = new GridPane();
        contactInfoGrid.setHgap(40);
        contactInfoGrid.setVgap(15);

        contactInfoGrid.add(d.createInfoLabel("Email Address:"), 0, 0);
        contactInfoGrid.add(d.createValueLabel(d.currentUser.getUsername().toLowerCase() + "@motorph.com"), 1, 0);
        contactInfoGrid.add(d.createInfoLabel("Phone Number:"), 0, 1);

        VBox phoneContainer = new VBox(2);
        Label phoneLabel = d.createValueLabel(data.getOrDefault("phone_number", "N/A"));
        TextField phoneEditField = createEditableField("phone_number", data.getOrDefault("phone_number", "N/A"));
        phoneContainer.getChildren().addAll(phoneLabel, phoneEditField);
        contactInfoGrid.add(phoneContainer, 1, 1);

        contactInfoGrid.add(d.createInfoLabel("Address:"), 0, 2);
        
        // Child order in addressContainer matters for toggleEditMode
        VBox addressContainer = new VBox(6);
        Label addressLabel = d.createValueLabel(data.getOrDefault("address", "N/A"));
        TextField addressField = createEditableField("address", data.getOrDefault("address", "N/A"));

        // Live preview pane: hidden by default; appears only when address field has focus
        VBox addressPreviewPane = new VBox(4);
        addressPreviewPane.setStyle(
            "-fx-background-color: #f0fdfa; -fx-background-radius: 6;" +
            " -fx-border-color: #008080; -fx-border-width: 1; -fx-border-radius: 6;" +
            " -fx-padding: 8 10;");
        addressPreviewPane.setVisible(false);
        addressPreviewPane.setManaged(false);

        Label previewTitle = new Label("Live Preview");
        previewTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        previewTitle.setTextFill(Color.web("#008080"));

        Label previewText = new Label(data.getOrDefault("address", "N/A"));
        previewText.setFont(Font.font("Segoe UI", 13));
        previewText.setTextFill(Color.web("#1e293b"));
        previewText.setWrapText(true);
        previewText.setMaxWidth(Double.MAX_VALUE);

        addressPreviewPane.getChildren().addAll(previewTitle, previewText);

        addressField.textProperty().addListener((obs, oldVal, newVal) ->
            previewText.setText(newVal.isEmpty() ? "(empty)" : newVal));

        // Show preview only while address field is focused and edit mode is active
        addressField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused && isEditing[0]) {
                addressPreviewPane.setVisible(true);
                addressPreviewPane.setManaged(true);
            } else {
                addressPreviewPane.setVisible(false);
                addressPreviewPane.setManaged(false);
            }
        });

        addressContainer.getChildren().addAll(addressLabel, addressField, addressPreviewPane);
        contactInfoGrid.add(addressContainer, 1, 2);

        Label govIdLabel = new Label("Government Identifiers");
        govIdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        govIdLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(govIdLabel, new Insets(15, 0, 0, 0));

        GridPane govIdGrid = new GridPane();
        govIdGrid.setHgap(40);
        govIdGrid.setVgap(15);

        govIdGrid.add(d.createInfoLabel("Tax ID (TIN):"), 0, 0);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("tin_number", "N/A")), 1, 0);
        govIdGrid.add(d.createInfoLabel("SSS Number:"), 0, 1);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("sss_number", "N/A")), 1, 1);
        govIdGrid.add(d.createInfoLabel("PhilHealth:"), 0, 2);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("philhealth_number", "N/A")), 1, 2);
        govIdGrid.add(d.createInfoLabel("Pag-IBIG (HDMF):"), 0, 3);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("pagibig_number", "N/A")), 1, 3);

        Label employmentInfoLabel = new Label("Employment Information");
        employmentInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        employmentInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(employmentInfoLabel, new Insets(15, 0, 0, 0));

        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setHgap(40);
        employmentInfoGrid.setVgap(15);

        employmentInfoGrid.add(d.createInfoLabel("Department:"), 0, 0);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("department", "N/A")), 1, 0);
        employmentInfoGrid.add(d.createInfoLabel("Position:"), 0, 1);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("position", "N/A")), 1, 1);
        employmentInfoGrid.add(d.createInfoLabel("Date Hired:"), 0, 2);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("hire_date", "N/A")), 1, 2);
        employmentInfoGrid.add(d.createInfoLabel("Employment Status:"), 0, 3);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("status", "N/A")), 1, 3);
        employmentInfoGrid.add(d.createInfoLabel("Supervisor:"), 0, 4);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("supervisor", "N/A")), 1, 4);

        Label salaryLabel = new Label("Salary Information");
        salaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        salaryLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(salaryLabel, new Insets(15, 0, 0, 0));

        GridPane salaryGrid = new GridPane();
        salaryGrid.setHgap(40);
        salaryGrid.setVgap(15);

        salaryGrid.add(d.createInfoLabel("Basic Salary:"), 0, 0);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("basic_salary", "₱0.00")), 1, 0);
        salaryGrid.add(d.createInfoLabel("Rice Subsidy:"), 0, 1);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("rice_subsidy", "₱0.00")), 1, 1);
        salaryGrid.add(d.createInfoLabel("Phone Allowance:"), 0, 2);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("phone_allowance", "₱0.00")), 1, 2);
        salaryGrid.add(d.createInfoLabel("Clothing Allowance:"), 0, 3);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("clothing_allowance", "₱0.00")), 1, 3);

        Label leaveLabel = new Label("Leave Information");
        leaveLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        leaveLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(leaveLabel, new Insets(15, 0, 0, 0));

        // Leave credits from database
        String[] leaveCredits = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(d.currentUser.getUsername());
        
        GridPane leaveGrid = new GridPane();
        leaveGrid.setHgap(40);
        leaveGrid.setVgap(15);

        leaveGrid.add(d.createInfoLabel("Total Leave Credits:"), 0, 0);
        leaveGrid.add(d.createValueLabel(leaveCredits[0]), 1, 0);
        leaveGrid.add(d.createInfoLabel("Sick Leaves:"), 0, 1);
        leaveGrid.add(d.createValueLabel(leaveCredits[1]), 1, 1);
        leaveGrid.add(d.createInfoLabel("Vacation Leaves:"), 0, 2);
        leaveGrid.add(d.createValueLabel(leaveCredits[2]), 1, 2);

        profileCard.getChildren().addAll(profileHeader, separator, personalInfoLabel, personalInfoGrid,
                                         contactInfoLabel, contactInfoGrid,
                                         govIdLabel, govIdGrid,
                                         employmentInfoLabel, employmentInfoGrid,
                                         salaryLabel, salaryGrid,
                                         leaveLabel, leaveGrid);

        return profileCard;
    }

    VBox createProfileViewWithBack() {
        java.util.Map<String, String> data = fetchEmployeeProfileData(d.currentUser.getUsername());

        VBox container = new VBox(20);
        container.setPadding(new Insets(30, 40, 30, 40));
        container.setStyle("-fx-background-color: #f8fafc;");

        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);

        Button backBtn = new Button("← Back to Dashboard");
        backBtn.setStyle("-fx-background-color: #64748b; -fx-text-fill: white; -fx-font-size: 13; -fx-padding: 8 16; -fx-background-radius: 6;");
        backBtn.setOnAction(e -> {
            BorderPane mainLayout = (BorderPane) d.stage.getScene().getRoot();
            ScrollPane scrollPane = (ScrollPane) mainLayout.getCenter();
            scrollPane.setContent(d.createEmployeeCardDashboard());
        });
        
        Label titleLabel = new Label("My Profile");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#008080"));
        
        header.getChildren().addAll(backBtn, titleLabel);

        VBox profileCard = new VBox(20);
        profileCard.setPadding(new Insets(30));
        profileCard.setStyle("-fx-background-color: white; -fx-background-radius: 12;" +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 12, 0, 0, 4);");
        profileCard.setMaxWidth(700);

        HBox profileHeader = new HBox(20);
        profileHeader.setAlignment(Pos.CENTER_LEFT);

        String[] nameParts = d.currentUser.getFullName().split(" ");
        String initials = nameParts.length >= 2
            ? String.valueOf(nameParts[0].charAt(0)) + nameParts[nameParts.length - 1].charAt(0)
            : String.valueOf(nameParts[0].charAt(0));

        StackPane avatarCircle = new StackPane();
        avatarCircle.setMinSize(80, 80);
        avatarCircle.setMaxSize(80, 80);
        avatarCircle.setStyle("-fx-background-color: #008080; -fx-background-radius: 40;");
        Label avatarLabel = new Label(initials.toUpperCase());
        avatarLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        avatarLabel.setTextFill(Color.WHITE);
        avatarCircle.getChildren().add(avatarLabel);

        VBox nameBox = new VBox(5);
        Label nameLabel = new Label(d.currentUser.getFullName());
        nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        nameLabel.setTextFill(Color.web("#1e293b"));

        Label roleLabel = new Label(d.currentUser.getRole().getDisplayName());
        roleLabel.setFont(Font.font("Segoe UI", 14));
        roleLabel.setTextFill(Color.web("#64748b"));

        Label statusLabel = new Label("● Active");
        statusLabel.setFont(Font.font("Segoe UI", 12));
        statusLabel.setTextFill(Color.web("#22c55e"));

        nameBox.getChildren().addAll(nameLabel, roleLabel, statusLabel);

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button editBtn = new Button("Edit Profile");
        editBtn.setStyle("-fx-background-color: #008080; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20; -fx-background-radius: 6;");
        editBtn.setOnAction(e -> d.showAlert("Edit Profile", "Profile editing form would open here\n\nFields that can be edited:\n- Phone Number\n- Address\n- Emergency Contact\n- Profile Picture"));

        profileHeader.getChildren().addAll(avatarCircle, nameBox, spacer, editBtn);

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #e2e8f0;");

        Label personalInfoLabel = new Label("Personal Information");
        personalInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        personalInfoLabel.setTextFill(Color.web("#1e293b"));

        GridPane personalInfoGrid = new GridPane();
        personalInfoGrid.setHgap(40);
        personalInfoGrid.setVgap(15);

        personalInfoGrid.add(d.createInfoLabel("Employee ID:"), 0, 0);
        personalInfoGrid.add(d.createValueLabel(d.currentUser.getUsername()), 1, 0);

        personalInfoGrid.add(d.createInfoLabel("Full Name:"), 0, 1);
        personalInfoGrid.add(d.createValueLabel(d.currentUser.getFullName()), 1, 1);

        personalInfoGrid.add(d.createInfoLabel("Date of Birth:"), 0, 2);
        personalInfoGrid.add(d.createValueLabel(data.getOrDefault("birth_date", "N/A")), 1, 2);

        personalInfoGrid.add(d.createInfoLabel("Gender:"), 0, 3);
        personalInfoGrid.add(d.createValueLabel(data.getOrDefault("gender", "N/A")), 1, 3);

        personalInfoGrid.add(d.createInfoLabel("Marital Status:"), 0, 4);
        personalInfoGrid.add(d.createValueLabel(data.getOrDefault("marital_status", "N/A")), 1, 4);

        Label employmentInfoLabel = new Label("Employment Information");
        employmentInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        employmentInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(employmentInfoLabel, new Insets(15, 0, 0, 0));

        GridPane employmentInfoGrid = new GridPane();
        employmentInfoGrid.setHgap(40);
        employmentInfoGrid.setVgap(15);

        employmentInfoGrid.add(d.createInfoLabel("Department:"), 0, 0);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("department", "N/A")), 1, 0);

        employmentInfoGrid.add(d.createInfoLabel("Position:"), 0, 1);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("position", "N/A")), 1, 1);

        employmentInfoGrid.add(d.createInfoLabel("Date Hired:"), 0, 2);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("hire_date", "N/A")), 1, 2);

        employmentInfoGrid.add(d.createInfoLabel("Employment Status:"), 0, 3);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("status", "N/A")), 1, 3);

        employmentInfoGrid.add(d.createInfoLabel("Supervisor:"), 0, 4);
        employmentInfoGrid.add(d.createValueLabel(data.getOrDefault("supervisor", "N/A")), 1, 4);

        Label contactInfoLabel = new Label("Contact Information");
        contactInfoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        contactInfoLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(contactInfoLabel, new Insets(15, 0, 0, 0));
        
        GridPane contactInfoGrid = new GridPane();
        contactInfoGrid.setHgap(40);
        contactInfoGrid.setVgap(15);

        contactInfoGrid.add(d.createInfoLabel("Email Address:"), 0, 0);
        contactInfoGrid.add(d.createValueLabel(d.currentUser.getUsername().toLowerCase() + "@motorph.com"), 1, 0);

        contactInfoGrid.add(d.createInfoLabel("Address:"), 0, 1);

        VBox addressContainer2 = new VBox(2);
        Label addressLabel2 = d.createValueLabel(data.getOrDefault("address", "N/A"));
        TextField addressField2 = createEditableField("address", data.getOrDefault("address", "N/A"));
        addressContainer2.getChildren().addAll(addressLabel2, addressField2);
        contactInfoGrid.add(addressContainer2, 1, 1);

        Label govIdLabel = new Label("Government Identifiers");
        govIdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        govIdLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(govIdLabel, new Insets(15, 0, 0, 0));

        GridPane govIdGrid = new GridPane();
        govIdGrid.setHgap(40);
        govIdGrid.setVgap(15);

        govIdGrid.add(d.createInfoLabel("Tax ID (TIN):"), 0, 0);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("tin_number", "N/A")), 1, 0);

        govIdGrid.add(d.createInfoLabel("SSS Number:"), 0, 1);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("sss_number", "N/A")), 1, 1);

        govIdGrid.add(d.createInfoLabel("PhilHealth:"), 0, 2);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("philhealth_number", "N/A")), 1, 2);

        govIdGrid.add(d.createInfoLabel("Pag-IBIG (HDMF):"), 0, 3);
        govIdGrid.add(d.createValueLabel(data.getOrDefault("pagibig_number", "N/A")), 1, 3);

        Label salaryLabel = new Label("Salary Information");
        salaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        salaryLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(salaryLabel, new Insets(15, 0, 0, 0));

        GridPane salaryGrid = new GridPane();
        salaryGrid.setHgap(40);
        salaryGrid.setVgap(15);

        salaryGrid.add(d.createInfoLabel("Basic Salary:"), 0, 0);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("basic_salary", "₱0.00")), 1, 0);

        salaryGrid.add(d.createInfoLabel("Rice Subsidy:"), 0, 1);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("rice_subsidy", "₱0.00")), 1, 1);

        salaryGrid.add(d.createInfoLabel("Phone Allowance:"), 0, 2);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("phone_allowance", "₱0.00")), 1, 2);

        salaryGrid.add(d.createInfoLabel("Clothing Allowance:"), 0, 3);
        salaryGrid.add(d.createValueLabel(data.getOrDefault("clothing_allowance", "₱0.00")), 1, 3);

        Label leaveLabel = new Label("Leave Information");
        leaveLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        leaveLabel.setTextFill(Color.web("#1e293b"));
        VBox.setMargin(leaveLabel, new Insets(15, 0, 0, 0));

        GridPane leaveGrid = new GridPane();
        leaveGrid.setHgap(40);
        leaveGrid.setVgap(15);

        String[] leaveCredits = com.motorph.payroll.service.DashboardDataService.getEmployeeLeaveCredits(d.currentUser.getUsername());

        leaveGrid.add(d.createInfoLabel("Total Leave Credits:"), 0, 0);
        leaveGrid.add(d.createValueLabel(leaveCredits[0]), 1, 0);

        leaveGrid.add(d.createInfoLabel("Sick Leaves:"), 0, 1);
        leaveGrid.add(d.createValueLabel(leaveCredits[1]), 1, 1);

        leaveGrid.add(d.createInfoLabel("Vacation Leaves:"), 0, 2);
        leaveGrid.add(d.createValueLabel(leaveCredits[2]), 1, 2);

        profileCard.getChildren().addAll(profileHeader, separator, personalInfoLabel, personalInfoGrid,
                                         contactInfoLabel, contactInfoGrid,
                                         govIdLabel, govIdGrid,
                                         employmentInfoLabel, employmentInfoGrid,
                                         salaryLabel, salaryGrid,
                                         leaveLabel, leaveGrid);

        container.getChildren().addAll(header, profileCard);
        return container;
    }

    java.util.Map<String, String> fetchEmployeeProfileData(String employeeId) {
        try {
            java.util.Map<String, String> data = d.employeeDAO.getFullProfileMap(employeeId);
            // Format raw salary values for display
            for (String key : new String[]{"basic_salary", "rice_subsidy", "phone_allowance", "clothing_allowance"}) {
                String v = data.get(key);
                if (v != null && !v.isEmpty()) {
                    try { data.put(key, d.formatCurrency(Double.parseDouble(v))); }
                    catch (NumberFormatException ignored) { /* keep raw */ }
                }
            }
            return data;
        } catch (Exception e) {
            log.error("Error fetching employee profile: " + e.getMessage());
            return new java.util.HashMap<>();
        }
    }
}
