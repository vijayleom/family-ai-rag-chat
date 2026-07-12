package com.example.aichat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public class OllamaClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient client = new OkHttpClient.Builder()
            .callTimeout(Duration.ofMinutes(2))
            .connectTimeout(Duration.ofSeconds(20))
            .readTimeout(Duration.ofMinutes(2))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String url;
    private final String model;

    public OllamaClient(String url, String model) {
        this.url = url;
        this.model = model;
    }

    /**
     * Sends a generation request to the configured Ollama endpoint.
     * The exact shape of the endpoint may vary by Ollama version; the
     * method posts JSON {"model":..., "prompt":...} and returns the
     * response body (or a best-effort extracted text field).
     */
    public String generate(String prompt) throws Exception {
        Map<String, Object> req = buildRequestPayload(prompt);
        return executeRequest(req);
    }

    public String generate(java.util.List<java.util.Map<String, String>> messages) throws Exception {
        Map<String, Object> req = Map.of(
                "model", model,
                "messages", messages
        );
        return executeRequest(req);
    }

    private String executeRequest(Map<String, Object> req) throws Exception {
        String json = mapper.writeValueAsString(req);
        RequestBody body = RequestBody.create(json, JSON);
        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        try (Response resp = client.newCall(request).execute()) {
            if (resp.body() == null) {
                return "Ollama returned an empty body (HTTP " + resp.code() + " " + resp.message() + ")";
            }
            String respBody = resp.body().string();
            if (!resp.isSuccessful()) {
                return String.format("Ollama HTTP %d %s: %s", resp.code(), resp.message(), respBody.trim());
            }
            try {
                JsonNode root = mapper.readTree(respBody);
                if (root.has("error")) {
                    JsonNode error = root.get("error");
                    if (error.has("message")) {
                        return error.get("message").asText();
                    }
                }
                if (root.has("text")) return root.get("text").asText();
                if (root.has("result")) return root.get("result").asText();
                if (root.has("output")) return root.get("output").asText();
                if (root.has("response")) return root.get("response").asText();
                if (root.has("choices") && root.get("choices").isArray()) {
                    JsonNode first = root.get("choices").get(0);
                    if (first.has("text")) return first.get("text").asText();
                    if (first.has("message") && first.get("message").has("content"))
                        return first.get("message").get("content").asText();
                    if (first.has("delta") && first.get("delta").has("content"))
                        return first.get("delta").get("content").asText();
                }
                if (root.isTextual()) return root.asText();
                return respBody;
            } catch (Exception e) {
                return respBody;
            }
        }
    }

    private Map<String, Object> buildRequestPayload(String prompt) {
        if (isChatEndpoint(url)) {
            return Map.of(
                    "model", model,
                    "messages", List.of(Map.of(
                            "role", "user",
                            "content", prompt
                    ))
            );
        }
        if (isResponsesEndpoint(url)) {
            return Map.of(
                    "model", model,
                    "input", prompt
            );
        }
        return Map.of(
                "model", model,
                "prompt", prompt
        );
    }

    private static boolean isChatEndpoint(String url) {
        String lower = url.toLowerCase();
        return lower.contains("/chat/") || lower.contains("/v1/chat");
    }

    private static boolean isResponsesEndpoint(String url) {
        String lower = url.toLowerCase();
        return lower.contains("/v1/responses") || lower.contains("/responses");
    }
}
