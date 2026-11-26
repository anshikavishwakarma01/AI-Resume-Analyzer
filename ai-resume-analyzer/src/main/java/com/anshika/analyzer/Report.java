package com.anshika.analyzer;

/**
 * Stores the data of an analysis report.
 * This is a simple POJO class with private fields and getters/setters.
 */
public class Report {

    private int id;
    private String fileName;
    private int score;
    private String summary;
    private String matchingSkills;
    private String missingSkills;
    private String suggestions;
    private String createdAt;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getMatchingSkills() {
        return matchingSkills;
    }

    public void setMatchingSkills(String matchingSkills) {
        this.matchingSkills = matchingSkills;
    }

    public String getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(String missingSkills) {
        this.missingSkills = missingSkills;
    }

    public String getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(String suggestions) {
        this.suggestions = suggestions;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    // Converts the report into a JSON string to send to the frontend.
    public String toJson() {
        return "{\"id\":" + id
                + ",\"fileName\":\"" + JsonUtil.escape(fileName) + "\""
                + ",\"score\":" + score
                + ",\"summary\":\"" + JsonUtil.escape(summary) + "\""
                + ",\"matchingSkills\":\"" + JsonUtil.escape(matchingSkills) + "\""
                + ",\"missingSkills\":\"" + JsonUtil.escape(missingSkills) + "\""
                + ",\"suggestions\":\"" + JsonUtil.escape(suggestions) + "\""
                + ",\"createdAt\":\"" + JsonUtil.escape(createdAt) + "\"}";
    }
}