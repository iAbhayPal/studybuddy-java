package com.studybuddy;

import static org.junit.jupiter.api.Assertions.*;

import com.studybuddy.dao.ChatDao;
import com.studybuddy.dao.ChunkDao;
import com.studybuddy.dao.DocumentDao;
import com.studybuddy.model.ChatAnswer;
import com.studybuddy.model.ChatMessage;
import com.studybuddy.model.Document;
import com.studybuddy.model.PageText;
import com.studybuddy.service.LlmClient;
import com.studybuddy.service.NoteService;
import com.studybuddy.service.RagService;
import com.studybuddy.util.DBConnection;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Integration tests against a throw-away SQLite file, with a fake AI model. */
class DaoAndServiceTest {

    private NoteService notes;
    private RagService rag;
    private ChatDao chats;

    /** Fake model: echoes how many messages it received so we can inspect what the service sent. */
    private final LlmClient fakeLlm = messages -> "reply to " + messages.get(messages.size() - 1).content().length();

    @BeforeEach
    void setUp(@TempDir Path dir) {
        System.setProperty("studybuddy.db.url", "jdbc:sqlite:" + dir.resolve("test.db"));
        DBConnection.initSchema();
        ChunkDao chunkDao = new ChunkDao();
        chats = new ChatDao();
        notes = new NoteService(new DocumentDao(), chunkDao);
        rag = new RagService(chunkDao, chats, fakeLlm);
    }

    @Test
    void ingestStoresDocumentAndChunks() {
        int added = notes.ingest("os.txt", List.of(new PageText(1, "Deadlock needs four conditions")));
        assertEquals(1, added);
        List<Document> docs = notes.list();
        assertEquals(1, docs.size());
        assertEquals("os.txt", docs.get(0).name());
        assertEquals(1, docs.get(0).chunkCount());
    }

    @Test
    void emptyPagesSaveNothing() {
        assertEquals(0, notes.ingest("blank.txt", List.of(new PageText(1, "   "))));
        assertTrue(notes.list().isEmpty());
    }

    @Test
    void deletingDocumentRemovesItsChunks() {
        notes.ingest("os.txt", List.of(new PageText(1, "Deadlock needs four conditions")));
        int id = notes.list().get(0).id();
        assertTrue(notes.delete(id));
        assertTrue(new ChunkDao().findAll().isEmpty()); // ON DELETE CASCADE
    }

    @Test
    void askWithNotesReturnsSourcesAndSavesHistory() throws Exception {
        notes.ingest("os.txt", List.of(new PageText(2, "Deadlock needs four conditions")));
        ChatAnswer a = rag.ask("s1", "what is deadlock", true);
        assertEquals(1, a.sources().size());
        assertEquals(2, a.sources().get(0).chunk().page());
        List<ChatMessage> saved = chats.recent("s1", 10);
        assertEquals(2, saved.size());
        assertEquals("what is deadlock", saved.get(0).content()); // clean question, not the long prompt
    }

    @Test
    void askWithoutNotesHasNoSources() throws Exception {
        assertTrue(rag.ask("s2", "hello", false).sources().isEmpty());
    }

    @Test
    void quizWithoutNotesIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> rag.generateQuiz("deadlock", 3));
    }

    @Test
    void quizForUnknownTopicIsRejected() {
        notes.ingest("os.txt", List.of(new PageText(1, "Deadlock needs four conditions")));
        assertThrows(IllegalArgumentException.class, () -> rag.generateQuiz("photosynthesis", 3));
    }

    @Test
    void clearHistoryRemovesMessages() throws Exception {
        rag.ask("s3", "hi", false);
        rag.clearHistory("s3");
        assertTrue(chats.recent("s3", 10).isEmpty());
    }
}
