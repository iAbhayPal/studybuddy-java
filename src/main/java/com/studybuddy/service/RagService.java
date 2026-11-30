package com.studybuddy.service;

import com.studybuddy.dao.ChatDao;
import com.studybuddy.dao.ChunkDao;
import com.studybuddy.model.ChatAnswer;
import com.studybuddy.model.ChatMessage;
import com.studybuddy.model.Chunk;
import com.studybuddy.model.SearchHit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Retrieval-augmented answers: find the best note chunks, give them to the model,
 * and return the answer together with the sources used.
 */
public class RagService {

    private static final int HISTORY_LIMIT = 20;
    private static final int CHAT_HITS = 4;
    private static final int QUIZ_HITS = 6;

    private final ChunkDao chunks;
    private final ChatDao chats;
    private final LlmClient llm;

    public RagService(ChunkDao chunks, ChatDao chats, LlmClient llm) {
        this.chunks = chunks;
        this.chats = chats;
        this.llm = llm;
    }

    /** Answers a question, optionally grounded in the student's notes. */
    public ChatAnswer ask(String sessionId, String question, boolean useNotes) throws IOException {
        List<SearchHit> hits = List.of();
        StringBuilder prompt = new StringBuilder(
                "You are StudyBuddy, a friendly, concise assistant that helps students learn. ");
        if (useNotes) {
            hits = new Bm25Search(chunks.findAll()).search(question, CHAT_HITS);
            if (!hits.isEmpty()) {
                prompt.append("The student's uploaded notes are below. Prefer them when relevant and cite "
                        + "inline like [1], [2]. If the answer isn't in the notes, say so briefly, "
                        + "then help from general knowledge.\n\n")
                      .append(buildContext(hits)).append("\n\n");
            }
        }
        List<ChatMessage> messages = new ArrayList<>(chats.recent(sessionId, HISTORY_LIMIT));
        messages.add(new ChatMessage("user", prompt + "Student: " + question));

        String answer = llm.complete(messages);
        chats.save(sessionId, "user", question);       // store the clean question, not the long prompt
        chats.save(sessionId, "assistant", answer);
        return new ChatAnswer(answer, hits);
    }

    /**
     * Generates multiple-choice questions strictly from the notes on a topic.
     * @throws IllegalArgumentException if there are no notes or the topic is not found
     */
    public String generateQuiz(String topic, int count) throws IOException {
        List<Chunk> all = chunks.findAll();
        if (all.isEmpty()) throw new IllegalArgumentException("Add some notes first.");
        List<SearchHit> hits = new Bm25Search(all).search(topic, QUIZ_HITS);
        if (hits.isEmpty()) throw new IllegalArgumentException("I couldn't find that topic in your notes.");
        int n = Math.max(1, Math.min(10, count));
        String prompt = "Using ONLY these notes, write " + n + " multiple-choice questions on \"" + topic
                + "\". Give 4 options each, then an answer key at the end with the page number for each answer."
                + "\n\nNotes:\n" + buildContext(hits);
        return llm.complete(List.of(new ChatMessage("user", prompt)));
    }

    /** Formats hits as numbered, source-labelled blocks the model can cite. */
    static String buildContext(List<SearchHit> hits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hits.size(); i++) {
            Chunk c = hits.get(i).chunk();
            if (i > 0) sb.append("\n\n");
            sb.append('[').append(i + 1).append("] (").append(c.source())
              .append(", p.").append(c.page()).append(")\n").append(c.text());
        }
        return sb.toString();
    }

    /** Past messages of a session (for restoring the chat on page reload). */
    public List<ChatMessage> history(String sessionId) {
        return chats.recent(sessionId, HISTORY_LIMIT);
    }

    public void clearHistory(String sessionId) {
        chats.clear(sessionId);
    }
}
