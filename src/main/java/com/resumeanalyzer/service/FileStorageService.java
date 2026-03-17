package com.resumeanalyzer.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.resumeanalyzer.model.ResumeAnalysis;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service responsible for saving and retrieving analysis results as local JSON files.
 * Replaces any usage of databases (like MongoDB).
 */
@Service
public class FileStorageService {

    private static final String SETTINGS_FILE = "settings.json";

    @Value("${storage.data.dir}")
    private String dataDir;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    @PostConstruct
    public void init() {
        File directory = new File(dataDir);
        if (!directory.exists()) {
            boolean created = directory.mkdirs();
            if (!created) {
                System.err.println("WARNING: Failed to create storage directory at " + dataDir);
            }
        }
        
        // Phase 7: Add writability check
        if (directory.exists() && !directory.canWrite()) {
            throw new RuntimeException("Cannot write to storage directory. Check folder permissions: " + dataDir);
        }
    }

    /**
     * Saves the analysis as a JSON file.
     *
     * @param analysis The analysis object to save.
     * @throws IOException If writing to the file system fails.
     */
    public void save(ResumeAnalysis analysis) throws IOException {
        String json = gson.toJson(analysis);
        // Prefix with timestamp for correct alphabetical sorting (newest first)
        // Append ID for uniqueness
        long ts = (analysis.getTimestamp() > 0) ? analysis.getTimestamp() : System.currentTimeMillis();
        String id = (analysis.getId() != null) ? analysis.getId() : "unnamed";
        String filename = dataDir + File.separator + "analysis_" + ts + "_" + id + ".json";
        Files.writeString(Path.of(filename), json);
    }

    /**
     * Retrieves all saved analyses from the storage directory.
     *
     * @return A list of all ResumeAnalysis objects, newest first.
     * @throws IOException If reading from the file system fails.
     */
    public List<ResumeAnalysis> findAll() throws IOException {
        File directory = new File(dataDir);
        File[] files = directory.listFiles((dir, name) -> name.endsWith(".json"));

        if (files == null || files.length == 0) {
            return new ArrayList<>();
        }

        // Sort files by name descending (newest timestamp first)
        Arrays.sort(files, Comparator.comparing(File::getName).reversed());

        List<ResumeAnalysis> analyses = new ArrayList<>();
        for (File file : files) {
            try {
                String json = Files.readString(file.toPath());
                ResumeAnalysis analysis = gson.fromJson(json, ResumeAnalysis.class);
                if (analysis != null) {
                    analyses.add(analysis);
                }
            } catch (Exception e) {
                System.err.println("WARNING: Failed to parse JSON from file " + file.getName() + ": " + e.getMessage());
                // Skip corrupted files instead of failing the whole request
            }
        }
        return analyses;
    }

    /**
     * Retrieves the most recent analyses up to the specified limit.
     *
     * @param limit The maximum number of analyses to return.
     * @return A list of up to 'limit' recent ResumeAnalysis objects.
     * @throws IOException If reading from the file system fails.
     */
    public List<ResumeAnalysis> findRecent(int limit) throws IOException {
        return findAll().stream().limit(limit).collect(Collectors.toList());
    }

    /**
     * Retrieves a specific analysis by its ID.
     *
     * @param id The UUID of the analysis.
     * @return An Optional containing the ResumeAnalysis if found, empty otherwise.
     * @throws IOException If reading from the file system fails.
     */
    public Optional<ResumeAnalysis> findById(String id) throws IOException {
        return findAll().stream()
                .filter(analysis -> analysis.getId() != null && analysis.getId().equals(id))
                .findFirst();
    }

    /**
     * Deletes a specific analysis by its ID.
     *
     * @param id The UUID of the analysis.
     * @return true if the file was deleted, false if not found.
     * @throws IOException If reading or deleting from the file system fails.
     */
    public boolean deleteById(String id) throws IOException {
        File directory = new File(dataDir);
        File[] files = directory.listFiles((dir, name) -> name.endsWith(".json"));

        if (files == null) {
            return false;
        }

        for (File file : files) {
            try {
                String json = Files.readString(file.toPath());
                ResumeAnalysis analysis = gson.fromJson(json, ResumeAnalysis.class);
                if (analysis != null && analysis.getId() != null && analysis.getId().equals(id)) {
                    return file.delete();
                }
            } catch (Exception e) {
                // Ignore errors reading individual files
            }
        }
        return false;
    }

    /**
     * Counts the total number of analyses with a specific status.
     *
     * @param status The status string (e.g., "COMPLETED", "FAILED").
     * @return The count of matching analyses.
     * @throws IOException If reading from the file system fails.
     */
    public long countByStatus(String status) throws IOException {
        return findAll().stream()
                .filter(analysis -> status.equals(analysis.getStatus()))
                .count();
    }

    /**
     * Saves the Groq API key to the settings file for persistence across restarts.
     *
     * @param apiKey The Groq API key to persist.
     * @throws IOException If writing to the settings file fails.
     */
    public void saveApiKey(String apiKey) throws IOException {
        JsonObject settings = readSettings();
        settings.addProperty("grok_api_key", apiKey);
        Path parentDir = resolveSettingsDir();
        Files.writeString(parentDir.resolve(SETTINGS_FILE), gson.toJson(settings));
    }

    /**
     * Retrieves the persisted Groq API key from the settings file.
     *
     * @return The stored API key, or null if not found.
     */
    public String getApiKey() {
        try {
            JsonObject settings = readSettings();
            if (settings.has("grok_api_key")) {
                String key = settings.get("grok_api_key").getAsString();
                return (key != null && !key.isBlank()) ? key : null;
            }
        } catch (Exception e) {
            System.err.println("Could not read settings file: " + e.getMessage());
        }
        return null;
    }

    /**
     * Reads the settings JSON file, returning an empty object if not found.
     */
    private JsonObject readSettings() throws IOException {
        Path parentDir = resolveSettingsDir();
        Path settingsPath = parentDir.resolve(SETTINGS_FILE);
        if (!Files.exists(settingsPath)) {
            return new JsonObject();
        }
        String json = Files.readString(settingsPath);
        return JsonParser.parseString(json).getAsJsonObject();
    }

    /**
     * Returns the parent directory of the data dir, where settings.json lives.
     * Creates the directory if it doesn't exist.
     */
    private Path resolveSettingsDir() throws IOException {
        Path dataDirPath = Path.of(dataDir).toAbsolutePath();
        Path parent = dataDirPath.getParent();
        if (parent == null) {
            parent = dataDirPath; // fallback: use dataDir itself
        }
        if (!Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        return parent;
    }
}
