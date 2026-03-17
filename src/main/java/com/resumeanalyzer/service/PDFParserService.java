package com.resumeanalyzer.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Service responsible for extracting text from uploaded PDF resumes.
 * Uses Apache PDFBox 3.x for text extraction.
 */
@Service
public class PDFParserService {

    /**
     * Extracts text from a PDF file.
     *
     * @param file the uploaded PDF file
     * @return the extracted text
     * @throws IOException      if there is an error reading the file
     * @throws RuntimeException if the file is invalid or no text could be extracted
     */
    public String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("File is empty or null");
        }
        
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new RuntimeException("Only PDF files are allowed");
        }

        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String extractedText = stripper.getText(document);

            if (extractedText == null || extractedText.trim().isEmpty()) {
                throw new RuntimeException("Could not extract text. Please upload a searchable PDF, not a scanned image.");
            }

            // Strip excessive whitespace
            return extractedText.trim().replaceAll("\\s+", " ");
        }
    }
}
