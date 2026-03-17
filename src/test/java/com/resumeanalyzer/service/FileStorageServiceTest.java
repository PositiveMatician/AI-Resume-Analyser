package com.resumeanalyzer.service;

import com.resumeanalyzer.model.ResumeAnalysis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        fileStorageService = new FileStorageService();
        // Point dataDir to a temp subfolder so paths like "data/settings.json" work correctly
        ReflectionTestUtils.setField(fileStorageService, "dataDir", tempDir + "/analyses");
        fileStorageService.init();
    }

    // ── Existing analysis tests ────────────────────────────────────────────────

    @Test
    void testSave_createsJsonFile() throws IOException {
        ResumeAnalysis analysis = new ResumeAnalysis();
        analysis.setId("test-123");
        analysis.setStatus("COMPLETED");

        fileStorageService.save(analysis);

        Optional<ResumeAnalysis> found = fileStorageService.findById("test-123");
        assertTrue(found.isPresent());
        assertEquals("COMPLETED", found.get().getStatus());
    }

    @Test
    void testFindAll_returnsAllSaved() throws IOException {
        createAnalysis("id1", "COMPLETED");
        createAnalysis("id2", "FAILED");
        createAnalysis("id3", "COMPLETED");

        List<ResumeAnalysis> all = fileStorageService.findAll();
        assertEquals(3, all.size());
    }

    @Test
    void testFindAll_sortedNewestFirst() throws IOException, InterruptedException {
        createAnalysis("old", "COMPLETED");
        Thread.sleep(10); // Ensure different timestamps
        createAnalysis("new", "COMPLETED");

        List<ResumeAnalysis> all = fileStorageService.findAll();
        assertEquals("new", all.get(0).getId());
        assertEquals("old", all.get(1).getId());
    }

    @Test
    void testFindById_returnsCorrectAnalysis() throws IOException {
        createAnalysis("id1", "COMPLETED");
        createAnalysis("id2", "FAILED");

        Optional<ResumeAnalysis> found = fileStorageService.findById("id2");
        assertTrue(found.isPresent());
        assertEquals("FAILED", found.get().getStatus());
    }

    @Test
    void testDeleteById_removesFile() throws IOException {
        createAnalysis("del-me", "COMPLETED");
        assertTrue(fileStorageService.findById("del-me").isPresent());

        fileStorageService.deleteById("del-me");
        assertFalse(fileStorageService.findById("del-me").isPresent());
    }

    @Test
    void testCountByStatus_correctCount() throws IOException {
        createAnalysis("c1", "COMPLETED");
        createAnalysis("c2", "COMPLETED");
        createAnalysis("f1", "FAILED");

        assertEquals(2, fileStorageService.countByStatus("COMPLETED"));
        assertEquals(1, fileStorageService.countByStatus("FAILED"));
    }

    // ── New: API key persistence tests ────────────────────────────────────────

    @Test
    void testSaveApiKey_persistsKey() throws IOException {
        fileStorageService.saveApiKey("gsk_test-key-12345");

        String retrieved = fileStorageService.getApiKey();
        assertEquals("gsk_test-key-12345", retrieved);
    }

    @Test
    void testGetApiKey_returnsNullWhenNotSet() {
        // No key saved — should return null gracefully
        String key = fileStorageService.getApiKey();
        assertNull(key);
    }

    @Test
    void testSaveApiKey_overwritesExistingKey() throws IOException {
        fileStorageService.saveApiKey("gsk_old-key");
        fileStorageService.saveApiKey("gsk_new-key");

        assertEquals("gsk_new-key", fileStorageService.getApiKey());
    }

    @Test
    void testSaveApiKey_doesNotCorruptAnalysisFiles() throws IOException {
        createAnalysis("a1", "COMPLETED");
        fileStorageService.saveApiKey("gsk_key");

        // Analysis data should still be intact
        Optional<ResumeAnalysis> found = fileStorageService.findById("a1");
        assertTrue(found.isPresent());
        assertEquals("COMPLETED", found.get().getStatus());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void createAnalysis(String id, String status) throws IOException {
        ResumeAnalysis analysis = new ResumeAnalysis();
        analysis.setId(id);
        analysis.setStatus(status);
        analysis.setTimestamp(System.currentTimeMillis());
        fileStorageService.save(analysis);
    }
}
