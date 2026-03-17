package com.resumeanalyzer.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.annotation.PostConstruct;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * Service responsible for communicating with the Grok API (xAI).
 * Uses OkHttp 4.x to send prompts and receive JSON analysis responses.
 */
@Service
public class GrokApiService {

    @Value("${grok.api.key:}")
    private String apiKey;

    @Value("${grok.api.url}")
    private String apiUrl;

    @Value("${grok.api.model}")
    private String modelName;

    private final OkHttpClient client = new OkHttpClient();

    private final FileStorageService fileStorageService;

    @Autowired
    public GrokApiService(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostConstruct
    public void init() {
        String storedKey = fileStorageService.getApiKey();
        boolean hasPropertyKey = apiKey != null && !apiKey.trim().isEmpty() && !"YOUR_API_KEY".equals(apiKey);
        if (storedKey == null && !hasPropertyKey) {
            System.err.println("WARNING: No Groq API key found. Set grok.api.key in application.properties or enter it via the application UI.");
        } else if (storedKey != null) {
            System.out.println("INFO: Using persisted Groq API key from settings.json.");
        }
    }

    /**
     * Calls the Grok API with a default JSON-focused system message.
     */
    public String callGrok(String userPrompt) throws IOException {
        return callGrok(userPrompt, "You are an expert resume reviewer. Respond ONLY in valid JSON. No markdown, no backticks, no extra text.");
    }

    /**
     * Resolves the active API key: stored settings key takes priority over application.properties.
     *
     * @return The effective API key to use.
     * @throws IOException If no API key is configured.
     */
    private String resolveApiKey() throws IOException {
        String storedKey = fileStorageService.getApiKey();
        if (storedKey != null && !storedKey.isBlank()) {
            return storedKey;
        }
        if (apiKey != null && !apiKey.isBlank() && !"YOUR_API_KEY".equals(apiKey)) {
            return apiKey;
        }
        throw new IOException("MISSING_API_KEY: No Groq API key configured. Please enter your key in the application.");
    }

    /**
     * Calls the Grok API with a custom system message.
     */
    public String callGrok(String userPrompt, String systemInstruction) throws IOException {
        String effectiveKey = resolveApiKey();
        String jsonBody = buildRequestBody(userPrompt, systemInstruction);

        RequestBody body = RequestBody.create(jsonBody, MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(apiUrl)
                .addHeader("Authorization", "Bearer " + effectiveKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                throw new IOException("Unexpected response code: " + response.code() + " - " + errorBody);
            }

            if (response.body() == null) {
                throw new IOException("Empty response body from API.");
            }

            String responseString = response.body().string();
            return extractContentFromResponse(responseString);
        }
    }

    private String buildRequestBody(String userPrompt, String systemInstruction) {
        JsonObject systemMessage = new JsonObject();
        systemMessage.addProperty("role", "system");
        systemMessage.addProperty("content", systemInstruction);

        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");
        userMessage.addProperty("content", userPrompt);

        JsonArray messages = new JsonArray();
        messages.add(systemMessage);
        messages.add(userMessage);

        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("model", modelName);
        requestBody.addProperty("max_tokens", 2048);
        requestBody.addProperty("temperature", 0.3);
        requestBody.add("messages", messages);

        return requestBody.toString();
    }

    private String extractContentFromResponse(String responseJson) {
        JsonObject jsonObject = JsonParser.parseString(responseJson).getAsJsonObject();
        String content = jsonObject.getAsJsonArray("choices")
                .get(0).getAsJsonObject()
                .getAsJsonObject("message")
                .get("content").getAsString();

        // Strip markdown fences if Grok returns them despite instructions
        if (content.startsWith("```json")) {
            content = content.substring(7);
        } else if (content.startsWith("```")) {
            content = content.substring(3);
        }

        if (content.endsWith("```")) {
            content = content.substring(0, content.length() - 3);
        }

        return content.trim();
    }
}
