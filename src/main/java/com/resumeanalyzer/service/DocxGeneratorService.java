package com.resumeanalyzer.service;

import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts markdown-formatted AI output into a properly structured .docx
 * using Apache POI.
 *
 * Handles the following markdown that Grok/Llama typically returns:
 *   ### Section       → Heading 1  (blue, bold, uppercase, bottom border)
 *   #### Sub-section  → Heading 2  (dark blue, bold)
 *   * **Label**, text → top-level bullet with inline bold
 *   + sub item text   → indented sub-bullet (en-dash)
 *   **bold** inline   → bold run within any paragraph
 *   Note: …           → italic footer note (grey, small)
 *   blank line        → paragraph spacer
 */
@Service
public class DocxGeneratorService {

    private static final int    MARGIN_TWIPS   = 1080;    // 0.75 inch
    private static final String HEADING_COLOR  = "1F3864";
    private static final String HEADING2_COLOR = "2F5496";
    private static final String RULE_COLOR     = "4472C4";
    private static final String FONT           = "Calibri";

    private static final Pattern BOLD_PATTERN = Pattern.compile("\\*\\*(.+?)\\*\\*");

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /** Carries the candidate's contact details extracted from the AnalysisResult JSON. */
    public record ContactHeader(String name, String email, String phone, String location) {}

    /** Builds a resume .docx from markdown-formatted AI text. */
    public byte[] buildResumeDocx(ContactHeader contact, String bodyText) throws IOException {
        try (XWPFDocument doc = new XWPFDocument()) {
            applyMargins(doc);
            BigInteger[] numIds = createTwoLevelBulletNumbering(doc);
            addContactHeader(doc, contact);

            for (String raw : bodyText.split("\n", -1)) {
                renderLine(doc, raw.stripTrailing(), numIds);
            }
            return toBytes(doc);
        }
    }

    /** Builds a cover letter .docx from plain / lightly-markdown text. */
    public byte[] buildCoverLetterDocx(String title, String bodyText) throws IOException {
        try (XWPFDocument doc = new XWPFDocument()) {
            applyMargins(doc);

            XWPFParagraph titlePara = doc.createParagraph();
            titlePara.setAlignment(ParagraphAlignment.CENTER);
            setSpacing(titlePara, 0, 240);
            XWPFRun tr = titlePara.createRun();
            tr.setText(title);
            tr.setBold(true);
            tr.setFontSize(16);
            tr.setFontFamily(FONT);
            tr.setColor(HEADING_COLOR);
            addHorizontalRule(titlePara);

            for (String block : bodyText.split("\n\n+", -1)) {
                String trimmed = block.trim();
                if (trimmed.isEmpty()) { addSpacer(doc); continue; }
                for (String innerLine : trimmed.split("\n", -1)) {
                    XWPFParagraph para = doc.createParagraph();
                    setSpacing(para, 0, 120);
                    addInlineBoldRuns(para, innerLine.trim(), 11, false);
                }
            }
            return toBytes(doc);
        }
    }

    // -------------------------------------------------------------------------
    // Line renderer
    // -------------------------------------------------------------------------

    private void renderLine(XWPFDocument doc, String line, BigInteger[] numIds) {
        String t = line.trim();

        // Skip AI preamble lines like "**Rewritten Sections:**"
        if (t.matches("^\\*{1,2}Rewritten Sections?:?\\*{0,2}$")) return;

        if (t.isEmpty())              { addSpacer(doc); return; }
        if (t.startsWith("### "))     { addHeading1(doc, stripInlineMarkdown(t.substring(4).trim())); return; }
        if (t.startsWith("#### "))    { addHeading2(doc, stripInlineMarkdown(t.substring(5).trim())); return; }
        if (t.startsWith("* "))       { addBullet(doc, t.substring(2).trim(), numIds[0], 0); return; }
        if (t.startsWith("+ "))       { addBullet(doc, t.substring(2).trim(), numIds[1], 1); return; }
        if (t.startsWith("Note:"))    { addNote(doc, t); return; }

        // Default: normal paragraph with inline bold support
        XWPFParagraph para = doc.createParagraph();
        setSpacing(para, 0, 80);
        addInlineBoldRuns(para, t, 11, false);
    }

    // -------------------------------------------------------------------------
    // Structural elements
    // -------------------------------------------------------------------------

