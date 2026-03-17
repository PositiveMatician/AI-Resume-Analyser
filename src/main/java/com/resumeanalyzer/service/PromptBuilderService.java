package com.resumeanalyzer.service;

import org.springframework.stereotype.Service;
import java.util.List;

/**
 * Service responsible for building the exact prompt strings sent to the Grok API.
 * Ensures the prompt includes instructions for returning ONLY a specific JSON schema.
 */
@Service
public class PromptBuilderService {

    private static final String JSON_SCHEMA_EXAMPLE = """
            {
              "candidate_name": "John Smith",
              "email": "john@example.com",
              "phone": "+1 555 123 4567",
              "location": "San Francisco, CA",
              "ats_score": 85,
              "overall_rating": "Good",
              "summary": "Strong background with some missing optimization keywords.",
              "detected_skills": ["Java", "Spring Boot", "REST API"],
              "missing_keywords": ["Docker", "Kubernetes", "AWS"],
              "strengths": ["Clear work history", "Good academic standing"],
              "weaknesses": ["Lacks quantified achievements", "Formatting is inconsistent"],
              "improvements": ["Add metrics to bullet points", "Standardize date formats"],
              "job_matches": [{"role":"Backend Engineer", "match_percent": 85, "reason":"Matches Java/Spring stack"}],
              "section_scores": {
                "summary_section": 8,
                "experience": 7,
                "skills": 9,
                "education": 10,
                "formatting": 6
              }
            }
            """;

    /**
     * Builds the analysis prompt containing the resume text and the expected JSON response schema.
     *
     * @param resumeText The parsed text from the PDF.
     * @param targetRole The optional target job role.
     * @return The complete constructed prompt.
     */
    public String buildAnalysisPrompt(String resumeText, String targetRole) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Please analyze the following resume.\n\n");
        
        if (targetRole != null && !targetRole.trim().isEmpty()) {
            prompt.append("Target Role: ").append(targetRole).append("\n\n");
        }

        prompt.append("Respond ONLY in valid JSON matching this exact structure/schema. DO NOT include any plain text explanations before or after the JSON:\n");
        prompt.append(JSON_SCHEMA_EXAMPLE).append("\n\n");

        prompt.append("=== RESUME TEXT ===\n");
        prompt.append(resumeText).append("\n");
        prompt.append("===================\n");

        return prompt.toString();
    }

    /**
     * Builds a prompt asking Grok to rewrite weak sections based on identified weaknesses.
     *
     * @param resumeText The original resume text.
     * @param weaknesses A list of identified weaknesses.
     * @return The constructed rewriting prompt.
     */
    public String buildRewritePrompt(String resumeText, List<String> weaknesses, String instructions) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Please rewrite the following resume based on the identified weaknesses.\n");
        prompt.append("Use strong action verbs and quantified achievements where possible.\n\n");

        // User instructions take priority — include them prominently
        if (instructions != null && !instructions.trim().isEmpty()) {
            prompt.append("=== SPECIAL INSTRUCTIONS FROM THE CANDIDATE ===\n");
            prompt.append(instructions.trim()).append("\n");
            prompt.append("================================================\n\n");
        }

        prompt.append("FORMAT RULES — follow exactly:\n");
        prompt.append("- Do NOT include the candidate's name, phone, email, or any contact details — those are added separately\n");
        prompt.append("- Do NOT include a title line such as 'Rewritten Resume', 'Rewritten Sections:', or any preamble\n");
        prompt.append("- Start directly with the first section heading\n");
        prompt.append("- Use ### for top-level section headings (e.g. ### Experience)\n");
        prompt.append("- Use #### for sub-section headings (e.g. #### Job Title - Company)\n");
        prompt.append("- Use * for top-level bullet points\n");
        prompt.append("- Use + for indented sub-bullet points under a top-level bullet\n");
        prompt.append("- Use **text** for bold inline text only\n");
        prompt.append("- Do NOT use any other markdown syntax\n\n");

        prompt.append("Identified Weaknesses:\n");
        if (weaknesses != null && !weaknesses.isEmpty()) {
            for (String w : weaknesses) {
                prompt.append("- ").append(w).append("\n");
            }
        } else {
            prompt.append("- Improve overall clarity, impact, and keyword optimization.\n");
        }
        prompt.append("\n");

        prompt.append("=== ORIGINAL RESUME TEXT ===\n");
        prompt.append(resumeText).append("\n");
        prompt.append("============================\n\n");

        prompt.append("Rewrite all sections. Respond in markdown using the format rules above.");
        return prompt.toString();
    }

    /**
     * Builds a prompt asking Grok to generate a cover letter based on the resume and target job.
     *
     * @param resumeText The parsed resume text.
     * @param company    The target company name.
     * @param jobTitle   The target job title.
     * @return The constructed cover letter prompt.
     */
    public String buildCoverLetterPrompt(String resumeText, String company, String jobTitle) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Please write a professional, 3-paragraph cover letter using the following resume content.\n");
        prompt.append("The cover letter should be under 300 words.\n\n");

        prompt.append("Target Company: ").append(company).append("\n");
        prompt.append("Target Job Title: ").append(jobTitle).append("\n\n");

        prompt.append("=== RESUME TEXT ===\n");
        prompt.append(resumeText).append("\n");
        prompt.append("===================\n\n");

        prompt.append("Respond with the plain text cover letter only.");
        return prompt.toString();
    }
}
