package com.studybuddy.model;

import java.util.List;

/** The assistant's reply plus the note chunks used to produce it. */
public record ChatAnswer(String answer, List<SearchHit> sources) { }
