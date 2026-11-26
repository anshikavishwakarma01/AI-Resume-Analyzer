package com.anshika.analyzer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles saving and loading analysis reports using JDBC and MySQL.
 */
public class Database {

    private static String getEnv(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value;
    }

    private static Connection getConnection() throws SQLException {
        String url = getEnv("DB_URL",
                "jdbc:mysql://localhost:3306/resume_db?createDatabaseIfNotExist=true"
                        + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String user = getEnv("DB_USER", "root");
        String pass = getEnv("DB_PASS", "");
        return DriverManager.getConnection(url, user, pass);
    }

    public static void createTables() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS reports ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "file_name VARCHAR(200), "
                + "score INT, "
                + "summary TEXT, "
                + "matching_skills TEXT, "
                + "missing_skills TEXT, "
                + "suggestions TEXT, "
                + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        try (Connection con = getConnection(); Statement st = con.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    // Saves a report and returns its newly generated ID.
    public static int saveReport(Report report) throws SQLException {
        String sql = "INSERT INTO reports (file_name, score, summary, matching_skills, missing_skills, suggestions) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, report.getFileName());
            ps.setInt(2, report.getScore());
            ps.setString(3, report.getSummary());
            ps.setString(4, report.getMatchingSkills());
            ps.setString(5, report.getMissingSkills());
            ps.setString(6, report.getSuggestions());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return 0;
    }

    // Retrieves all reports, with the newest report first.
    public static List<Report> getAllReports() throws SQLException {
        List<Report> list = new ArrayList<Report>();
        String sql = "SELECT * FROM reports ORDER BY id DESC";
        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(readRow(rs));
            }
        }
        return list;
    }

    // Retrieves a report by ID. Returns null if no report is found.
    public static Report getReport(int id) throws SQLException {
        String sql = "SELECT * FROM reports WHERE id = ?";
        try (Connection con = getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readRow(rs);
                }
            }
        }
        return null;
    }

    public static void deleteReport(int id) throws SQLException {
        String sql = "DELETE FROM reports WHERE id = ?";
        try (Connection con = getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // Converts a ResultSet row into a Report object.
    private static Report readRow(ResultSet rs) throws SQLException {
        Report r = new Report();
        r.setId(rs.getInt("id"));
        r.setFileName(rs.getString("file_name"));
        r.setScore(rs.getInt("score"));
        r.setSummary(rs.getString("summary"));
        r.setMatchingSkills(rs.getString("matching_skills"));
        r.setMissingSkills(rs.getString("missing_skills"));
        r.setSuggestions(rs.getString("suggestions"));
        Timestamp time = rs.getTimestamp("created_at");
        r.setCreatedAt(time == null ? "" : time.toString().substring(0, 16));
        return r;
    }
}