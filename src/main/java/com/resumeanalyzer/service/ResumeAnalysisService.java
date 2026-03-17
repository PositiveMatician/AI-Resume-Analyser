package com.resumeanalyzer.service;

import com.google.gson.Gson;
import com.resumeanalyzer.model.AnalysisResult;
import com.resumeanalyzer.model.ResumeAnalysis;
import com.resumeanalyzer.util.FileValidationUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Main orchestration service for the resume analysis pipeline.
 * Coordinates pdf parsing, prompt building, API calls, and file storage.
 */
@Service
public class ResumeAnalysisService {

    private final PDFParserService pdfParserService;
    private final PromptBuilderService promptBuilderService;
    private final GrokApiService grokApiService;
    private final FileStorageService fileStorageService;
    private final Gson gson;

    @Autowired
    public ResumeAnalysisService(PDFParserService pdfParserService,
                                 PromptBuilderService promptBuilderService,
                                 GrokApiService grokApiService,
                                 FileStorageService fileStorageService) {
        this.pdfParserService = pdfParserService;
        this.promptBuilderService = promptBuilderService;
        this.grokApiService = grokApiService;
        this.fileStorageService = fileStorageService;
        this.gson = new Gson();
    }

    /**
     * Persists the Groq API key so it survives application restarts.
     *
     * @param apiKey The API key entered by the user.
     * @throws java.io.IOException If saving fails.
     */
    public void saveApiKey(String apiKey) {
        try {
            fileStorageService.saveApiKey(apiKey);
        } catch (Exception e) {
            throw new RuntimeException("Failed to save API key: " + e.getMessage(), e);
        }
    }

    /**
     * Evaluates the given resume file by connecting to the AI and saving the results.
     *
     * @param file       The PDF file to analyze.
     * @param targetRole The optional target job role.
     * @return The parsed structured analysis from the AI.
     */
    public AnalysisResult analyze(MultipartFile file, String targetRole) {
        try {
            // Step 1: validate file
            if (!FileValidationUtil.isPdf(file)) {
                throw new RuntimeException("Invalid file type. Only PDFs are allowed.");
            }

            // Step 2: extract text
            String text = pdfParserService.extractText(file);

            // Step 3: build prompt
            String prompt = promptBuilderService.buildAnalysisPrompt(text, targetRole);

            // Step 4: call Grok
            String jsonResponse = grokApiService.callGrok(prompt);

            // Step 5: parse JSON
            AnalysisResult result = gson.fromJson(jsonResponse, AnalysisResult.class);

            // Step 6: validate result
            if (result == null || !result.isValid()) {
                throw new RuntimeException("AI returned invalid or incomplete data.");
            }
            
            result.setResumeText(text);

            // Step 7: build ResumeAnalysis mapping
            ResumeAnalysis analysis = new ResumeAnalysis();
            analysis.setId(UUID.randomUUID().toString());
            analysis.setFileName(file.getOriginalFilename());
            analysis.setTargetRole(targetRole);
            analysis.setSessionId(UUID.randomUUID().toString()); // Assuming random for now
            analysis.setResult(result);
            analysis.setCreatedAt(LocalDateTime.now().toString());
            analysis.setStatus("COMPLETED");

            // Step 8: save to file
            fileStorageService.save(analysis);

            // Step 9: return result
            return result;

        } catch (Exception e) {
            // Document the failure
            try {
                ResumeAnalysis failedAnalysis = new ResumeAnalysis();
                failedAnalysis.setId(UUID.randomUUID().toString());
                failedAnalysis.setFileName(file != null ? file.getOriginalFilename() : "unknown");
                failedAnalysis.setTargetRole(targetRole);
                failedAnalysis.setCreatedAt(LocalDateTime.now().toString());
                failedAnalysis.setStatus("FAILED");
                
                fileStorageService.save(failedAnalysis);
            } catch (Exception saveEx) {
                System.err.println("Could not save FAILED state: " + saveEx.getMessage());
            }
            
            throw new RuntimeException("Analysis failed: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieves the recent history of analysis sessions.
     *
     * @return List of recent analyses.
     */
    public List<ResumeAnalysis> getHistory() {
        try {
            return fileStorageService.findRecent(20);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch history: " + e.getMessage(), e);
        }
    }

    /**
     * Rewrites sections of the resume to address identified weaknesses,
     * optionally guided by extra user instructions (e.g. target job description).
     *
     * @param resumeText   The original resume text.
     * @param weaknesses   List of weaknesses to address.
     * @param instructions Optional free-text instructions from the user.
     * @return Raw markdown rewritten resume from AI.
     */
    public String rewriteResume(String resumeText, List<String> weaknesses, String instructions) {
        try {
            String prompt = promptBuilderService.buildRewritePrompt(resumeText, weaknesses, instructions);
            return grokApiService.callGrok(prompt, "You are an expert resume writer. Respond in markdown using exactly the format specified.");
        } catch (Exception e) {
            throw new RuntimeException("Resume rewriting failed: " + e.getMessage(), e);
        }
    }

    /**
     * Generates a tailored cover letter for a specific job.
     *
     * @param resumeText The resume text.
     * @param company    Target company name.
     * @param jobTitle   Target job title.
     * @return Raw text cover letter from AI.
     */
    public String generateCoverLetter(String resumeText, String company, String jobTitle) {
        try {
            String prompt = promptBuilderService.buildCoverLetterPrompt(resumeText, company, jobTitle);
            return grokApiService.callGrok(prompt, "You are a professional career coach. Respond with a formal, plain text cover letter only. No markdown, no extra text.");
        } catch (Exception e) {
            throw new RuntimeException("Cover letter generation failed: " + e.getMessage(), e);
        }
    }
}
