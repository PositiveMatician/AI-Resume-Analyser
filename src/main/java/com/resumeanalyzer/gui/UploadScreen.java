package com.resumeanalyzer.gui;

import com.resumeanalyzer.model.AnalysisResult;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.Optional;

/**
 * The initial screen for uploading a resume file.
 */
public class UploadScreen extends BorderPane {

    private final ResumeAnalyzerApp mainApp;
    private final Stage primaryStage;

    private VBox uploadArea;
    private Label fileLabel;
    private TextField roleField;
    private Button analyzeBtn;
    private ProgressIndicator spinner;
    private Label errorLabel;

    private File selectedFile;

    public UploadScreen(ResumeAnalyzerApp mainApp, Stage primaryStage) {
        this.mainApp = mainApp;
        this.primaryStage = primaryStage;
        setupUI();
    }

    private void setupUI() {
        this.setStyle("-fx-background-color: #F8FAFC;");

        // TOP: Header
        VBox headerBox = new VBox(5);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPadding(new Insets(40, 0, 20, 0));

        Label title = new Label("AI Resume Analyzer");
        title.setFont(Font.font("System", FontWeight.BOLD, 32));
        title.setStyle("-fx-text-fill: #1A6EBD;");

        Label subtitle = new Label("Powered by Grok AI");
        subtitle.setFont(Font.font("System", 16));
        subtitle.setStyle("-fx-text-fill: #64748B;");

        headerBox.getChildren().addAll(title, subtitle);
        this.setTop(headerBox);

        // CENTER: Upload Area
        VBox centerContent = new VBox(20);
        centerContent.setAlignment(Pos.TOP_CENTER);
        centerContent.setPadding(new Insets(20, 100, 20, 100));

        uploadArea = new VBox(15);
        uploadArea.setAlignment(Pos.CENTER);
        uploadArea.setPrefSize(400, 250);
        uploadArea.setMaxSize(500, 250);
        uploadArea.setStyle("-fx-background-color: white; -fx-border-color: #CBD5E1; -fx-border-width: 2; -fx-border-style: dashed; -fx-border-radius: 10; -fx-background-radius: 10;");

        Label iconLabel = new Label("\u2B06"); // Up arrow
        iconLabel.setFont(Font.font("System", 48));
        iconLabel.setStyle("-fx-text-fill: #94A3B8;");

        Label dragText = new Label("Drag & Drop your resume here");
        dragText.setFont(Font.font("System", FontWeight.BOLD, 18));
        dragText.setStyle("-fx-text-fill: #475569;");

        Label clickText = new Label("or click to browse — PDF files only, max 5MB");
        clickText.setStyle("-fx-text-fill: #94A3B8;");

        fileLabel = new Label("");
        fileLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        fileLabel.setStyle("-fx-text-fill: #1A6EBD;");
        fileLabel.setVisible(false);

        uploadArea.getChildren().addAll(iconLabel, dragText, clickText, fileLabel);

        setupDragAndDrop();
        setupClickToBrowse();

        // Target Role Field
        roleField = new TextField();
        roleField.setPromptText("Target role e.g. Software Engineer");
        roleField.setPrefWidth(400);
        roleField.setMaxWidth(500);
        roleField.setStyle("-fx-padding: 10; -fx-background-radius: 5; -fx-border-color: #E2E8F0; -fx-border-radius: 5;");
        roleField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue.length() > 100) {
                roleField.setText(oldValue);
            }
        });

        // Analyze Button
        analyzeBtn = new Button("Analyze Resume");
        analyzeBtn.setPrefWidth(400);
        analyzeBtn.setMaxWidth(500);
        analyzeBtn.setStyle("-fx-background-color: #1A6EBD; -fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 12 24; -fx-background-radius: 5;");
        analyzeBtn.setDisable(true); // Disabled until file is selected
        analyzeBtn.setOnAction(e -> handleAnalyze());

        // Loading Spinner
        spinner = new ProgressIndicator();
        spinner.setVisible(false);
        spinner.setManaged(false);

        // Error Label
        errorLabel = new Label("");
        errorLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        centerContent.getChildren().addAll(uploadArea, roleField, analyzeBtn, spinner, errorLabel);
        this.setCenter(centerContent);
    }

    private void setupDragAndDrop() {
        uploadArea.setOnDragOver(event -> {
            if (event.getGestureSource() != uploadArea && event.getDragboard().hasFiles()) {
                boolean isPdf = event.getDragboard().getFiles().stream()
                        .anyMatch(f -> f.getName().toLowerCase().endsWith(".pdf"));
                if (isPdf) {
                    event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
                    uploadArea.setStyle("-fx-background-color: #EFF6FF; -fx-border-color: #3B82F6; -fx-border-width: 2; -fx-border-style: dashed; -fx-border-radius: 10; -fx-background-radius: 10;");
                }
            }
            event.consume();
        });

        uploadArea.setOnDragExited(event -> {
            uploadArea.setStyle("-fx-background-color: white; -fx-border-color: #CBD5E1; -fx-border-width: 2; -fx-border-style: dashed; -fx-border-radius: 10; -fx-background-radius: 10;");
            event.consume();
        });

        uploadArea.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                Optional<File> pdfFile = db.getFiles().stream()
                        .filter(f -> f.getName().toLowerCase().endsWith(".pdf"))
                        .findFirst();

                if (pdfFile.isPresent()) {
                    handleFileSelection(pdfFile.get());
                    success = true;
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    private void setupClickToBrowse() {
        uploadArea.setOnMouseClicked(event -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Select Resume PDF");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
            File file = fileChooser.showOpenDialog(primaryStage);
            if (file != null) {
                handleFileSelection(file);
            }
        });
    }

    private void handleFileSelection(File file) {
        if (file.length() > 5 * 1024 * 1024) {
            showError("File too large. Max 5MB allowed.");
            return;
        }
        selectedFile = file;
        
        long sizeKb = file.length() / 1024;
        fileLabel.setText("\uD83D\uDCC4 " + file.getName() + " (" + sizeKb + " KB)");
        fileLabel.setVisible(true);
        
        hideError();
        analyzeBtn.setDisable(false);
    }

    private void handleAnalyze() {
        if (selectedFile == null) return;

        String targetRole = roleField.getText();

        analyzeBtn.setDisable(true);
        spinner.setVisible(true);
        spinner.setManaged(true);
        hideError();

        Task<AnalysisResult> analyzeTask = new Task<>() {
            @Override
            protected AnalysisResult call() throws Exception {
                return ApiClient.analyzeResume(selectedFile, targetRole);
            }
        };

        analyzeTask.setOnSucceeded(e -> {
            AnalysisResult result = analyzeTask.getValue();
            Platform.runLater(() -> {
                spinner.setVisible(false);
                spinner.setManaged(false);
                analyzeBtn.setDisable(false);
                mainApp.showResultsScreen(result);
            });
        });

        analyzeTask.setOnFailed(e -> {
            Throwable ex = analyzeTask.getException();
            Platform.runLater(() -> {
                spinner.setVisible(false);
                spinner.setManaged(false);
                analyzeBtn.setDisable(false);
                showErrorDialog("Analysis failed", ex.getMessage());
            });
        });

        Thread thread = new Thread(analyzeTask);
        thread.setDaemon(true);
        thread.start();
    }

    private void showErrorDialog(String title, String rawMsg) {
        // Detect missing or invalid API key scenarios
        boolean isMissingKey = rawMsg != null && (
                rawMsg.contains("MISSING_API_KEY") ||
                rawMsg.contains("401") ||
                rawMsg.contains("403") ||
                rawMsg.toLowerCase().contains("api key") ||
                rawMsg.toLowerCase().contains("invalid_api_key") ||
                rawMsg.toLowerCase().contains("authentication")
        );

        if (isMissingKey) {
            showApiKeyDialog();
            return;
        }

        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);

        String displayMsg = rawMsg;
        if (rawMsg != null) {
            if (rawMsg.contains("413") || rawMsg.toLowerCase().contains("too large")) {
                displayMsg = "File too large. Please ensure your PDF is under 5MB.";
            } else if (rawMsg.contains("503") || rawMsg.toLowerCase().contains("unavailable")) {
                displayMsg = "AI service unavailable. Please check your internet connection or Groq API key.";
            }
        }

        alert.setContentText(displayMsg);

        javafx.scene.control.ButtonType retryBtn = new javafx.scene.control.ButtonType("Retry");
        javafx.scene.control.ButtonType closeBtn = new javafx.scene.control.ButtonType("Close", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(retryBtn, closeBtn);

        alert.showAndWait().ifPresent(type -> {
            if (type == retryBtn) {
                handleAnalyze();
            }
        });
    }

    /**
     * Shows the API key dialog and, on success, persists the key and retries analysis.
     */
    private void showApiKeyDialog() {
        ApiKeyDialog.show().ifPresent(key -> {
            // Send key to backend (background task so we don't block UI thread)
            javafx.concurrent.Task<Void> saveTask = new javafx.concurrent.Task<>() {
                @Override
                protected Void call() throws Exception {
                    ApiClient.updateApiKey(key);
                    return null;
                }
            };

            saveTask.setOnSucceeded(e -> javafx.application.Platform.runLater(this::handleAnalyze));

            saveTask.setOnFailed(e -> javafx.application.Platform.runLater(() -> {
                Throwable ex = saveTask.getException();
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Save Failed");
                alert.setHeaderText(null);
                alert.setContentText("Could not save API key: " + (ex != null ? ex.getMessage() : "Unknown error"));
                alert.showAndWait();
            }));

            Thread t = new Thread(saveTask);
            t.setDaemon(true);
            t.start();
        });
    }

    private void showError(String msg) {
        showErrorDialog("Upload Error", msg);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
