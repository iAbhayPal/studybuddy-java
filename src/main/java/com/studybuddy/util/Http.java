package com.studybuddy.util;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

/** Small helpers shared by all servlets: JSON in/out and uniform error handling. */
public final class Http {

    private static final Gson GSON = new Gson();

    private Http() { }

    /** A servlet action that may throw. */
    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    /** Writes {@code body} as JSON with the given status code. */
    public static void json(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(GSON.toJson(body));
    }

    /** Reads the request body as JSON into {@code type}. */
    public static <T> T read(HttpServletRequest req, Class<T> type) throws IOException {
        try (BufferedReader r = req.getReader()) {
            T value = GSON.fromJson(r, type);
            if (value == null) throw new IllegalArgumentException("Request body is empty");
            return value;
        } catch (JsonSyntaxException e) {
            throw new IllegalArgumentException("Request body is not valid JSON");
        }
    }

    /**
     * Runs an action and converts exceptions into JSON error responses:
     * bad input -> 400, AI service problems -> 502, anything else -> 500.
     */
    public static void run(HttpServletResponse resp, Action action) throws IOException {
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            json(resp, 400, Map.of("error", String.valueOf(e.getMessage())));
        } catch (IOException e) {
            json(resp, 502, Map.of("error", e.getMessage() == null ? "AI service error" : e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            json(resp, 500, Map.of("error", "Internal server error"));
        }
    }
}
