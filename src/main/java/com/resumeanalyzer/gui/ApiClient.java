package com.resumeanalyzer.gui;

import com.google.gson.Gson;
import com.resumeanalyzer.model.AnalysisResult;
import com.resumeanalyzer.model.ResumeAnalysis;
import okhttp3.*;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Utility client for the JavaFX GUI to communicate with the Spring Boot backend.
 */
public class ApiClient {

    private static final String BASE_URL = "http://localhost:8080/api/resume";
    private static final OkHttpClient client = new OkHttpClient();
    private static final Gson gson = new Gson();

    /**
     * Uploads the PDF file to the backend for analysis.
     *
     * @param file       The PDF file.
     * @param targetRole The optional target role.
     * @return The parsed AnalysisResult from the server.
     * @throws IOException If the request fails.
     */
    public static AnalysisResult analyzeResume(File file, String targetRole) throws IOException {
        MultipartBody.Builder builder = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", file.getName(),
                        RequestBody.create(file, MediaType.parse("application/pdf")));

        if (targetRole != null && !targetRole.trim().isEmpty()) {
            builder.addFormDataPart("targetRole", targetRole);
        }

        Request request = new Request.Builder()
                .url(BASE_URL + "/analyze")
                .post(builder.build())
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                throw new IOException("API Error: " + response.code() + " - " + errorBody);
            }
            if (response.body() == null) {
                throw new IOException("Empty response from server");
            }
            return gson.fromJson(response.body().string(), AnalysisResult.class);
        }
    }

    /**
     * Fetches the analysis history.
     *
     * @return List of past ResumeAnalysis records.
     * @throws IOException If the request fails.
     */
    public static List<ResumeAnalysis> getHistory() throws IOException {
        Request request = new Request.Builder()
                .url(BASE_URL + "/history")
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Failed to fetch history: " + response.code());
            }
            if (response.body() == null) {
                throw new IOException("Empty response from server");
            }
            ResumeAnalysis[] historyArray = gson.fromJson(response.body().string(), ResumeAnalysis[].class);
            return Arrays.asList(historyArray);
        }
    }

    /**
     * Requests a resume rewrite and returns the raw .docx bytes.
     *
     * @param resumeText   The resume text.
     * @param weaknesses   List of weaknesses.
     * @param instructions Optional free-text instructions from the user.
     * @return Docx file bytes.
     * @throws IOException If the request fails.
     */
    public static byte[] rewriteResume(String resumeText, List<String> weaknesses,
                                       String instructions, AnalysisResult analysisResult) throws IOException {
        com.resumeanalyzer.controller.ResumeController.RewriteRequest reqObj =
                new com.resumeanalyzer.controller.ResumeController.RewriteRequest();
        reqObj.setResumeText(resumeText);
        reqObj.setWeaknesses(weaknesses);
        reqObj.setInstructions(instructions);
        // Pass contact fields directly from the already-parsed AnalysisResult
        if (analysisResult != null) {
            reqObj.setCandidateName(analysisResult.getCandidateName());
            reqObj.setEmail(analysisResult.getEmail());
            reqObj.setPhone(analysisResult.getPhone());
            reqObj.setLocation(analysisResult.getLocation());
        }
        String json = gson.toJson(reqObj);

        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request request = new Request.Builder()
                .url(BASE_URL + "/rewrite")
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) throw new IOException("Rewrite failed: " + response.code());
            return response.body() != null ? response.body().bytes() : new byte[0];
        }
    }

    /**
     * Requests a cover letter and returns the raw .docx bytes.
     *
     * @param resumeText The resume text.
     * @param company    Company name.
     * @param jobTitle   Job title.
     * @return Docx file bytes.
     * @throws IOException If the request fails.
     */
    public static byte[] generateCoverLetter(String resumeText, String company, String jobTitle) throws IOException {
        com.resumeanalyzer.controller.ResumeController.CoverLetterRequest reqObj =
                new com.resumeanalyzer.controller.ResumeController.CoverLetterRequest();
        reqObj.setResumeText(resumeText);
        reqObj.setCompany(company);
        reqObj.setJobTitle(jobTitle);
        String json = gson.toJson(reqObj);

        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request request = new Request.Builder()
                .url(BASE_URL + "/coverletter")
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) throw new IOException("Cover letter failed: " + response.code());
            return response.body() != null ? response.body().bytes() : new byte[0];
        }
    }

    /**
     * Sends the user-supplied Groq API key to the backend to be persisted.
     *
     * @param key The Groq API key entered by the user.
     * @throws IOException If the request fails.
     */
    public static void updateApiKey(String key) throws IOException {
        String json = "{\"apiKey\": \"" + key.replace("\"", "\\\"") + "\"}";
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request request = new Request.Builder()
                .url(BASE_URL + "/config/api-key")
                .post(body)
                .build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                throw new IOException("Failed to save API key: " + response.code() + " - " + errorBody);
            }
        }
    }
}
