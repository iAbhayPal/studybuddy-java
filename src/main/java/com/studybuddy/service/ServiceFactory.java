package com.studybuddy.service;

import com.studybuddy.dao.ChatDao;
import com.studybuddy.dao.ChunkDao;
import com.studybuddy.dao.DocumentDao;

/** Wires DAOs and services together once (simple manual dependency injection). */
public final class ServiceFactory {

    private static final NoteService NOTES = new NoteService(new DocumentDao(), new ChunkDao());
    private static final RagService RAG = new RagService(new ChunkDao(), new ChatDao(), new AnthropicClient());

    private ServiceFactory() { }

    public static NoteService notes() {
        return NOTES;
    }

    public static RagService rag() {
        return RAG;
    }
}
