package com.studybuddy.service;

import com.studybuddy.model.Chunk;

import java.util.ArrayList;
import java.util.List;

/** Splits page text into overlapping chunks so search results stay focused. */
public final class Chunker {

    public static final int CHUNK_SIZE = 800;
    public static final int STEP = 650; // CHUNK_SIZE - STEP = 150 characters of overlap

    private Chunker() { }

    /**
     * @param text   raw page text (whitespace is collapsed)
     * @param source file name shown in citations
     * @param page   page number shown in citations
     * @return chunks of at most {@value #CHUNK_SIZE} characters; empty for blank text
     */
    public static List<Chunk> chunk(String text, String source, int page) {
        List<Chunk> out = new ArrayList<>();
        if (text == null) return out;
        String clean = text.replaceAll("\\s+", " ").trim();
        for (int start = 0; start < clean.length(); start += STEP) {
            int end = Math.min(clean.length(), start + CHUNK_SIZE);
            String piece = clean.substring(start, end).trim();
            if (!piece.isEmpty()) out.add(new Chunk(0, 0, source, page, piece));
            if (end == clean.length()) break;
        }
        return out;
    }
}
