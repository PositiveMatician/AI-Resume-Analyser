package com.resumeanalyzer.gui;

import com.resumeanalyzer.model.AnalysisResult;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

/**
 * The results dashboard screen displaying the AI analysis.
 */
public class ResultsScreen extends ScrollPane {

    private final ResumeAnalyzerApp mainApp;
    private final AnalysisResult result;

    public ResultsScreen(ResumeAnalyzerApp mainApp, AnalysisResult result) {
        this.mainApp = mainApp;
        this.result = result;
        setupUI();
    }

    private void setupUI() {
        this.setFitToWidth(true);
        this.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 20;");

        VBox content = new VBox(25);
        content.setPadding(new Insets(20));
        content.setMaxWidth(800);
        content.setAlignment(Pos.TOP_CENTER);

        // Section A: ATS Score & Rating
        HBox scoreBox = new HBox(30);
        scoreBox.setAlignment(Pos.CENTER);
        
        VBox scoreDisplay = new VBox(10);
        scoreDisplay.setAlignment(Pos.CENTER);
        
        Integer atsScore = result.getAtsScore() != null ? result.getAtsScore() : 0;
        Label scoreVal = new Label(atsScore + "/100");
        scoreVal.setFont(Font.font("System", FontWeight.BOLD, 48));
        
        ProgressBar scoreBar = new ProgressBar(atsScore / 100.0);
        scoreBar.setPrefWidth(200);
        
        String color = atsScore >= 75 ? "#22C55E" : (atsScore >= 50 ? "#F59E0B" : "#EF4444");
        scoreBar.setStyle("-fx-accent: " + color + ";");
        scoreVal.setStyle("-fx-text-fill: " + color + ";");
        
        String rating = result.getOverallRating() != null ? result.getOverallRating() : "N/A";
        Label ratingBadge = new Label(rating);
        ratingBadge.setStyle("-fx-background-color: " + color + "33; -fx-text-fill: " + color + ";" +
                "-fx-padding: 8 16; -fx-background-radius: 20; -fx-font-weight: bold; -fx-font-size: 18px;");

        scoreDisplay.getChildren().addAll(scoreVal, scoreBar, new Label("ATS Score"));
        scoreBox.getChildren().addAll(scoreDisplay, ratingBadge);

        // Label summary
        Label summary = new Label(result.getSummary() != null ? result.getSummary() : "No summary available.");
        summary.setWrapText(true);
        summary.setStyle("-fx-font-size: 16px; -fx-text-fill: #334155;");

        // Section B: Skills & Keywords
        HBox skillsBox = new HBox(40);
        skillsBox.setAlignment(Pos.TOP_CENTER);
        
        VBox detectedBox = createChipSection("Detected Skills", result.getDetectedSkills(), "#22C55E", "#DCFCE7");
        VBox missingBox = createChipSection("Missing Keywords", result.getMissingKeywords(), "#EF4444", "#FEE2E2");
        skillsBox.getChildren().addAll(detectedBox, missingBox);

        // Section C: Strengths & Weaknesses
        HBox feedbackBox = new HBox(40);
        feedbackBox.setAlignment(Pos.TOP_CENTER);
        
        VBox strengthBox = createListSection("Strengths", result.getStrengths(), "#16A34A");
        VBox weaknessBox = createListSection("Weaknesses", result.getWeaknesses(), "#D97706");
        feedbackBox.getChildren().addAll(strengthBox, weaknessBox);

        // Section D: Improvements
        VBox improvementBox = createListSection("Suggested Improvements", result.getImprovements(), "#1A6EBD");

        // Section E: Job Match Cards
        VBox jobMatchSection = new VBox(15);
        jobMatchSection.setAlignment(Pos.TOP_LEFT);
        Label matchTitle = new Label("Potential Job Matches");
        matchTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
        jobMatchSection.getChildren().add(matchTitle);

        HBox matchCards = new HBox(15);
        matchCards.setAlignment(Pos.TOP_LEFT);
        if (result.getJobMatches() != null) {
            for (AnalysisResult.JobMatch match : result.getJobMatches()) {
                VBox card = new VBox(8);
                card.setPadding(new Insets(15));
                card.setPrefWidth(180);
                card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 2);");
                
                Label roleLabel = new Label(match.getRole());
                roleLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
                roleLabel.setWrapText(true);
                
                Integer matchPercent = match.getMatchPercent() != null ? match.getMatchPercent() : 0;
                ProgressBar matchBar = new ProgressBar(matchPercent / 100.0);
                matchBar.setPrefWidth(150);
                matchBar.setStyle("-fx-accent: #1A6EBD;");
                
                Label percentLabel = new Label(matchPercent + "% Match");
                percentLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
                
                card.getChildren().addAll(roleLabel, matchBar, percentLabel);
                matchCards.getChildren().add(card);
            }
        }
        jobMatchSection.getChildren().add(matchCards);

