package com.studybuddy.service;

import com.studybuddy.model.PageText;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns uploaded files into per-page text. Supports .pdf, .txt and .md. */
public final class TextExtractor {

    private static final int PSEUDO_PAGE_SIZE = 3000; // plain text has no pages, so we make some

    private TextExtractor() { }

    /** @throws IllegalArgumentException for unsupported file types */
    public static List<PageText> extract(String fileName, InputStream in) throws IOException {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) return fromPdf(in);
        if (lower.endsWith(".txt") || lower.endsWith(".md")) {
            return fromText(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        throw new IllegalArgumentException("Unsupported file type: " + fileName + " (use PDF, TXT or MD)");
    }

    /** Splits plain text into pseudo-pages of {@value #PSEUDO_PAGE_SIZE} characters. */
    public static List<PageText> fromText(String text) {
        List<PageText> pages = new ArrayList<>();
        for (int i = 0, page = 1; i < text.length(); i += PSEUDO_PAGE_SIZE, page++) {
            pages.add(new PageText(page, text.substring(i, Math.min(text.length(), i + PSEUDO_PAGE_SIZE))));
        }
        return pages;
    }

    private static List<PageText> fromPdf(InputStream in) throws IOException {
        List<PageText> pages = new ArrayList<>();
        try (PDDocument doc = PDDocument.load(in)) {
            PDFTextStripper stripper = new PDFTextStripper();
            for (int p = 1; p <= doc.getNumberOfPages(); p++) {
                stripper.setStartPage(p);
                stripper.setEndPage(p);
                pages.add(new PageText(p, stripper.getText(doc)));
            }
        }
        return pages;
    }
}
