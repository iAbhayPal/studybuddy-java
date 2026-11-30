package com.studybuddy.servlet;

import com.studybuddy.service.ServiceFactory;
import com.studybuddy.util.Http;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** GET /api/documents lists notes; DELETE /api/documents?id=N removes one. */
@WebServlet("/api/documents")
public class DocumentsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> Http.json(resp, 200, ServiceFactory.notes().list()));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> {
            int id;
            try {
                id = Integer.parseInt(req.getParameter("id"));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("A numeric id is required");
            }
            boolean removed = ServiceFactory.notes().delete(id);
            Http.json(resp, removed ? 200 : 404, Map.of("deleted", removed));
        });
    }
}
