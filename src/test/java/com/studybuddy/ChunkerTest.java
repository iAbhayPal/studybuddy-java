package com.studybuddy;

import static org.junit.jupiter.api.Assertions.*;

import com.studybuddy.model.Chunk;
import com.studybuddy.service.Chunker;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChunkerTest {

    @Test
    void blankTextProducesNoChunks() {
        assertTrue(Chunker.chunk("   \n\t ", "a.txt", 1).isEmpty());
        assertTrue(Chunker.chunk(null, "a.txt", 1).isEmpty());
    }

    @Test
    void shortTextIsOneChunkWithCollapsedWhitespace() {
        List<Chunk> out = Chunker.chunk("Hello\n\n  world", "a.txt", 3);
        assertEquals(1, out.size());
        assertEquals("Hello world", out.get(0).text());
        assertEquals(3, out.get(0).page());
        assertEquals("a.txt", out.get(0).source());
    }

    @Test
    void longTextIsSplitIntoOverlappingChunksNoLongerThanLimit() {
        String text = "x".repeat(2000);
        List<Chunk> out = Chunker.chunk(text, "a.txt", 1);
        assertTrue(out.size() > 1);
        out.forEach(c -> assertTrue(c.text().length() <= Chunker.CHUNK_SIZE));
    }
}
