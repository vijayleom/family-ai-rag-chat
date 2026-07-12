package com.example.aichat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class ResponseGenerator {

    private final OllamaClient ollama;
    private final boolean useOllama;
    private final String systemInstruction;

    public ResponseGenerator() {
        String url = System.getenv("OLLAMA_URL");
        String model = System.getenv().getOrDefault("OLLAMA_MODEL", "mistral");
        if (url != null && !url.isBlank()) {
            this.ollama = new OllamaClient(url, model);
            this.useOllama = true;
        } else {
            this.ollama = null;
            this.useOllama = false;
        }
        this.systemInstruction = loadSystemInstruction();
    }

    private String loadSystemInstruction() {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("modelInstruction.md")) {
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    StringBuilder content = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        content.append(line).append('\n');
                    }
                    return content.toString();
                }
            }
        } catch (IOException e) {
            System.out.println("Warning: failed to load model instruction from classpath resource: " + e.getMessage());
        }
        return "You are a SQL report assistant. Generate a concise report with headings and bullet points where appropriate. " +
                "Use the following sections: Parent Name, Child Name, and Relationships. If required, in some cases with Spouse name. " +
                "Do not return only raw table output. " +
                "Keep it clear and useful for a naive user to understand the relationships.";
    }

    public String generateDescription(String userPrompt, String sql, String dbResult, String memoryContext) {
        String userInstruction = "User prompt: " + userPrompt + "\n\n" +
                /*"SQL executed: " + sql + "\n\n" +*/
                "Results:\n" + dbResult + "\n\n" +
                (memoryContext == null || memoryContext.isBlank() ? "" : "Relevant memory context:\n" + memoryContext + "\n\n") +
                "Write a clear report. Use brief output with observations.";
        //System.out.println("userInstruction: " + userInstruction);
        if (useOllama) {
            try {
                String r = ollama.generate(buildReportMessages(systemInstruction, userInstruction));
                if (r != null && !r.isBlank()) return r.trim();
            } catch (Exception e) {
                // fall through to local formatter
                System.out.println("Warning: Ollama generation failed: " + e.getMessage());
            }
        }

        // Fallback local formatting
        StringBuilder sb = new StringBuilder();
        sb.append("I interpreted your request as: ").append(userPrompt).append("\n\n");
        sb.append("Executed SQL: ").append(sql).append("\n\n");
        sb.append("Summary:\n");
        if (dbResult != null && !dbResult.isBlank()) {
            String lower = dbResult.toLowerCase();
            if (lower.contains("total")) {
                String[] parts = dbResult.split("\\n");
                for (String line : parts) {
                    if (line.toLowerCase().contains("total")) {
                        sb.append("- ").append(line.trim()).append("\n");
                    }
                }
            } else {
                sb.append("- Returned rows: ").append(dbResult.replaceAll("\\n", " ")).append("\n");
            }
        } else {
            sb.append("- No results returned.\n");
        }
        sb.append("(Enable Ollama by setting OLLAMA_URL to a running local Ollama HTTP endpoint to get richer summaries.)");
        return sb.toString();
    }

    private java.util.List<java.util.Map<String, String>> buildReportMessages(String systemInstruction, String userInstruction) {
        return java.util.List.of(
                java.util.Map.of("role", "system", "content", systemInstruction),
                java.util.Map.of("role", "user", "content", userInstruction)
        );
    }
}
