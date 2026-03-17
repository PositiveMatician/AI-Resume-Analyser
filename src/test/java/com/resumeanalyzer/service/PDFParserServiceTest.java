package com.resumeanalyzer.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class PDFParserServiceTest {

    private final PDFParserService pdfParserService = new PDFParserService();

    @Test
    void testExtractText_validPdf() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream contents = new PDPageContentStream(doc, page)) {
                contents.beginText();
                contents.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                contents.newLineAtOffset(100, 700);
                contents.showText("Hello World Resume Text");
                contents.endText();
            }
            doc.save(baos);
        }

        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", baos.toByteArray());
        String text = pdfParserService.extractText(file);
        assertNotNull(text);
        assertTrue(text.contains("Hello World Resume Text"));
    }

    @Test
    void testExtractText_emptyPdf() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            doc.addPage(new PDPage());
            doc.save(baos);
        }

        MockMultipartFile file = new MockMultipartFile("file", "empty.pdf", "application/pdf", baos.toByteArray());
        assertThrows(RuntimeException.class, () -> pdfParserService.extractText(file));
    }

    @Test
    void testExtractText_nullFile() {
        assertThrows(RuntimeException.class, () -> pdfParserService.extractText(null));
    }
}
