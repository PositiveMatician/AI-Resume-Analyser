package com.resumeanalyzer.util;

import org.springframework.web.multipart.MultipartFile;

/**
 * Utility class for validating file types and sizes.
 */
public class FileValidationUtil {

    /**
     * Checks if the uploaded file is a PDF.
     *
     * @param file the uploaded file
     * @return true if the file is a PDF, false otherwise
     */
    public static boolean isPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }
        String filename = file.getOriginalFilename();
        return filename != null && filename.toLowerCase().endsWith(".pdf");
    }

    /**
     * Checks if the uploaded file size is under the specified limit.
     *
     * @param file     the uploaded file
     * @param maxBytes the maximum allowed size in bytes
     * @return true if the file size is within the limit, false otherwise
     */
    public static boolean isUnderSizeLimit(MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            return true; // Technically size 0 is under limit
        }
        return file.getSize() <= maxBytes;
    }
}
