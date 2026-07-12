package com.example.aichat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class KeywordMapper {

    // ordered map: first match wins
    public final Map<String, String> mappings = new LinkedHashMap<>();

    public KeywordMapper() {
        mappings.put("count", "SELECT COUNT(*) AS total FROM people");

        String familySql = "select child.full_name AS child_name,\n" + //
                        "child.gender AS child_gender,\n" + //
                        "STRING_AGG(parent.full_name, ' & ') FILTER (WHERE parent.gender = 'Male') AS father_name,\n" + //
                        "STRING_AGG(parent.full_name, ' & ') FILTER (WHERE parent.gender = 'Female') AS mother_name\n" + //
                        "FROM people child\n" + //
                        "JOIN relationships r ON child.person_id = r.person_id_2 AND r.relationship_type = 'Parent'\n" + //
                        "JOIN people parent ON r.person_id_1 = parent.person_id\n" + //
                        "GROUP BY child.person_id, child.full_name, child.gender";
        String spouseSql = "SELECT p1.gender person_gender, p1.full_name AS person, p2.gender as spouse_gender,  p2.full_name AS spouse\n" + //
                        "FROM relationships r\n" + //
                        "JOIN people p1 ON r.person_id_1 = p1.person_id\n" + //
                        "JOIN people p2 ON r.person_id_2 = p2.person_id\n" + //
                        "WHERE r.relationship_type = 'Spouse';";
        String parentSql = "SELECT p1.gender as parent_gender, p1.full_name AS parent,  p2.gender as child_gender, p2.full_name AS child\n" + //
                        "FROM relationships r\n" + //
                        "JOIN people p1 ON r.person_id_1 = p1.person_id\n" + //
                        "JOIN people p2 ON r.person_id_2 = p2.person_id\n" + //
                        "WHERE r.relationship_type = 'Parent';";
        String fatherSql = "SELECT p1.gender as parent_gender, p1.full_name AS parent,  p2.gender as child_gender, p2.full_name AS child\n" + //
                        "FROM relationships r\n" + //
                        "JOIN people p1 ON r.person_id_1 = p1.person_id\n" + //
                        "JOIN people p2 ON r.person_id_2 = p2.person_id\n" + //
                        "WHERE r.relationship_type = 'Parent' AND p1.gender = 'Male';";
        String motherSql = "SELECT p1.gender as parent_gender, p1.full_name AS parent,  p2.gender as child_gender, p2.full_name AS child\n" + //
                        "FROM relationships r\n" + //
                        "JOIN people p1 ON r.person_id_1 = p1.person_id\n" + //
                        "JOIN people p2 ON r.person_id_2 = p2.person_id\n" + //
                        "WHERE r.relationship_type = 'Parent' AND p1.gender = 'Female';";
        String childrenSql = parentSql;
        String grandchildrenSql = "SELECT DISTINCT grandparent.full_name AS grandparent_name, grandparent.gender, child.full_name as child_name\n" + //
                        "FROM people child\n" + //
                        "JOIN relationships r1 ON child.person_id = r1.person_id_2 AND r1.relationship_type = 'Parent'\n" + //
                        "JOIN relationships r2 ON r1.person_id_1 = r2.person_id_2 AND r2.relationship_type = 'Parent'\n" + //
                        "JOIN people grandparent ON r2.person_id_1 = grandparent.person_id";
        String siblingSql = "SELECT\n" + //
                        "  p1.person_id,\n" + //
                        "  p1.full_name AS person,\n" + //
                        "  string_agg(DISTINCT p2.full_name, ', ' ORDER BY p2.full_name) AS siblings\n" + //
                        "FROM relationships r1\n" + //
                        "JOIN relationships r2\n" + //
                        "  ON r1.person_id_1 = r2.person_id_1\n" + //
                        "  AND r1.person_id_2 <> r2.person_id_2\n" + //
                        "JOIN people p1 ON r1.person_id_2 = p1.person_id\n" + //
                        "JOIN people p2 ON r2.person_id_2 = p2.person_id\n" + //
                        "WHERE r1.relationship_type = 'Parent'\n" + //
                        "  AND r2.relationship_type = 'Parent'\n" + //
                        "GROUP BY p1.person_id, p1.full_name\n" + //
                        "ORDER BY p1.person_id;";

        mappings.put("family", familySql);
        mappings.put("spouse", spouseSql);
        mappings.put("partner", spouseSql);
        mappings.put("partner details", spouseSql);
        mappings.put("spouse details", spouseSql);
        mappings.put("parent", parentSql);
        mappings.put("parents", parentSql);
        mappings.put("parent details", parentSql);
        mappings.put("children", childrenSql);
        mappings.put("child", childrenSql);
        mappings.put("father", fatherSql);
        mappings.put("mother", motherSql);
        mappings.put("grandchildren", grandchildrenSql);
        mappings.put("grandparent", grandchildrenSql);
        mappings.put("grandparents", grandchildrenSql);
        mappings.put("sibling", siblingSql);
        mappings.put("siblings", siblingSql);
    }

    /**
     * Find the best mapping key for the given prompt. Case-insensitive contains match.
     * Returns the SQL string or null if no mapping found.
     */
    public String mapToSql(String prompt) {
        if (prompt == null) return null;
        String p = prompt.toLowerCase(Locale.ROOT);
        List<String> promptTokens = tokenizePrompt(p);

        // word-level checks - exact match of any token in the prompt to any token in the mapping key
        for (Map.Entry<String, String> e : mappings.entrySet()) {
            String key = e.getKey().toLowerCase(Locale.ROOT);
            for (String token : key.split("\\s+")) {
                //System.out.println("Checking token: " + token + " against prompt: " + p);
                for(String promptToken : promptTokens) {
                    if (token.length() > 2 && promptToken.equalsIgnoreCase(token)) {
                        //System.out.println("Matched token: " + token + " to prompt token: " + promptToken);
                        return e.getValue();
                    }
                }
            }
        }

        // word-level checks - pattern match of any token in the prompt to any token in the mapping key
        for (Map.Entry<String, String> e : mappings.entrySet()) {
            String key = e.getKey().toLowerCase(Locale.ROOT);
            for (String token : key.split("\\s+")) {
                if (token.length() > 2 && p.equalsIgnoreCase(token)) return e.getValue();
            }
        }

        // exact phrase checks first
        for (Map.Entry<String, String> e : mappings.entrySet()) {
            String key = e.getKey().toLowerCase(Locale.ROOT);
            if (p.contains(key)) return e.getValue();
        }
        return null;
    }

    public static List<String> tokenizePrompt(String prompt) {
        Pattern pattern = Pattern.compile("\\b\\w+\\b");
        Matcher matcher = pattern.matcher(prompt);

        List<String> tokens = new ArrayList<>();
        while (matcher.find()) {
            tokens.add(matcher.group().toLowerCase()); // normalize
        }
        return tokens;
    }
}
