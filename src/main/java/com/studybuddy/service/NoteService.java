package com.studybuddy.service;

import com.studybuddy.dao.ChunkDao;
import com.studybuddy.dao.DocumentDao;
import com.studybuddy.model.Chunk;
import com.studybuddy.model.Document;
import com.studybuddy.model.PageText;

import java.util.ArrayList;
import java.util.List;

/** Business logic for managing uploaded notes. */
public class NoteService {

    private final DocumentDao documents;
    private final ChunkDao chunks;

    public NoteService(DocumentDao documents, ChunkDao chunks) {
        this.documents = documents;
        this.chunks = chunks;
    }

    /**
     * Chunks the pages and stores them under a new document.
     * @return number of chunks stored (0 if the pages had no text, in which case nothing is saved)
     */
    public int ingest(String name, List<PageText> pages) {
        List<Chunk> all = new ArrayList<>();
        for (PageText p : pages) all.addAll(Chunker.chunk(p.text(), name, p.page()));
        if (all.isEmpty()) return 0;
        int docId = documents.insert(name);
        chunks.insertAll(docId, all);
        return all.size();
    }

    public List<Document> list() {
        return documents.findAll();
    }

    public boolean delete(int id) {
        return documents.delete(id);
    }
}
