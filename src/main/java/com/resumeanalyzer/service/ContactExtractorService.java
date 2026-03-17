package com.resumeanalyzer.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Extracts a candidate's name and contact detail lines from the raw top section
 * of a parsed resume PDF.
 *
 * Strategy: collect ALL non-empty lines from the very top of the resume until
 * the first line that looks like a real section heading (EDUCATION, EXPERIENCE,
 * etc.), capped at 8 header lines.  The first line is the candidate name;
 * everything else in that header block is contact/detail text.
 *
 * This is more robust than pattern-only matching because resumes format contact
 * info in wildly different ways (pipe-separated, comma-separated, one item per
 * line, mixed into a single line, etc.).
 */
@Service
public class ContactExtractorService {

    // These patterns are still used to PREFER lines as contact lines when
    // we have more candidates than we want, but we no longer require a match.
    private static final Pattern EMAIL   = Pattern.compile("[\\w.+\\-]+@[\\w.\\-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE   = Pattern.compile("\\+?\\d[\\d\\s()\\-]{6,}\\d");
    private static final Pattern URL     = Pattern.compile(
            "(https?://|www\\.|linkedin\\.com|github\\.com)[^\\s]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern CITY_ST = Pattern.compile(
            "\\b[A-Z][a-zA-Z]+,\\s*[A-Z][a-zA-Z]{1,20}\\b");

    // Known section-heading keywords — stop collecting header lines when one appears
    private static final List<String> SECTION_KEYWORDS = List.of(
            "EDUCATION", "EXPERIENCE", "SKILLS", "OBJECTIVE", "SUMMARY",
            "PROJECTS", "WORK", "EMPLOYMENT", "TECHNICAL", "CERTIF",
            "HOBBIES", "INTERESTS", "AWARDS", "ACHIEVEMENTS", "PUBLICATIONS",
            "LANGUAGES", "VOLUNTEER", "REFERENCES"
    );

    public record ContactInfo(String name, List<String> contactLines) {}

    /**
     * Returns a {@link ContactInfo} extracted from the top of the resume text.
     *
     * @param resumeText Full PDF-parsed resume text.
     * @return ContactInfo with the candidate name and 0-4 contact detail lines.
     */
    public ContactInfo extract(String resumeText) {
        if (resumeText == null || resumeText.isBlank()) {
            return new ContactInfo("", List.of());
        }

        String[] lines = resumeText.split("\n", -1);
        String name = "";
        List<String> contactLines = new ArrayList<>();
        int nonEmptyCount = 0;

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) continue;

            nonEmptyCount++;

            // First non-empty line → candidate name
            if (nonEmptyCount == 1) {
                if (line.length() <= 70 && !isSectionHeading(line)) {
                    name = line;
                }
                continue;
            }

            // Stop when we hit a section heading
            if (isSectionHeading(line)) break;

            // Stop after collecting 8 non-empty header lines total (name + 7 detail lines)
            if (nonEmptyCount > 8) break;

            // Accept any line in the header block as a contact detail line,
            // but skip lines that are too long to be contact info (likely a summary paragraph)
            if (line.length() <= 150) {
                contactLines.add(line);
            }
        }

        // If we collected many lines, prefer those that actually contain contact patterns
        // so the header doesn't become a wall of text
        if (contactLines.size() > 3) {
            List<String> preferred = new ArrayList<>();
            List<String> fallback  = new ArrayList<>();
            for (String cl : contactLines) {
                if (EMAIL.matcher(cl).find() || PHONE.matcher(cl).find()
                        || URL.matcher(cl).find() || CITY_ST.matcher(cl).find()) {
                    preferred.add(cl);
                } else {
                    fallback.add(cl);
                }
            }
            // Use pattern-matched lines first; pad with fallback if needed, cap at 4
            List<String> merged = new ArrayList<>(preferred);
            for (String fb : fallback) {
                if (merged.size() >= 4) break;
                merged.add(fb);
            }
            contactLines = merged.isEmpty() ? contactLines.subList(0, Math.min(3, contactLines.size())) : merged;
        }

        return new ContactInfo(name, contactLines);
    }

    private boolean isSectionHeading(String line) {
        if (line.startsWith("###") || line.startsWith("---") || line.startsWith("===")) return true;
        String upper = line.toUpperCase();
        for (String kw : SECTION_KEYWORDS) {
            if (upper.startsWith(kw)) return true;
        }
        return false;
    }
}
