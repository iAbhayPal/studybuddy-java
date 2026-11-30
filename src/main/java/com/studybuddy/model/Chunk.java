package com.studybuddy.model;

/**
 * A searchable piece of a document.
 * {@code id} and {@code docId} are 0 until the chunk is saved to the database.
 */
public record Chunk(int id, int docId, String source, int page, String text) { }