    private void addContactHeader(XWPFDocument doc, ContactHeader contact) {
        String name = (contact != null && contact.name() != null && !contact.name().isBlank())
                ? contact.name() : "Resume";

        XWPFParagraph namePara = doc.createParagraph();
        namePara.setAlignment(ParagraphAlignment.CENTER);
        setSpacing(namePara, 0, 40);
        XWPFRun nameRun = namePara.createRun();
        nameRun.setText(name);
        nameRun.setBold(true);
        nameRun.setFontSize(22);
        nameRun.setFontFamily(FONT);
        nameRun.setColor(HEADING_COLOR);

        // Build contact line from individual fields — no regex guessing needed
        if (contact != null) {
            List<String> parts = new ArrayList<>();
            if (contact.phone()    != null && !contact.phone().isBlank())    parts.add(contact.phone().trim());
            if (contact.email()    != null && !contact.email().isBlank())    parts.add(contact.email().trim());
            if (contact.location() != null && !contact.location().isBlank()) parts.add(contact.location().trim());

            if (!parts.isEmpty()) {
                String combined = String.join("  \u2022  ", parts);
                XWPFParagraph contactPara = doc.createParagraph();
                contactPara.setAlignment(ParagraphAlignment.CENTER);
                setSpacing(contactPara, 0, 80);
                XWPFRun contactRun = contactPara.createRun();
                contactRun.setText(combined);
                contactRun.setFontSize(9);
                contactRun.setFontFamily(FONT);
                contactRun.setColor("444444");
            }
        }

        XWPFParagraph rulePara = doc.createParagraph();
        setSpacing(rulePara, 0, 120);
        addHorizontalRule(rulePara);
    }

    private void addHeading1(XWPFDocument doc, String text) {
        XWPFParagraph para = doc.createParagraph();
        setSpacing(para, 200, 60);

        // Bottom border as section divider
        CTPPr pPr = getOrCreatePPr(para);
        CTPBdr pBdr = pPr.isSetPBdr() ? pPr.getPBdr() : pPr.addNewPBdr();
        CTBorder b = pBdr.addNewBottom();
        b.setVal(STBorder.SINGLE);
        b.setSz(BigInteger.valueOf(4));
        b.setColor(RULE_COLOR);
        b.setSpace(BigInteger.valueOf(1));

        XWPFRun run = para.createRun();
        run.setText(text.toUpperCase());
        run.setBold(true);
        run.setFontSize(12);
        run.setFontFamily(FONT);
        run.setColor(HEADING_COLOR);
        run.setCharacterSpacing(40);
    }

    private void addHeading2(XWPFDocument doc, String text) {
        XWPFParagraph para = doc.createParagraph();
        setSpacing(para, 140, 40);
        XWPFRun run = para.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(11);
        run.setFontFamily(FONT);
        run.setColor(HEADING2_COLOR);
    }

    private void addBullet(XWPFDocument doc, String content, BigInteger numId, int level) {
        XWPFParagraph para = doc.createParagraph();
        setSpacing(para, 0, 60);

        CTPPr pPr = getOrCreatePPr(para);
        CTNumPr numPr = pPr.isSetNumPr() ? pPr.getNumPr() : pPr.addNewNumPr();
        CTDecimalNumber ilvlEl = numPr.isSetIlvl() ? numPr.getIlvl() : numPr.addNewIlvl();
        ilvlEl.setVal(BigInteger.valueOf(level));
        CTDecimalNumber numIdEl = numPr.isSetNumId() ? numPr.getNumId() : numPr.addNewNumId();
        numIdEl.setVal(numId);

        addInlineBoldRuns(para, content, 10, false);
    }

    private void addNote(XWPFDocument doc, String text) {
        XWPFParagraph para = doc.createParagraph();
        setSpacing(para, 120, 0);
        XWPFRun run = para.createRun();
        run.setText(text);
        run.setItalic(true);
        run.setFontSize(9);
        run.setColor("888888");
        run.setFontFamily(FONT);
    }

    private void addSpacer(XWPFDocument doc) {
        XWPFParagraph p = doc.createParagraph();
        setSpacing(p, 0, 0);
    }

    // -------------------------------------------------------------------------
    // Inline bold parser
    // -------------------------------------------------------------------------

    /** Appends alternating normal / bold XWPFRuns for **bold** spans. */
    private void addInlineBoldRuns(XWPFParagraph para, String text, int fontSize, boolean baseItalic) {
        for (Segment seg : parseInlineBold(text)) {
            XWPFRun run = para.createRun();
            run.setText(seg.text());
            run.setBold(seg.bold());
            run.setItalic(baseItalic);
            run.setFontSize(fontSize);
            run.setFontFamily(FONT);
        }
    }

