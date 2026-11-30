package com.studybuddy.servlet;

import com.studybuddy.service.RagService;
import com.studybuddy.service.ServiceFactory;
import com.studybuddy.util.Http;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * POST   /api/chat  {sessionId, question, useNotes} -> answer + sources
 * GET    /api/chat?sessionId=...                    -> saved history
 * DELETE /api/chat?sessionId=...                    -> clear history
 */
@WebServlet("/api/chat")
public class ChatServlet extends HttpServlet {

    /** JSON body of a chat request. */
    record ChatRequest(String sessionId, String question, boolean useNotes) { }

    private final RagService rag = ServiceFactory.rag();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> {
            ChatRequest body = Http.read(req, ChatRequest.class);
            if (body.question() == null || body.question().isBlank()) {
                throw new IllegalArgumentException("Question is required");
            }
            Http.json(resp, 200, rag.ask(session(body.sessionId()), body.question().trim(), body.useNotes()));
        });
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> Http.json(resp, 200, rag.history(session(req.getParameter("sessionId")))));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> {
            rag.clearHistory(session(req.getParameter("sessionId")));
            Http.json(resp, 200, Map.of("cleared", true));
        });
    }

    private static String session(String id) {
        return (id == null || id.isBlank()) ? "default" : id;
    }
}
