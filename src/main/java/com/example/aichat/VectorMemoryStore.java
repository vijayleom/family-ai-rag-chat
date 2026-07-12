package com.example.aichat;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class VectorMemoryStore {
    private static final int DIMENSIONS = 128;
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-z0-9]+");

    private final Path storagePath;
    private final ObjectMapper objectMapper;
    private final List<MemoryEntry> entries;

    public VectorMemoryStore() {
        this(Paths.get("data", "vector-memory.jsonl"));
    }

    public VectorMemoryStore(Path storagePath) {
        this.storagePath = storagePath;
        this.objectMapper = new ObjectMapper();
        this.entries = new ArrayList<>();
        load();
    }

    public void remember(String prompt, String sql, String dbResult, String answer) {
        if (prompt == null || prompt.isBlank()) {
            return;
        }

        StringBuilder builder = new StringBuilder();
        builder.append("User: ").append(prompt.trim()).append("\n");
        if (sql != null && !sql.isBlank()) {
            builder.append("SQL: ").append(sql.trim()).append("\n");
        }
        if (dbResult != null && !dbResult.isBlank()) {
            builder.append("Result: ").append(dbResult.trim()).append("\n");
        }
        if (answer != null && !answer.isBlank()) {
            builder.append("Assistant: ").append(answer.trim());
        }

        String text = builder.toString().trim();
        if (text.isBlank()) {
            return;
        }

        MemoryEntry entry = new MemoryEntry();
        entry.id = UUID.randomUUID().toString();
        entry.text = text;
        entry.metadata = "memory";
        entry.embedding = toList(embed(text));
        entries.add(entry);
        save();
    }

    public List<MemoryEntry> search(String query, int topK) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        double[] queryVector = embed(query);
        return entries.stream()
                .map(entry -> Map.entry(entry, cosineSimilarity(queryVector, toArray(entry.embedding))))
                .filter(entry -> entry.getValue() > 0.0)
                .sorted(Comparator.comparingDouble(Map.Entry<MemoryEntry, Double>::getValue).reversed())
                .limit(Math.max(1, topK))
                .map(Map.Entry::getKey)
                .toList();
    }

    public static class MemoryEntry {
        public String id;
        public String text;
        public String metadata;
        public List<Double> embedding;
    }

    private void load() {
        try {
            if (!Files.exists(storagePath)) {
                return;
            }
            List<String> lines = Files.readAllLines(storagePath);
            for (String line : lines) {
                if (line == null || line.isBlank()) {
                    continue;
                }
                MemoryEntry entry = objectMapper.readValue(line, MemoryEntry.class);
                if (entry != null && entry.embedding != null && !entry.embedding.isEmpty()) {
                    entries.add(entry);
                }
            }
        } catch (IOException e) {
            System.out.println("Warning: failed to load vector memory store: " + e.getMessage());
        }
    }

    private void save() {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = new ArrayList<>();
            for (MemoryEntry entry : entries) {
                lines.add(objectMapper.writeValueAsString(entry));
            }
            Files.write(storagePath, lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.out.println("Warning: failed to save vector memory store: " + e.getMessage());
        }
    }

    private double[] embed(String text) {
        double[] vector = new double[DIMENSIONS];
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String token : TOKEN_PATTERN.matcher(text.toLowerCase(Locale.ROOT)).results().map(match -> match.group()).toList()) {
            counts.merge(token, 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int index = Math.floorMod(entry.getKey().hashCode(), DIMENSIONS);
            vector[index] += entry.getValue();
        }
        double norm = 0.0;
        for (double value : vector) {
            norm += value * value;
        }
        if (norm == 0.0) {
            return vector;
        }
        norm = Math.sqrt(norm);
        for (int i = 0; i < vector.length; i++) {
            vector[i] /= norm;
        }
        return vector;
    }

    private double[] toArray(List<Double> embedding) {
        double[] values = new double[DIMENSIONS];
        if (embedding == null || embedding.isEmpty()) {
            return values;
        }
        for (int i = 0; i < Math.min(DIMENSIONS, embedding.size()); i++) {
            values[i] = embedding.get(i);
        }
        return values;
    }

    private List<Double> toList(double[] values) {
        List<Double> list = new ArrayList<>(values.length);
        for (double value : values) {
            list.add(value);
        }
        return list;
    }

    private double cosineSimilarity(double[] left, double[] right) {
        double dot = 0.0;
        double leftNorm = 0.0;
        double rightNorm = 0.0;
        for (int i = 0; i < DIMENSIONS; i++) {
            dot += left[i] * right[i];
            leftNorm += left[i] * left[i];
            rightNorm += right[i] * right[i];
        }
        if (leftNorm == 0.0 || rightNorm == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }
}