    private List<Segment> parseInlineBold(String text) {
        List<Segment> result = new ArrayList<>();
        Matcher m = BOLD_PATTERN.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) result.add(new Segment(text.substring(last, m.start()), false));
            result.add(new Segment(m.group(1), true));
            last = m.end();
        }
        if (last < text.length()) result.add(new Segment(text.substring(last), false));
        if (result.isEmpty())     result.add(new Segment(text, false));
        return result;
    }

    /** Strips all markdown syntax (*, _, #) from a heading string. */
    private String stripInlineMarkdown(String text) {
        return text.replaceAll("\\*{1,2}([^*]+)\\*{1,2}", "$1")
                   .replaceAll("[_]{1,2}([^_]+)[_]{1,2}", "$1")
                   .trim();
    }

    // -------------------------------------------------------------------------
    // POI helpers
    // -------------------------------------------------------------------------

    private void addHorizontalRule(XWPFParagraph para) {
        CTPPr pPr = getOrCreatePPr(para);
        CTPBdr pBdr = pPr.isSetPBdr() ? pPr.getPBdr() : pPr.addNewPBdr();
        CTBorder b = pBdr.isSetBottom() ? pBdr.getBottom() : pBdr.addNewBottom();
        b.setVal(STBorder.SINGLE);
        b.setSz(BigInteger.valueOf(6));
        b.setColor(RULE_COLOR);
        b.setSpace(BigInteger.valueOf(1));
    }

    private void setSpacing(XWPFParagraph para, int before, int after) {
        CTPPr pPr = getOrCreatePPr(para);
        CTSpacing sp = pPr.isSetSpacing() ? pPr.getSpacing() : pPr.addNewSpacing();
        sp.setBefore(BigInteger.valueOf(before));
        sp.setAfter(BigInteger.valueOf(after));
        sp.setLine(BigInteger.valueOf(276));          // 1.15× line spacing
        sp.setLineRule(STLineSpacingRule.AUTO);
    }

    private CTPPr getOrCreatePPr(XWPFParagraph para) {
        return para.getCTP().isSetPPr() ? para.getCTP().getPPr() : para.getCTP().addNewPPr();
    }

    private void applyMargins(XWPFDocument doc) {
        CTSectPr sectPr = doc.getDocument().getBody().isSetSectPr()
                ? doc.getDocument().getBody().getSectPr()
                : doc.getDocument().getBody().addNewSectPr();

        CTPageSz pgSz = sectPr.isSetPgSz() ? sectPr.getPgSz() : sectPr.addNewPgSz();
        pgSz.setW(BigInteger.valueOf(12240));
        pgSz.setH(BigInteger.valueOf(15840));

        CTPageMar pgMar = sectPr.isSetPgMar() ? sectPr.getPgMar() : sectPr.addNewPgMar();
        pgMar.setTop(BigInteger.valueOf(MARGIN_TWIPS));
        pgMar.setBottom(BigInteger.valueOf(MARGIN_TWIPS));
        pgMar.setLeft(BigInteger.valueOf(MARGIN_TWIPS));
        pgMar.setRight(BigInteger.valueOf(MARGIN_TWIPS));
    }

    /**
     * Creates one abstractNum with 2 levels and returns two numIds:
     *   [0] = level-0 (•  filled circle, left 360)
     *   [1] = level-1 (–  en-dash, left 720)
     */
    private BigInteger[] createTwoLevelBulletNumbering(XWPFDocument doc) {
        XWPFNumbering numbering = doc.createNumbering();

        CTAbstractNum ctAbs = CTAbstractNum.Factory.newInstance();
        ctAbs.setAbstractNumId(BigInteger.ZERO);

        CTLvl lvl0 = ctAbs.addNewLvl();
        lvl0.setIlvl(BigInteger.ZERO);
        lvl0.addNewStart().setVal(BigInteger.ONE);
        lvl0.addNewNumFmt().setVal(STNumberFormat.BULLET);
        lvl0.addNewLvlText().setVal("\u2022");
        CTInd i0 = lvl0.addNewPPr().addNewInd();
        i0.setLeft(BigInteger.valueOf(360));
        i0.setHanging(BigInteger.valueOf(360));

        CTLvl lvl1 = ctAbs.addNewLvl();
        lvl1.setIlvl(BigInteger.ONE);
        lvl1.addNewStart().setVal(BigInteger.ONE);
        lvl1.addNewNumFmt().setVal(STNumberFormat.BULLET);
        lvl1.addNewLvlText().setVal("\u2013");
        CTInd i1 = lvl1.addNewPPr().addNewInd();
        i1.setLeft(BigInteger.valueOf(720));
        i1.setHanging(BigInteger.valueOf(360));

        BigInteger absId = numbering.addAbstractNum(new XWPFAbstractNum(ctAbs));
        BigInteger numId0 = numbering.addNum(absId);
        BigInteger numId1 = numbering.addNum(absId);
        return new BigInteger[]{numId0, numId1};
    }

    private byte[] toBytes(XWPFDocument doc) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        doc.write(out);
        return out.toByteArray();
    }

    // -------------------------------------------------------------------------
    // Inner types
    // -------------------------------------------------------------------------

    private record Segment(String text, boolean bold) {}
}