        // Section F: Section Scores Table
        VBox sectionScoresBox = new VBox(15);
        sectionScoresBox.setAlignment(Pos.TOP_LEFT);
        Label scoresTitle = new Label("Detailed Section Analysis");
        scoresTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
        sectionScoresBox.getChildren().add(scoresTitle);

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(12);
        grid.setPadding(new Insets(10, 0, 10, 0));

        AnalysisResult.SectionScores ss = result.getSectionScores();
        if (ss != null) {
            addScoreRow(grid, 0, "Professional Summary", ss.getSummarySection());
            addScoreRow(grid, 1, "Work Experience", ss.getExperience());
            addScoreRow(grid, 2, "Technical Skills", ss.getSkills());
            addScoreRow(grid, 3, "Education", ss.getEducation());
            addScoreRow(grid, 4, "Formatting & Layout", ss.getFormatting());
        }

        sectionScoresBox.getChildren().add(grid);

        // Action Buttons
        HBox actionBox = new HBox(20);
        actionBox.setAlignment(Pos.CENTER);
        actionBox.setPadding(new Insets(30, 0, 0, 0));

        Button rewriteBtn = new Button("Rewrite Resume");
        rewriteBtn.setStyle("-fx-background-color: white; -fx-border-color: #1A6EBD; -fx-text-fill: #1A6EBD; -fx-padding: 10 20; -fx-font-weight: bold; -fx-background-radius: 5; -fx-border-radius: 5;");
        rewriteBtn.setDisable(result.getResumeText() == null);
        rewriteBtn.setOnAction(e -> handleRewrite());

        Button letterBtn = new Button("Generate Cover Letter");
        letterBtn.setStyle("-fx-background-color: white; -fx-border-color: #1A6EBD; -fx-text-fill: #1A6EBD; -fx-padding: 10 20; -fx-font-weight: bold; -fx-background-radius: 5; -fx-border-radius: 5;");
        letterBtn.setDisable(result.getResumeText() == null);
        letterBtn.setOnAction(e -> handleCoverLetter());

        Button backBtn = new Button("Analyze Another");
        backBtn.setStyle("-fx-background-color: #1A6EBD; -fx-text-fill: white; -fx-padding: 10 20; -fx-font-weight: bold; -fx-background-radius: 5;");
        backBtn.setOnAction(e -> mainApp.showUploadScreen());

        actionBox.getChildren().addAll(rewriteBtn, letterBtn, backBtn);

