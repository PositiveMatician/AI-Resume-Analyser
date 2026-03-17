package com.resumeanalyzer.controller;

import com.resumeanalyzer.model.AnalysisResult;
import com.resumeanalyzer.model.ResumeAnalysis;
import com.resumeanalyzer.service.DocxGeneratorService;
import com.resumeanalyzer.service.ResumeAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private static final MediaType DOCX_MEDIA_TYPE =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final ResumeAnalysisService resumeAnalysisService;
    private final DocxGeneratorService docxGeneratorService;

    @Autowired
    public ResumeController(ResumeAnalysisService resumeAnalysisService,
                            DocxGeneratorService docxGeneratorService) {
        this.resumeAnalysisService = resumeAnalysisService;
        this.docxGeneratorService = docxGeneratorService;
    }

    // ── Endpoints ─────────────────────────────────────────────────────────────

    @PostMapping("/analyze")
    public ResponseEntity<?> analyze(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "targetRole", required = false) String targetRole) {
        try {
            AnalysisResult result = resumeAnalysisService.analyze(file, targetRole);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    @PostMapping("/rewrite")
    public ResponseEntity<?> rewrite(@RequestBody RewriteRequest request) {
        try {
            String rewrittenText = resumeAnalysisService.rewriteResume(
                    request.getResumeText(), request.getWeaknesses(), request.getInstructions());

            DocxGeneratorService.ContactHeader contact = new DocxGeneratorService.ContactHeader(
                    request.getCandidateName(),
                    request.getEmail(),
                    request.getPhone(),
                    request.getLocation()
            );

            byte[] docxBytes = docxGeneratorService.buildResumeDocx(contact, rewrittenText);

            String safeName = (request.getCandidateName() != null && !request.getCandidateName().isBlank())
                    ? request.getCandidateName().replaceAll("[^a-zA-Z0-9_\\-]", "_") : "resume";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(DOCX_MEDIA_TYPE);
            headers.setContentDispositionFormData("attachment", safeName + "_rewritten.docx");
            return new ResponseEntity<>(docxBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Rewrite failed: " + e.getMessage());
        }
    }

    @PostMapping("/coverletter")
    public ResponseEntity<?> coverletter(@RequestBody CoverLetterRequest request) {
        try {
            String coverLetter = resumeAnalysisService.generateCoverLetter(
                    request.getResumeText(), request.getCompany(), request.getJobTitle());

            String docTitle = "Cover Letter"
                    + (request.getCompany() != null && !request.getCompany().isBlank()
                    ? " \u2014 " + request.getCompany() : "");
            byte[] docxBytes = docxGeneratorService.buildCoverLetterDocx(docTitle, coverLetter);

            String safeCompany = (request.getCompany() != null)
                    ? request.getCompany().replaceAll("[^a-zA-Z0-9_\\-]", "_") : "company";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(DOCX_MEDIA_TYPE);
            headers.setContentDispositionFormData("attachment", "cover_letter_" + safeCompany + ".docx");
            return new ResponseEntity<>(docxBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Cover letter generation failed: " + e.getMessage());
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> getHistory() {
        try {
            List<ResumeAnalysis> history = resumeAnalysisService.getHistory();
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<?> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity.badRequest().body("{\"error\": \"" + ex.getMessage() + "\"}");
    }

    @PostMapping("/config/api-key")
    public ResponseEntity<?> saveApiKey(@RequestBody ApiKeyRequest request) {
        try {
            if (request.getApiKey() == null || request.getApiKey().isBlank()) {
                return ResponseEntity.badRequest().body("{\"error\": \"API key cannot be empty.\"}");
            }
            resumeAnalysisService.saveApiKey(request.getApiKey());
            return ResponseEntity.ok("{\"status\": \"API key saved successfully.\"}");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"error\": \"Failed to save API key: " + e.getMessage() + "\"}");
        }
    }

    // ── DTOs ──────────────────────────────────────────────────────────────────

    public static class RewriteRequest {
        private String resumeText;
        private List<String> weaknesses;
        private String instructions;
        private String candidateName;
        private String email;
        private String phone;
        private String location;

        public String getResumeText()             { return resumeText; }
        public void setResumeText(String v)        { resumeText = v; }
        public List<String> getWeaknesses()        { return weaknesses; }
        public void setWeaknesses(List<String> v)  { weaknesses = v; }
        public String getInstructions()            { return instructions; }
        public void setInstructions(String v)      { instructions = v; }
        public String getCandidateName()           { return candidateName; }
        public void setCandidateName(String v)     { candidateName = v; }
        public String getEmail()                   { return email; }
        public void setEmail(String v)             { email = v; }
        public String getPhone()                   { return phone; }
        public void setPhone(String v)             { phone = v; }
        public String getLocation()                { return location; }
        public void setLocation(String v)          { location = v; }
    }

    public static class CoverLetterRequest {
        private String resumeText;
        private String company;
        private String jobTitle;

        public String getResumeText()        { return resumeText; }
        public void setResumeText(String v)  { resumeText = v; }
        public String getCompany()           { return company; }
        public void setCompany(String v)     { company = v; }
        public String getJobTitle()          { return jobTitle; }
        public void setJobTitle(String v)    { jobTitle = v; }
    }

    public static class ApiKeyRequest {
        private String apiKey;

        public String getApiKey()         { return apiKey; }
        public void setApiKey(String v)   { apiKey = v; }
    }
}