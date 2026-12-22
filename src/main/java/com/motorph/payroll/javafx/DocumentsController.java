package com.motorph.payroll.javafx;

import com.motorph.payroll.model.auth.User;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import com.motorph.payroll.util.UIUtils;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller for Employee Documents Management Module
 * Professional document handling with database integration
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "Controller intentionally stores the injected session user.")
public class DocumentsController implements Initializable {
    
    private User currentUser;
    
    // Header
    @FXML private Label userLabel;
    @FXML private Label statusLabel;
    
    // Search
    @FXML private TextField searchField;
    
    // Statistics
    @FXML private Label totalDocsLabel;
    @FXML private Label pendingDocsLabel;
    @FXML private Label verifiedDocsLabel;
    @FXML private Label expiredDocsLabel;
    
    // Document Categories
    @FXML private Button allDocumentsButton;
    @FXML private Button employmentButton;
    @FXML private Button salaryButton;
    @FXML private Button taxButton;
    @FXML private Button benefitsButton;
    
    // Document Grid (will be populated dynamically)
    @FXML private VBox documentGrid;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupEventHandlers();
        updateStatistics();
        loadDocuments();
    }
    
    public void setCurrentUser(User user) {
        this.currentUser = user;
        if (userLabel != null) {
            userLabel.setText("Employee: " + user.getFullName() + " (" + user.getUsername() + ")");
        }
        loadDocuments();
    }
    
    private void setupEventHandlers() {
        // Category buttons
        allDocumentsButton.setOnAction(e -> filterDocuments("all"));
        employmentButton.setOnAction(e -> filterDocuments("employment"));
        salaryButton.setOnAction(e -> filterDocuments("salary"));
        taxButton.setOnAction(e -> filterDocuments("tax"));
        benefitsButton.setOnAction(e -> filterDocuments("benefits"));
        
        // Search field
        searchField.textProperty().addListener((obs, oldVal, newVal) -> searchDocuments(newVal));
    }
    
    private void updateStatistics() {
        totalDocsLabel.setText("12");
        pendingDocsLabel.setText("2");
        verifiedDocsLabel.setText("10");
        expiredDocsLabel.setText("0");
    }
    
    private void loadDocuments() {
        // Update status based on user
        if (statusLabel != null) {
            statusLabel.setText("Status: " + (currentUser != null && currentUser.isActive() ? "Active" : "Inactive"));
        }
    }
    
    private void filterDocuments(String category) {
        resetCategoryButtonStyles();

        String activeStyle = "-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 8 16;";
        switch (category) {
            case "all":        allDocumentsButton.setStyle(activeStyle); break;
            case "employment": employmentButton.setStyle(activeStyle);   break;
            case "salary":     salaryButton.setStyle(activeStyle);       break;
            case "tax":        taxButton.setStyle(activeStyle);          break;
            case "benefits":   benefitsButton.setStyle(activeStyle);     break;
            default: break;
        }
    }
    
    private void resetCategoryButtonStyles() {
        String defaultStyle = "-fx-background-color: #ecf0f1; -fx-text-fill: #2c3e50; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 8 16;";
        allDocumentsButton.setStyle(defaultStyle);
        employmentButton.setStyle(defaultStyle);
        salaryButton.setStyle(defaultStyle);
        taxButton.setStyle(defaultStyle);
        benefitsButton.setStyle(defaultStyle);
    }
    
    private void searchDocuments(String query) {
        // Search functionality reserved for future database integration
    }
    
    /**
     * Document viewing methods connected to the View buttons in FXML.
     */
    
    @FXML
    private void viewEmploymentContract() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Employment Contract...\n\n" +
                 "Document Type: Employment Contract\n" +
                 "File Size: 2.3 MB\n" +
                 "Format: PDF\n" +
                 "Status: Signed\n" +
                 "Uploaded: Jan 15, 2024\n" +
                 "Valid Until: Dec 31, 2026\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewCompanyIdCard() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Company ID Card...\n\n" +
                 "Document Type: Company ID Card\n" +
                 "File Size: 456 KB\n" +
                 "Format: JPG\n" +
                 "Status: Active\n" +
                 "Uploaded: Feb 01, 2024\n" +
                 "Valid Until: Dec 31, 2025\n\n" +
                 "In a real implementation, this would open the image viewer.");
    }
    
    @FXML
    private void viewNbiClearance() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening NBI Clearance...\n\n" +
                 "Document Type: NBI Clearance\n" +
                 "File Size: 1.8 MB\n" +
                 "Format: PDF\n" +
                 "Status: Verified\n" +
                 "Uploaded: Mar 10, 2024\n" +
                 "Valid Until: Mar 09, 2025\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewSalaryAdjustment() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Salary Adjustment...\n\n" +
                 "Document Type: Salary Adjustment\n" +
                 "File Size: 856 KB\n" +
                 "Format: PDF\n" +
                 "Status: Approved\n" +
                 "Effective: Jan 01, 2024\n" +
                 "New Rate: ₱25,000/month\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewBonusLetter() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Bonus Letter...\n\n" +
                 "Document Type: Bonus Letter\n" +
                 "File Size: 423 KB\n" +
                 "Format: PDF\n" +
                 "Status: Received\n" +
                 "Issued: Dec 20, 2023\n" +
                 "Amount: ₱15,000\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewPerformanceReview() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Performance Review...\n\n" +
                 "Document Type: Performance Review\n" +
                 "File Size: 1.2 MB\n" +
                 "Format: PDF\n" +
                 "Status: Completed\n" +
                 "Review Date: Nov 15, 2023\n" +
                 "Rating: 4.5/5.0\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewBirForm2316() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening BIR Form 2316...\n\n" +
                 "Document Type: BIR Form 2316\n" +
                 "File Size: 654 KB\n" +
                 "Format: PDF\n" +
                 "Tax Year: 2023\n" +
                 "Filed: Apr 15, 2024\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewCertificateOfEmployment() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Certificate of Employment...\n\n" +
                 "Document Type: Certificate of Employment\n" +
                 "File Size: 312 KB\n" +
                 "Format: PDF\n" +
                 "Status: Current\n" +
                 "Issued: Jan 05, 2024\n" +
                 "Purpose: Bank Application\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewPromotionLetter() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Promotion Letter...\n\n" +
                 "Document Type: Promotion Letter\n" +
                 "File Size: 445 KB\n" +
                 "Format: PDF\n" +
                 "Status: Effective\n" +
                 "Promoted: Jun 01, 2023\n" +
                 "New Position: Senior Developer\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewHealthInsurance() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Health Insurance Card...\n\n" +
                 "Document Type: Health Insurance Card\n" +
                 "File Size: 1.1 MB\n" +
                 "Format: PDF\n" +
                 "Status: Active\n" +
                 "Provider: Maxicare\n" +
                 "Policy #: MC-2024-0456\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewSssContribution() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening SSS Contribution...\n\n" +
                 "Document Type: SSS Contribution\n" +
                 "File Size: 234 KB\n" +
                 "Format: PDF\n" +
                 "Status: Updated\n" +
                 "Member ID: 34-5678901-2\n" +
                 "Monthly: ₱1,125\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void viewPagibigMembership() {
        showAlert(Alert.AlertType.INFORMATION, "Document Viewer", 
                 "Opening Pag-IBIG Membership...\n\n" +
                 "Document Type: Pag-IBIG Membership\n" +
                 "File Size: 189 KB\n" +
                 "Format: PDF\n" +
                 "Status: Active\n" +
                 "MID: 123456789012\n" +
                 "Monthly: ₱200\n\n" +
                 "In a real implementation, this would open the actual PDF viewer.");
    }
    
    @FXML
    private void uploadDocument() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Upload Document");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
            new FileChooser.ExtensionFilter("Image Files", "*.jpg", "*.jpeg", "*.png"),
            new FileChooser.ExtensionFilter("Word Documents", "*.doc", "*.docx"),
            new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        
        Stage stage = (Stage) userLabel.getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(stage);
        
        if (selectedFile != null) {
            showAlert(Alert.AlertType.INFORMATION, "Document Upload", 
                     "Document selected for upload:\n\n" +
                     "File: " + selectedFile.getName() + "\n" +
                     "Size: " + formatFileSize(selectedFile.length()) + "\n" +
                     "Type: " + getFileType(selectedFile.getName()) + "\n\n" +
                     "In a real implementation, this would upload the file to the server and update the database.");
        }
    }
    
    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }
    
    private String getFileType(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) return "Unknown File";
        String extension = filename.substring(dotIndex + 1).toLowerCase();
        switch (extension) {
            case "pdf": return "PDF Document";
            case "jpg":
            case "jpeg":
            case "png": return "Image File";
            case "doc":
            case "docx": return "Word Document";
            default: return extension.toUpperCase() + " File";
        }
    }
    
    private void showAlert(Alert.AlertType type, String title, String content) {
        UIUtils.showAlert(type, title, content);
    }
    
}
