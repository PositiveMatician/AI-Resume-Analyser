package com.resumeanalyzer.gui;

import com.resumeanalyzer.ResumeAnalyzerApplication;
import com.resumeanalyzer.model.AnalysisResult;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * The main JavaFX application class that manages screens and lifecycle.
 */
public class ResumeAnalyzerApp extends Application {

    private ConfigurableApplicationContext springContext;
    private BorderPane rootLayout;
    
    private UploadScreen uploadScreen;
    private HistoryScreen historyScreen;

    @Override
    public void init() {
        // Start Spring Boot context alongside JavaFX
        String[] args = getParameters().getRaw().toArray(new String[0]);
        springContext = new SpringApplicationBuilder(ResumeAnalyzerApplication.class).run(args);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("AI Resume Analyzer");

        rootLayout = new BorderPane();
        rootLayout.setStyle("-fx-background-color: #F8FAFC;");

        // Top Navigation Bar
        HBox navBar = new HBox(15);
        navBar.setPadding(new Insets(15, 20, 15, 20));
        navBar.setStyle("-fx-background-color: white; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 2);");

        Button navUpload = new Button("Analyze");
        navUpload.setStyle("-fx-background-color: transparent; -fx-text-fill: #1A6EBD; -fx-font-weight: bold; -fx-font-size: 14px; -fx-cursor: hand;");
        navUpload.setOnAction(e -> showUploadScreen());

        Button navHistory = new Button("History");
        navHistory.setStyle("-fx-background-color: transparent; -fx-text-fill: #64748B; -fx-font-weight: bold; -fx-font-size: 14px; -fx-cursor: hand;");
        navHistory.setOnAction(e -> showHistoryScreen());

        navBar.getChildren().addAll(navUpload, navHistory);
        rootLayout.setTop(navBar);

        // Initialize screens
        uploadScreen = new UploadScreen(this, primaryStage);
        historyScreen = new HistoryScreen(this);

        // Show default screen
        showUploadScreen();

        Scene scene = new Scene(rootLayout, 900, 700);
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (springContext != null) {
            springContext.close();
        }
        Platform.exit();
    }

    public void showUploadScreen() {
        rootLayout.setCenter(uploadScreen);
    }

    public void showResultsScreen(AnalysisResult result) {
        ResultsScreen resultsScreen = new ResultsScreen(this, result);
        rootLayout.setCenter(resultsScreen);
    }

    public void showHistoryScreen() {
        historyScreen.loadData();
        rootLayout.setCenter(historyScreen);
    }

    public Stage getPrimaryStage() {
        return (Stage) rootLayout.getScene().getWindow();
    }

    public BorderPane getRootLayout() {
        return rootLayout;
    }
}