        content.getChildren().addAll(scoreBox, summary, skillsBox, feedbackBox, improvementBox, jobMatchSection, sectionScoresBox, actionBox);
        this.setContent(content);
    }

    private void handleRewrite() {
        // ── Step 1: Ask for optional instructions ────────────────────────────
        Dialog<String> instructionsDialog = new Dialog<>();
        instructionsDialog.setTitle("Rewrite Resume");
        instructionsDialog.setHeaderText("Any specific instructions? (optional)");

        ButtonType rewriteBtnType = new ButtonType("Rewrite", ButtonBar.ButtonData.OK_DONE);
        instructionsDialog.getDialogPane().getButtonTypes().addAll(rewriteBtnType, ButtonType.CANCEL);

        VBox dialogContent = new VBox(10);
        dialogContent.setPadding(new Insets(10, 10, 10, 10));

        Label hint = new Label(
                "Leave blank to auto-fix identified weaknesses, or add instructions\n" +
                "such as a job description, skills to highlight, tone, or role.");
        hint.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
        hint.setWrapText(true);

        TextArea instructionsArea = new TextArea();
        instructionsArea.setPromptText(
                "e.g. Tailor for a Senior Java Backend Engineer role at a fintech startup. " +
                "Highlight Spring Boot, Kafka, and AWS skills. Keep tone formal.");
        instructionsArea.setWrapText(true);
        instructionsArea.setPrefRowCount(5);
        instructionsArea.setPrefWidth(480);

        dialogContent.getChildren().addAll(hint, instructionsArea);
        instructionsDialog.getDialogPane().setContent(dialogContent);
        instructionsDialog.getDialogPane().setPrefWidth(520);

        instructionsDialog.setResultConverter(btn ->
                btn == rewriteBtnType ? instructionsArea.getText().trim() : null);

        instructionsDialog.showAndWait().ifPresent(instructions -> {
            // ── Step 2: Show loading overlay and fire request ─────────────────
            VBox loadingBox = createLoadingOverlay("Rewriting your resume…");
            mainApp.getRootLayout().setCenter(loadingBox);

            Task<byte[]> task = new Task<>() {
                @Override
                protected byte[] call() throws Exception {
                    return ApiClient.rewriteResume(
                            result.getResumeText(),
                            result.getWeaknesses(),
                            instructions.isEmpty() ? null : instructions,
                            result);
                }
            };

            task.setOnSucceeded(e -> Platform.runLater(() -> {
                mainApp.showResultsScreen(result);
                saveDocxWithChooser(task.getValue(), "rewritten_resume.docx", "Rewritten Resume");
            }));

            task.setOnFailed(e -> Platform.runLater(() -> {
                mainApp.showResultsScreen(result);
                showErrorAlert("Rewriting Failed", task.getException().getMessage(), () -> handleRewrite());
            }));

            new Thread(task).start();
        });
    }

    private void handleCoverLetter() {
        Dialog<javafx.util.Pair<String, String>> inputDialog = new Dialog<>();
        inputDialog.setTitle("Generate Cover Letter");
        inputDialog.setHeaderText("Enter target company and job details");

        ButtonType submitBtnType = new ButtonType("Generate", ButtonBar.ButtonData.OK_DONE);
        inputDialog.getDialogPane().getButtonTypes().addAll(submitBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField company = new TextField();
        company.setPromptText("Company Name");
        TextField jobTitle = new TextField();
        jobTitle.setPromptText("Job Title");

        grid.add(new Label("Company:"), 0, 0);
        grid.add(company, 1, 0);
        grid.add(new Label("Job Title:"), 0, 1);
        grid.add(jobTitle, 1, 1);

        inputDialog.getDialogPane().setContent(grid);

        inputDialog.setResultConverter(dialogButton -> {
            if (dialogButton == submitBtnType) {
                return new javafx.util.Pair<>(company.getText(), jobTitle.getText());
            }
            return null;
        });

        inputDialog.showAndWait().ifPresent(data -> {
            VBox loadingBox = createLoadingOverlay("Generating your tailored cover letter...");
            mainApp.getRootLayout().setCenter(loadingBox);

            Task<byte[]> task = new Task<>() {
                @Override
                protected byte[] call() throws Exception {
                    return ApiClient.generateCoverLetter(result.getResumeText(), data.getKey(), data.getValue());
                }
            };

            String safeCompany = data.getKey().isBlank() ? "company"
                    : data.getKey().replaceAll("[^a-zA-Z0-9_\\-]", "_");
            String filename = "cover_letter_" + safeCompany + ".docx";

            task.setOnSucceeded(e -> Platform.runLater(() -> {
                mainApp.showResultsScreen(result);
                saveDocxWithChooser(task.getValue(), filename, "Cover Letter");
            }));

            task.setOnFailed(e -> Platform.runLater(() -> {
                mainApp.showResultsScreen(result);
                showErrorAlert("Generation Failed", task.getException().getMessage(), this::handleCoverLetter);
            }));

            new Thread(task).start();
        });
    }

    private void saveDocxWithChooser(byte[] docxBytes, String suggestedFilename, String docType) {
        javafx.stage.DirectoryChooser chooser = new javafx.stage.DirectoryChooser();
        chooser.setTitle("Choose folder to save " + docType);

        // Default to user's Documents folder if it exists
        java.io.File defaultDir = new java.io.File(System.getProperty("user.home"), "Documents");
        if (!defaultDir.exists()) defaultDir = new java.io.File(System.getProperty("user.home"));
        chooser.setInitialDirectory(defaultDir);

        java.io.File selectedDir = chooser.showDialog(mainApp.getPrimaryStage());
        if (selectedDir == null) return; // User cancelled

        java.io.File outputFile = new java.io.File(selectedDir, suggestedFilename);

        // If file already exists, append a counter to avoid overwriting
        int counter = 1;
        while (outputFile.exists()) {
            String base = suggestedFilename.replace(".docx", "");
            outputFile = new java.io.File(selectedDir, base + "_" + counter + ".docx");
            counter++;
        }

        try {
            java.nio.file.Files.write(outputFile.toPath(), docxBytes);
        } catch (java.io.IOException ex) {
            showErrorAlert("Save Failed", "Could not write file: " + ex.getMessage(), null);
            return;
        }

        // Show success alert with the saved filename
        final java.io.File savedFile = outputFile;
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(docType + " Saved");
        alert.setHeaderText(null);
        alert.setContentText(docType + " saved as:\n" + savedFile.getName()
                + "\n\nLocation: " + selectedDir.getAbsolutePath());

        ButtonType openFileBtn  = new ButtonType("Open File");
        ButtonType openFolderBtn = new ButtonType("Open Folder");
        ButtonType closeBtn = new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(openFileBtn, openFolderBtn, closeBtn);

        alert.showAndWait().ifPresent(type -> {
            if (type == openFileBtn) {
                try {
                    java.awt.Desktop.getDesktop().open(savedFile);
                } catch (java.io.IOException ex) {
                    try {
                        new ProcessBuilder("xdg-open", savedFile.getAbsolutePath()).start();
                    } catch (java.io.IOException ignored) { }
                }
            } else if (type == openFolderBtn) {
                try {
                    java.awt.Desktop.getDesktop().open(selectedDir);
                } catch (java.io.IOException ex) {
                    try {
                        new ProcessBuilder("xdg-open", selectedDir.getAbsolutePath()).start();
                    } catch (java.io.IOException ignored) { }
                }
            }
        });
    }

    private void showTextResultDialog(String title, String contentText) {
        Stage dialog = new Stage();
        dialog.setTitle(title);
        dialog.initOwner(mainApp.getPrimaryStage());
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: white;");

        Label label = new Label(title);
        label.setFont(Font.font("System", FontWeight.BOLD, 20));

        TextArea textArea = new TextArea(contentText);
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefHeight(400);
        textArea.setPrefWidth(600);
        textArea.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 13px;");

        Button copyBtn = new Button("Copy to Clipboard");
        copyBtn.setStyle("-fx-background-color: #1A6EBD; -fx-text-fill: white; -fx-padding: 8 16; -fx-font-weight: bold;");
        copyBtn.setOnAction(e -> {
            javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
            javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
            content.putString(textArea.getText());
            clipboard.setContent(content);
            copyBtn.setText("Copied!");
        });

        Button closeBtn = new Button("Close");
        closeBtn.setOnAction(e -> dialog.close());

        HBox btnBox = new HBox(15, copyBtn, closeBtn);
        btnBox.setAlignment(Pos.CENTER_RIGHT);

        layout.getChildren().addAll(label, textArea, btnBox);

        Scene scene = new Scene(layout);
        dialog.setScene(scene);
        dialog.show();
    }

    private VBox createLoadingOverlay(String message) {
        VBox box = new VBox(20);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(248, 250, 252, 0.8);");
        
        ProgressIndicator spinner = new ProgressIndicator();
        Label msgLabel = new Label(message);
        msgLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        msgLabel.setStyle("-fx-text-fill: #1A6EBD;");
        
        box.getChildren().addAll(spinner, msgLabel);
        return box;
    }

    private void showErrorAlert(String title, String rawMsg, Runnable retryAction) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        
        String displayMsg = rawMsg;
        if (rawMsg != null) {
            if (rawMsg.contains("503") || rawMsg.toLowerCase().contains("unavailable")) {
                displayMsg = "AI service unavailable. Please check your internet connection or Groq API key.";
            }
        }
        alert.setContentText(displayMsg);

        ButtonType retryBtn = new ButtonType("Retry");
        ButtonType closeBtn = new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(retryBtn, closeBtn);

        alert.showAndWait().ifPresent(type -> {
            if (type == retryBtn && retryAction != null) {
                retryAction.run();
            }
        });
    }

    private void addScoreRow(GridPane grid, int row, String labelText, Integer score) {
        if (score == null) score = 0;
        Label label = new Label(labelText);
        label.setPrefWidth(200);
        label.setStyle("-fx-font-size: 14px; -fx-text-fill: #334155;");
        
        ProgressBar pb = new ProgressBar(score / 10.0);
        pb.setPrefWidth(300);
        pb.setStyle("-fx-accent: #3B82F6;");
        
        Label scoreLabel = new Label(score + "/10");
        scoreLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #475569;");
        
        grid.add(label, 0, row);
        grid.add(pb, 1, row);
        grid.add(scoreLabel, 2, row);
    }

    private VBox createChipSection(String titleStr, java.util.List<String> items, String fgColor, String bgColor) {
        VBox box = new VBox(10);
        box.setPrefWidth(350);
        
        Label title = new Label(titleStr);
        title.setFont(Font.font("System", FontWeight.BOLD, 18));
        
        FlowPane flow = new FlowPane(8, 8);
        if (items != null) {
            for (String item : items) {
                Label chip = new Label(item);
                chip.setStyle("-fx-background-color: " + bgColor + "; -fx-text-fill: " + fgColor + ";" +
                        "-fx-padding: 4 12; -fx-background-radius: 12; -fx-font-weight: bold;");
                flow.getChildren().add(chip);
            }
        }
        
        box.getChildren().addAll(title, flow);
        return box;
    }

    private VBox createListSection(String titleStr, java.util.List<String> items, String color) {
        VBox box = new VBox(10);
        box.setPrefWidth(350);
        
        Label title = new Label(titleStr);
        title.setFont(Font.font("System", FontWeight.BOLD, 18));
        title.setStyle("-fx-text-fill: " + color + ";");
        box.getChildren().add(title);
        
        if (items != null) {
            for (String item : items) {
                Label bullet = new Label("• " + item);
                bullet.setWrapText(true);
                bullet.setStyle("-fx-text-fill: #475569;");
                box.getChildren().add(bullet);
            }
        }
        
        return box;
    }
}
