package com.resumeanalyzer.service;

import com.resumeanalyzer.model.AnalysisResult;
import com.resumeanalyzer.model.ResumeAnalysis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ResumeAnalysisServiceTest {

    @Mock
    private PDFParserService pdfParserService;

    @Mock
    private GrokApiService grokApiService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private PromptBuilderService promptBuilderService;

    @InjectMocks
    private ResumeAnalysisService resumeAnalysisService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // ── analyze() tests ───────────────────────────────────────────────────────

    @Test
    void testAnalyze_happyPath() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "Content".getBytes());
        String mockText = "Raw Resume Text";
        String mockPrompt = "Prompt for AI";
        String mockJsonResponse = "{\"ats_score\": 95, \"overall_rating\": \"Excellent\"}";

        when(pdfParserService.extractText(any())).thenReturn(mockText);
        when(promptBuilderService.buildAnalysisPrompt(anyString(), any())).thenReturn(mockPrompt);
        when(grokApiService.callGrok(anyString())).thenReturn(mockJsonResponse);

        AnalysisResult result = resumeAnalysisService.analyze(file, "Software Engineer");

        assertNotNull(result);
        assertEquals(95, result.getAtsScore());
        verify(fileStorageService, times(1)).save(any(ResumeAnalysis.class));
    }

    @Test
    void testAnalyze_pdfParsingFails() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "Content".getBytes());
        when(pdfParserService.extractText(any())).thenThrow(new RuntimeException("Parser error"));

        assertThrows(RuntimeException.class, () -> resumeAnalysisService.analyze(file, null));

        // Verify that a FAILED status was saved
        verify(fileStorageService, times(1)).save(argThat(analysis -> "FAILED".equals(analysis.getStatus())));
    }

    @Test
    void testAnalyze_grokApiFails() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "Content".getBytes());
        when(pdfParserService.extractText(any())).thenReturn("Text");
        when(grokApiService.callGrok(anyString())).thenThrow(new IOException("API Down"));

        assertThrows(RuntimeException.class, () -> resumeAnalysisService.analyze(file, null));
        verify(fileStorageService, times(1)).save(argThat(analysis -> "FAILED".equals(analysis.getStatus())));
    }

    @Test
    void testAnalyze_nullFileHandledGracefully() {
        // Null file should result in RuntimeException (not NPE)
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeAnalysisService.analyze(null, null));
        assertNotNull(ex.getMessage());
    }

    // ── getHistory() tests ────────────────────────────────────────────────────

    @Test
    void testGetHistory_delegatesToStorage() throws IOException {
        when(fileStorageService.findRecent(20)).thenReturn(List.of(new ResumeAnalysis()));

        List<ResumeAnalysis> history = resumeAnalysisService.getHistory();

        assertFalse(history.isEmpty());
        verify(fileStorageService, times(1)).findRecent(20);
    }

    @Test
    void testGetHistory_storageFailureWrapped() throws IOException {
        when(fileStorageService.findRecent(20)).thenThrow(new IOException("IO error"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeAnalysisService.getHistory());
        assertTrue(ex.getMessage().contains("Failed to fetch history"));
    }

    // ── saveApiKey() tests ────────────────────────────────────────────────────

    @Test
    void testSaveApiKey_delegatesToFileStorage() throws IOException {
        resumeAnalysisService.saveApiKey("gsk_test-key");

        verify(fileStorageService, times(1)).saveApiKey("gsk_test-key");
    }

    @Test
    void testSaveApiKey_storageFailureWrapped() throws IOException {
        doThrow(new IOException("Disk full")).when(fileStorageService).saveApiKey(anyString());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> resumeAnalysisService.saveApiKey("gsk_test-key"));
        assertTrue(ex.getMessage().contains("Failed to save API key"));
    }
}
