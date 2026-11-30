package com.studybuddy.model;

/** A chunk returned by search together with its BM25 relevance score. */
public record SearchHit(Chunk chunk, double score) { }
