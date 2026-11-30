package com.studybuddy;

import static org.junit.jupiter.api.Assertions.*;

import com.studybuddy.model.Chunk;
import com.studybuddy.model.SearchHit;
import com.studybuddy.service.Bm25Search;
import java.util.List;
import org.junit.jupiter.api.Test;

class Bm25SearchTest {

    private static Chunk chunk(String text) {
        return new Chunk(0, 0, "notes.txt", 1, text);
    }

    private final Bm25Search search = new Bm25Search(List.of(
            chunk("Deadlock happens when processes wait for each other forever"),
            chunk("Paging splits memory into fixed size frames"),
            chunk("A semaphore is a synchronisation primitive")));

    @Test
    void mostRelevantChunkComesFirst() {
        List<SearchHit> hits = search.search("what is deadlock", 3);
        assertFalse(hits.isEmpty());
        assertTrue(hits.get(0).chunk().text().startsWith("Deadlock"));
    }

    @Test
    void unrelatedQueryReturnsNothing() {
        assertTrue(search.search("photosynthesis", 3).isEmpty());
    }

    @Test
    void resultCountIsLimitedByK() {
        assertEquals(1, search.search("memory semaphore deadlock", 1).size());
    }

    @Test
    void emptyIndexReturnsNothing() {
        assertTrue(new Bm25Search(List.of()).search("anything", 3).isEmpty());
    }
}
