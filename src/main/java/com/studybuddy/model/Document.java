package com.studybuddy.model;

/** An uploaded notes file (or pasted text) with the number of chunks it produced. */
public record Document(int id, String name, String uploadedAt, int chunkCount) { }
