package com.example.aichat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

public class App {
    public static void main(String[] args) throws Exception {
        String dbUrl = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/postgres");
        String dbUser = System.getenv().getOrDefault("DB_USER", "postgres");
        String dbPass = System.getenv().getOrDefault("DB_PASSWORD", "postgres");

        DbClient db = new DbClient(dbUrl, dbUser, dbPass);
        KeywordMapper mapper = new KeywordMapper();
        ResponseGenerator responder = new ResponseGenerator();
        VectorMemoryStore memoryStore = new VectorMemoryStore();

        System.out.println("Interactive keyword-driven SQL assistant (offline). Type a question (type 'exit' to quit)");
        try (Scanner sc = new Scanner(System.in)) {
            while (true) {
                System.out.print("You> ");
                String prompt = sc.nextLine();
                if (prompt == null) break;
                prompt = prompt.trim();
                if (prompt.equalsIgnoreCase("exit")) break;
                try {
                    String sql = mapper.mapToSql(prompt);
                    //System.out.println("Mapped SQL: " + sql);
                    if (sql == null || sql.isBlank()) {
                        System.out.println("Assistant: I couldn't map that prompt to a known keyword/sql. Try rephrasing or add a mapping.");
                        continue;
                    }
                    // basic safety check
                    String s2 = sql.trim().toLowerCase();
                    if (!s2.startsWith("select")) {
                        System.out.println("Assistant: mapped SQL is not a SELECT. Refusing to execute.");
                        continue;
                    }
                    //System.out.println("Mapped SQL: " + sql);
                    String result = db.queryToString(sql);
                    String filteredResult = filterResultByPrompt(prompt, result);
                    List<VectorMemoryStore.MemoryEntry> relatedMemories = memoryStore.search(prompt, 3);
                    String memoryContext = buildMemoryContext(relatedMemories);

                    AtomicBoolean processing = new AtomicBoolean(true);
                    Thread animationThread = startProcessingAnimation(processing);
                    String assistant;
                    try {
                        assistant = responder.generateDescription(prompt, sql, filteredResult, memoryContext);
                    } finally {
                        processing.set(false);
                        animationThread.join();
                    }

                    memoryStore.remember(prompt, sql, filteredResult, assistant);

                    System.out.println();
                    System.out.println("Assistant Response:\n" + assistant);
                } catch (SQLException e) {
                    System.out.println("SQL error: " + e.getMessage());
                } catch (Exception e) {
                    System.out.println("Unexpected error: " + e.getMessage());
                }
            }
        }
        System.out.println("Goodbye");
    }

    private static String buildMemoryContext(List<VectorMemoryStore.MemoryEntry> memories) {
        if (memories == null || memories.isEmpty()) {
            return "";
        }
        StringBuilder context = new StringBuilder();
        context.append("Relevant past context:\n");
        for (VectorMemoryStore.MemoryEntry memory : memories) {
            context.append("- ").append(memory.text).append("\n");
        }
        return context.toString();
    }

    private static String filterResultByPrompt(String prompt, String dbResult) {

        KeywordMapper mapper = new KeywordMapper();

        if (prompt == null || prompt.isBlank() || dbResult == null || dbResult.isBlank()) {
            return dbResult;
        }

        List<String> filters = new ArrayList<>(Arrays.stream(prompt.toLowerCase().split("[^a-z0-9]+"))
                .filter(token -> !token.isBlank())
                .distinct()
                .toList());

        for (String keyword : mapper.mappings.keySet()) {
            String lowerKeyword = keyword.toLowerCase();
            filters.removeIf(filter -> lowerKeyword.contains(filter) || filter.contains(lowerKeyword));
        }

        if (filters.isEmpty()) {
            return dbResult;
        }

        try {
            JsonNode root = new ObjectMapper().readTree(dbResult);
            if (!root.isArray()) {
                return dbResult;
            }

            List<JsonNode> filteredRows = new ArrayList<>();
            for (JsonNode row : root) {
                if (matchesFilters(row, filters)) {
                    filteredRows.add(row);
                }
            }

            //System.out.println("filteredRows: " + filteredRows.size() + ": filteredRows:" + filteredRows);
            
            if (filteredRows.isEmpty()) {
                return dbResult;
            }

            return new ObjectMapper().writeValueAsString(filteredRows);
        } catch (Exception e) {
            System.out.println("Warning: failed to filter DB result by prompt: " + e.getMessage());
            return dbResult;
        }
    }

    private static boolean matchesFilters(JsonNode row, List<String> filters) {
        if (row == null || !row.isObject()) {
            return false;
        }

        Iterator<Map.Entry<String, JsonNode>> fields = row.fields();
        while (fields.hasNext()) {
            JsonNode value = fields.next().getValue();
            String text = nodeToText(value);
            if (text == null) {
                continue;
            }

            String normalizedText = text.toLowerCase();
            for (String filter : filters) {
                if (normalizedText.contains(filter)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String nodeToText(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isValueNode()) {
            return value.asText();
        }
        return value.toString();
    }

    private static Thread startProcessingAnimation(AtomicBoolean running) {
        Thread thread = new Thread(() -> {
            int dotCount = 0;
            while (running.get()) {
                String dots = ".".repeat(dotCount + 1);
                String message = "Processing by model" + dots;
                System.out.print("\r" + message);
                System.out.flush();
                dotCount = (dotCount + 1) % 3;
                try {
                    Thread.sleep(400);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            String clear = " ".repeat(30);
            System.out.print("\r" + clear + "\r");
            System.out.flush();
        });
        thread.setDaemon(true);
        thread.start();
        return thread;
    }
}
