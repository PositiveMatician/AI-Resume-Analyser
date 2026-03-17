package com.resumeanalyzer.gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Optional;

/**
 * A premium styled JavaFX dialog that prompts the user to enter their Groq API key.
 * The key is then sent to the backend for persistence so it survives application restarts.
 */
public class ApiKeyDialog {

    /**
     * Shows the API key input dialog and returns the trimmed key if provided by the user.
     *
     * @return An Optional containing the entered API key, or empty if the user cancelled.
     */
    public static Optional<String> show() {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Groq API Key Required");
        dialog.setHeaderText(null);

        // ── Content ──────────────────────────────────────────────────────────
        VBox content = new VBox(16);
        content.setPadding(new Insets(24, 28, 8, 28));
        content.setAlignment(Pos.CENTER_LEFT);
        content.setMinWidth(460);

        // Icon + Title row
        HBox titleRow = new HBox(10);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label iconLabel = new Label("🔑");
        iconLabel.setFont(Font.font("System", 28));

        VBox titleBox = new VBox(2);
        Label heading = new Label("API Key Required");
        heading.setFont(Font.font("System", FontWeight.BOLD, 20));
        heading.setStyle("-fx-text-fill: #1A365D;");

        Label subheading = new Label("Your Groq API key will be saved for future sessions.");
        subheading.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px;");
        titleBox.getChildren().addAll(heading, subheading);
        titleRow.getChildren().addAll(iconLabel, titleBox);

        // Instruction label
        Label instruction = new Label(
                "Enter your Groq API key below. You can obtain one for free at\n" +
                "https://console.groq.com/keys");
        instruction.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px;");
        instruction.setWrapText(true);

        // Input field
        Label fieldLabel = new Label("Groq API Key");
        fieldLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        fieldLabel.setStyle("-fx-text-fill: #334155;");

        PasswordField keyField = new PasswordField();
        keyField.setPromptText("gsk_...");
        keyField.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-padding: 10 14;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 6;" +
                "-fx-background-color: #F8FAFC;"
        );
        keyField.setPrefWidth(400);

        // Toggle show / hide
        CheckBox showKey = new CheckBox("Show key");
        showKey.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");

        TextField visibleField = new TextField();
        visibleField.setPromptText("gsk_...");
        visibleField.setStyle(keyField.getStyle());
        visibleField.setPrefWidth(400);
        visibleField.setManaged(false);
        visibleField.setVisible(false);

        // Sync both fields
        keyField.textProperty().addListener((obs, o, n) -> {
            if (!visibleField.isFocused()) visibleField.setText(n);
        });
        visibleField.textProperty().addListener((obs, o, n) -> {
            if (!keyField.isFocused()) keyField.setText(n);
        });

        showKey.selectedProperty().addListener((obs, o, show) -> {
            keyField.setManaged(!show);
            keyField.setVisible(!show);
            visibleField.setManaged(show);
            visibleField.setVisible(show);
            if (show) {
                visibleField.setText(keyField.getText());
                visibleField.requestFocus();
            } else {
                keyField.setText(visibleField.getText());
                keyField.requestFocus();
            }
        });

        // Error label (initially hidden)
        Label errorLabel = new Label("");
        errorLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-size: 12px; -fx-font-weight: bold;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        content.getChildren().addAll(
                titleRow,
                instruction,
                new Separator(),
                fieldLabel,
                keyField,
                visibleField,
                showKey,
                errorLabel
        );

        // ── Buttons ──────────────────────────────────────────────────────────
        ButtonType saveButtonType = new ButtonType("Save and Continue", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        // Style the dialog pane
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 10;"
        );

        // Style the Save button
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.setStyle(
                "-fx-background-color: #1A6EBD;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 14px;" +
                "-fx-background-radius: 6;" +
                "-fx-padding: 8 20;"
        );
        // Disable Save until there is input
        saveButton.setDisable(true);
        keyField.textProperty().addListener((obs, o, n) -> saveButton.setDisable(n.trim().isEmpty()));
        visibleField.textProperty().addListener((obs, o, n) -> saveButton.setDisable(n.trim().isEmpty()));

        // ── Result converter ─────────────────────────────────────────────────
        dialog.setResultConverter(buttonType -> {
            if (buttonType == saveButtonType) {
                String key = keyField.isVisible() ? keyField.getText() : visibleField.getText();
                return key.trim();
            }
            return null;
        });

        return dialog.showAndWait().filter(key -> !key.isBlank());
    }
}
