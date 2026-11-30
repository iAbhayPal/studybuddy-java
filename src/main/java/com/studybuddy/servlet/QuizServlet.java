package com.studybuddy.servlet;

import com.studybuddy.service.ServiceFactory;
import com.studybuddy.util.Http;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** POST /api/quiz {topic, count} -> generated multiple-choice questions. */
@WebServlet("/api/quiz")
public class QuizServlet extends HttpServlet {

    /** JSON body of a quiz request. */
    record QuizRequest(String topic, int count) { }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> {
            QuizRequest body = Http.read(req, QuizRequest.class);
            if (body.topic() == null || body.topic().isBlank()) {
                throw new IllegalArgumentException("Topic is required");
            }
            int count = body.count() == 0 ? 5 : body.count();
            Http.json(resp, 200, Map.of("quiz", ServiceFactory.rag().generateQuiz(body.topic().trim(), count)));
        });
    }
}
