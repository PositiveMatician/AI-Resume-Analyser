package com.resumeanalyzer.gui;

import com.resumeanalyzer.model.ResumeAnalysis;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Screen displaying the history of past resume analyses.
 */
public class HistoryScreen extends BorderPane {

    private final ResumeAnalyzerApp mainApp;
    private TableView<ResumeAnalysis> table;
    private ProgressIndicator spinner;
    private Label errorLabel;

    public HistoryScreen(ResumeAnalyzerApp mainApp) {
        this.mainApp = mainApp;
        setupUI();
    }

    private void setupUI() {
        this.setStyle("-fx-background-color: #F8FAFC;");

        // Header
        VBox headerBox = new VBox(10);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPadding(new Insets(30, 0, 20, 0));

        Label title = new Label("Analysis History");
        title.setFont(Font.font("System", FontWeight.BOLD, 28));
        title.setStyle("-fx-text-fill: #1A6EBD;");

        headerBox.getChildren().add(title);
        this.setTop(headerBox);

        // Center Content
        VBox centerBox = new VBox(20);
        centerBox.setAlignment(Pos.TOP_CENTER);
        centerBox.setPadding(new Insets(0, 40, 20, 40));

        // Loading and Error Indicators
        HBox statusBox = new HBox(10);
        statusBox.setAlignment(Pos.CENTER);
        spinner = new ProgressIndicator();
        spinner.setVisible(false);
        spinner.setManaged(false);
        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: red;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        statusBox.getChildren().addAll(spinner, errorLabel);

        // Table
        table = new TableView<>();
        table.setPrefHeight(450);
        table.setStyle("-fx-font-size: 14px; -fx-background-radius: 5;");
        
        TableColumn<ResumeAnalysis, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("createdAt"));
        dateCol.setPrefWidth(200);
        
        // Format the date string if it resembles an ISO string, else leave as is
        dateCol.setCellFactory(column -> new TableCell<ResumeAnalysis, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setText(null);
                } else {
                    try {
                        LocalDateTime dt = LocalDateTime.parse(item);
                        setText(dt.format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")));
                    } catch (Exception e) {
                        setText(item); // Fallback to raw string
                    }
                }
            }
        });

        TableColumn<ResumeAnalysis, String> fileCol = new TableColumn<>("File Name");
        fileCol.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        fileCol.setPrefWidth(250);

        TableColumn<ResumeAnalysis, String> roleCol = new TableColumn<>("Target Role");
        roleCol.setCellValueFactory(new PropertyValueFactory<>("targetRole"));
        roleCol.setPrefWidth(150);

        TableColumn<ResumeAnalysis, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(100);

        table.getColumns().addAll(dateCol, fileCol, roleCol, statusCol);

        table.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null) {
                ResumeAnalysis selected = table.getSelectionModel().getSelectedItem();
                if ("COMPLETED".equals(selected.getStatus()) && selected.getResult() != null) {
                    mainApp.showResultsScreen(selected.getResult());
                } else {
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Analysis Failed");
                    alert.setHeaderText(null);
                    alert.setContentText("This analysis failed and has no results to display.");
                    alert.showAndWait();
                }
            }
        });

        centerBox.getChildren().addAll(statusBox, table);
        this.setCenter(centerBox);

        // Bottom - Back button
        HBox bottomBox = new HBox();
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(10, 0, 30, 0));
        Button backBtn = new Button("Back to Upload");
        backBtn.setStyle("-fx-background-color: #64748B; -fx-text-fill: white; -fx-padding: 10 20; -fx-font-weight: bold; -fx-background-radius: 5;");
        backBtn.setOnAction(e -> mainApp.showUploadScreen());
        bottomBox.getChildren().add(backBtn);
        this.setBottom(bottomBox);
    }

    /**
     * Triggers a refresh of the history data from the server.
     */
    public void loadData() {
        spinner.setVisible(true);
        spinner.setManaged(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        table.setItems(FXCollections.observableArrayList());

        Task<List<ResumeAnalysis>> loadTask = new Task<>() {
            @Override
            protected List<ResumeAnalysis> call() throws Exception {
                return ApiClient.getHistory();
            }
        };

        loadTask.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                spinner.setVisible(false);
                spinner.setManaged(false);
                table.setItems(FXCollections.observableArrayList(loadTask.getValue()));
                if (loadTask.getValue().isEmpty()) {
                    errorLabel.setText("No previous analyses found.");
                    errorLabel.setStyle("-fx-text-fill: #475569;");
                    errorLabel.setVisible(true);
                    errorLabel.setManaged(true);
                }
            });
        });

        loadTask.setOnFailed(e -> {
            Platform.runLater(() -> {
                spinner.setVisible(false);
                spinner.setManaged(false);
                errorLabel.setText("Failed to load history: " + loadTask.getException().getMessage());
                errorLabel.setStyle("-fx-text-fill: red;");
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
            });
        });

        Thread t = new Thread(loadTask);
        t.setDaemon(true);
        t.start();
    }
}
