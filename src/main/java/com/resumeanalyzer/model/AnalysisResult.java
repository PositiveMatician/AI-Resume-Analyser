package com.resumeanalyzer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Plain Java class representing the expected JSON response from the Grok AI.
 */
public class AnalysisResult {

    @JsonProperty("candidate_name")
    @SerializedName("candidate_name")
    private String candidateName;

    @JsonProperty("email")
    @SerializedName("email")
    private String email;

    @JsonProperty("phone")
    @SerializedName("phone")
    private String phone;

    @JsonProperty("location")
    @SerializedName("location")
    private String location;

    @JsonProperty("ats_score")
    @SerializedName("ats_score")
    private Integer atsScore;

    private String resumeText;

    @JsonProperty("overall_rating")
    @SerializedName("overall_rating")
    private String overallRating;

    @SerializedName("summary")
    private String summary;

    @JsonProperty("detected_skills")
    @SerializedName("detected_skills")
    private List<String> detectedSkills;

    @JsonProperty("missing_keywords")
    @SerializedName("missing_keywords")
    private List<String> missingKeywords;

    @SerializedName("strengths")
    private List<String> strengths;

    @SerializedName("weaknesses")
    private List<String> weaknesses;

    @SerializedName("improvements")
    private List<String> improvements;

    @JsonProperty("job_matches")
    @SerializedName("job_matches")
    private List<JobMatch> jobMatches;

    @JsonProperty("section_scores")
    @SerializedName("section_scores")
    private SectionScores sectionScores;

    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Integer getAtsScore() {
        return atsScore;
    }

    public void setAtsScore(Integer atsScore) {
        this.atsScore = atsScore;
    }

    public String getOverallRating() {
        return overallRating;
    }

    public void setOverallRating(String overallRating) {
        this.overallRating = overallRating;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getDetectedSkills() {
        return detectedSkills;
    }

    public void setDetectedSkills(List<String> detectedSkills) {
        this.detectedSkills = detectedSkills;
    }

    public List<String> getMissingKeywords() {
        return missingKeywords;
    }

    public void setMissingKeywords(List<String> missingKeywords) {
        this.missingKeywords = missingKeywords;
    }

    public List<String> getStrengths() {
        return strengths;
    }

    public void setStrengths(List<String> strengths) {
        this.strengths = strengths;
    }

    public List<String> getWeaknesses() {
        return weaknesses;
    }

    public void setWeaknesses(List<String> weaknesses) {
        this.weaknesses = weaknesses;
    }

    public List<String> getImprovements() {
        return improvements;
    }

    public void setImprovements(List<String> improvements) {
        this.improvements = improvements;
    }

    public List<JobMatch> getJobMatches() {
        return jobMatches;
    }

    public void setJobMatches(List<JobMatch> jobMatches) {
        this.jobMatches = jobMatches;
    }

    public SectionScores getSectionScores() {
        return sectionScores;
    }

    public void setSectionScores(SectionScores sectionScores) {
        this.sectionScores = sectionScores;
    }

    public String getResumeText() {
        return resumeText;
    }

    public void setResumeText(String resumeText) {
        this.resumeText = resumeText;
    }

    /**
     * Nested class representing a potential job match.
     */
    public static class JobMatch {
        @JsonProperty("role")
        @SerializedName("role")
        private String role;

        @JsonProperty("match_percent")
        @SerializedName("match_percent")
        private Integer matchPercent;

        @JsonProperty("reason")
        @SerializedName("reason")
        private String reason;

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public Integer getMatchPercent() {
            return matchPercent;
        }

        public void setMatchPercent(Integer matchPercent) {
            this.matchPercent = matchPercent;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    /**
     * Nested class representing the scoring of different resume sections.
     */
    public static class SectionScores {
        @JsonProperty("summary_section")
        @SerializedName("summary_section")
        private Integer summarySection;

        @JsonProperty("experience")
        @SerializedName("experience")
        private Integer experience;

        @JsonProperty("skills")
        @SerializedName("skills")
        private Integer skills;

        @JsonProperty("education")
        @SerializedName("education")
        private Integer education;

        @JsonProperty("formatting")
        @SerializedName("formatting")
        private Integer formatting;

        public Integer getSummarySection() {
            return summarySection;
        }

        public void setSummarySection(Integer summarySection) {
            this.summarySection = summarySection;
        }

        public Integer getExperience() {
            return experience;
        }

        public void setExperience(Integer experience) {
            this.experience = experience;
        }

        public Integer getSkills() {
            return skills;
        }

        public void setSkills(Integer skills) {
            this.skills = skills;
        }

        public Integer getEducation() {
            return education;
        }

        public void setEducation(Integer education) {
            this.education = education;
        }

        public Integer getFormatting() {
            return formatting;
        }

        public void setFormatting(Integer formatting) {
            this.formatting = formatting;
        }
    }

    /**
     * Validates if the parsed AnalysisResult satisfies basic correctness criteria.
     * @return true if valid, false otherwise.
     */
    public boolean isValid() {
        return atsScore != null && atsScore >= 0 && atsScore <= 100 && overallRating != null && !overallRating.trim().isEmpty();
    }
}
