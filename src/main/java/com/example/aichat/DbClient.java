package com.example.aichat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DbClient {
    private final String url;
    private final String user;
    private final String pass;

    public DbClient(String url, String user, String pass) {
        this.url = url;
        this.user = user;
        this.pass = pass;
    }

    public String queryToString(String sql) throws SQLException {
        try (Connection c = DriverManager.getConnection(url, user, pass);
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {

            ResultSetMetaData md = rs.getMetaData();
            int cols = md.getColumnCount();
            List<String> columnNames = new ArrayList<>();
            for (int i = 1; i <= cols; i++) {
                columnNames.add(md.getColumnLabel(i));
            }

            List<Map<String, Object>> rows = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (String columnName : columnNames) {
                    row.put(columnName, rs.getObject(columnName));
                }
                rows.add(row);
            }

            try {
                return new ObjectMapper().writeValueAsString(rows);
            } catch (JsonProcessingException e) {
                throw new SQLException("Failed to serialize query result to JSON", e);
            }
        }
    }
}
