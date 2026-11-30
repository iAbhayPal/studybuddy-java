package com.studybuddy.servlet;

import com.studybuddy.service.NoteService;
import com.studybuddy.service.ServiceFactory;
import com.studybuddy.service.TextExtractor;
import com.studybuddy.util.Http;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.util.Map;

/** POST /api/upload (multipart): any number of files plus an optional "paste" text field. */
@WebServlet("/api/upload")
@MultipartConfig(maxFileSize = 20L * 1024 * 1024, maxRequestSize = 60L * 1024 * 1024)
public class UploadServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Http.run(resp, () -> {
            NoteService notes = ServiceFactory.notes();
            int added = 0;
            for (Part part : req.getParts()) {
                String name = part.getSubmittedFileName();
                if (name == null || name.isBlank()) continue; // a form field, not a file
                added += notes.ingest(name, TextExtractor.extract(name, part.getInputStream()));
            }
            String paste = req.getParameter("paste");
            if (paste != null && !paste.isBlank()) {
                added += notes.ingest("Pasted notes", TextExtractor.fromText(paste));
            }
            if (added == 0) throw new IllegalArgumentException("No text found. Scanned PDFs need OCR first.");
            Http.json(resp, 200, Map.of("added", added));
        });
    }
}
