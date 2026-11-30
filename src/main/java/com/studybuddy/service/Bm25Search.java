package com.studybuddy.service;

import com.studybuddy.model.Chunk;
import com.studybuddy.model.SearchHit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In-memory BM25 ranking over a list of chunks.
 * BM25 scores a chunk higher when it contains rare query words often,
 * while normalising for chunk length.
 */
public class Bm25Search {

    private static final double K1 = 1.5;
    private static final double B = 0.75;
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "a", "an", "and", "or", "of", "to", "in", "is", "are", "was", "were", "it",
            "this", "that", "for", "on", "with", "as", "by", "be", "what", "how", "why",
            "which", "do", "does", "at", "from");

    private final List<Chunk> chunks;
    private final List<Map<String, Integer>> termFreqs = new ArrayList<>();
    private final int[] lengths;
    private final Map<String, Integer> docFreq = new HashMap<>();
    private final double avgLength;

    public Bm25Search(List<Chunk> chunks) {
        this.chunks = chunks;
        this.lengths = new int[chunks.size()];
        long total = 0;
        for (int i = 0; i < chunks.size(); i++) {
            List<String> tokens = tokenize(chunks.get(i).text());
            Map<String, Integer> tf = new HashMap<>();
            for (String t : tokens) tf.merge(t, 1, Integer::sum);
            termFreqs.add(tf);
            lengths[i] = tokens.size();
            total += tokens.size();
            for (String t : tf.keySet()) docFreq.merge(t, 1, Integer::sum);
        }
        this.avgLength = chunks.isEmpty() ? 1 : Math.max(1, (double) total / chunks.size());
    }

    /** Lower-cases, splits on non-letters/digits and drops stop words and 1-char tokens. */
    static List<String> tokenize(String text) {
        List<String> out = new ArrayList<>();
        for (String w : text.toLowerCase().split("[^\\p{L}\\p{N}]+")) {
            if (w.length() > 1 && !STOP_WORDS.contains(w)) out.add(w);
        }
        return out;
    }

    /** @return the {@code k} best matching chunks, best first; empty if nothing matches */
    public List<SearchHit> search(String query, int k) {
        Set<String> terms = new LinkedHashSet<>(tokenize(query));
        int n = chunks.size();
        List<SearchHit> hits = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double score = 0;
            for (String term : terms) {
                Integer f = termFreqs.get(i).get(term);
                if (f == null) continue;
                int d = docFreq.get(term);
                double idf = Math.log(1 + (n - d + 0.5) / (d + 0.5));
                double norm = f + K1 * (1 - B + B * lengths[i] / avgLength);
                score += idf * f * (K1 + 1) / norm;
            }
            if (score > 0) hits.add(new SearchHit(chunks.get(i), score));
        }
        hits.sort(Comparator.comparingDouble(SearchHit::score).reversed());
        return hits.subList(0, Math.min(k, hits.size()));
    }
}
