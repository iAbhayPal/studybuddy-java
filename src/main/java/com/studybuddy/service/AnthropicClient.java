package com.studybuddy.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.studybuddy.model.ChatMessage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * Calls the Anthropic Messages API from the server, so the API key never reaches the browser.
 * Configure with env vars {@code ANTHROPIC_API_KEY} (required) and {@code ANTHROPIC_MODEL} (optional).
 */
public class AnthropicClient implements LlmClient {

    private static final String ENDPOINT = "https://api.anthropic.com/v1/messages";
    private static final String DEFAULT_MODEL = "claude-sonnet-5-5";

    private final HttpClient http = HttpClient.newHttpClient();

    @Override
    public String complete(List<ChatMessage> messages) throws IOException {
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IOException("ANTHROPIC_API_KEY is not set on the server");
        }
        String model = System.getenv().getOrDefault("ANTHROPIC_MODEL", DEFAULT_MODEL);

        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("max_tokens", 1500);
        JsonArray arr = new JsonArray();
        for (ChatMessage m : messages) {
            JsonObject o = new JsonObject();
            o.addProperty("role", m.role());
            o.addProperty("content", m.content());
            arr.add(o);
        }
        body.add("messages", arr);

        HttpRequest req = HttpRequest.newBuilder(URI.create(ENDPOINT))
                .timeout(Duration.ofSeconds(60))
                .header("x-api-key", key.trim())
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            return parse(res.statusCode(), res.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request to the AI service was interrupted", e);
        }
    }

    /** Extracts the text from a Messages API response, or throws with the API's error message. */
    static String parse(int status, String json) throws IOException {
        JsonObject root;
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("AI service returned an unreadable response (" + status + ")");
        }
        if (status != 200) {
            String msg = root.has("error") && root.getAsJsonObject("error").has("message")
                    ? root.getAsJsonObject("error").get("message").getAsString()
                    : "Request failed (" + status + ")";
            throw new IOException(msg);
        }
        StringBuilder text = new StringBuilder();
        for (JsonElement block : root.getAsJsonArray("content")) {
            JsonObject b = block.getAsJsonObject();
            if (b.has("text")) text.append(b.get("text").getAsString());
        }
        return text.toString();
    }
}
