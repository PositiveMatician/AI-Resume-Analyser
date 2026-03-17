package com.resumeanalyzer;

import com.resumeanalyzer.gui.ResumeAnalyzerApp;
import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the AI Resume Analyzer application.
 * Bootstraps the Spring Boot backend and the JavaFX GUI.
 */
@SpringBootApplication
public class ResumeAnalyzerApplication {

    public static void main(String[] args) {
        // Delegate launch to JavaFX Application which handles starting Spring inside its init()
        Application.launch(ResumeAnalyzerApp.class, args);
    }
}
