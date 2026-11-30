package com.studybuddy.service;

import com.studybuddy.model.ChatMessage;

import java.io.IOException;
import java.util.List;

/** Abstraction over the AI model so the app logic can be unit-tested with a fake. */
public interface LlmClient {

    /** Sends the conversation and returns the model's text reply. */
    String complete(List<ChatMessage> messages) throws IOException;
}
