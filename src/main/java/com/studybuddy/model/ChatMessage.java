package com.studybuddy.model;

/** One message in a conversation. {@code role} is "user" or "assistant". */
public record ChatMessage(String role, String content) { }
