package com.anshika.analyzer;

/**
 * Converts Gemini's text response into a Report object.
 *
 * Gemini is instructed to return the response in the following format:
 * SCORE: 72
 * SUMMARY: ...
 * MATCHING: Java, SQL, Git
 * MISSING: Spring Boot, Docker
 * SUGGESTIONS:
 * - Point 1
 * - Point 2
 */
public class ReportParser {

    public static Report parse(String reply) {

        Report report = new Report();

        report.setScore(0);
        report.setSummary("");
        report.setMatchingSkills("");
        report.setMissingSkills("");

        StringBuilder suggestions = new StringBuilder();

        boolean insideSuggestions = false;

        String[] lines = reply.split("\n");

        for (int i = 0; i < lines.length; i++) {

            // Remove Markdown bold formatting added by Gemini.
            String line = lines[i].replace("*", "").trim();

            if (line.isEmpty()) {
                continue;
            }

            String upper = line.toUpperCase();

            if (upper.startsWith("SCORE:")) {

                insideSuggestions = false;
                report.setScore(readNumber(line.substring(6)));

            } else if (upper.startsWith("SUMMARY:")) {

                insideSuggestions = false;
                report.setSummary(line.substring(8).trim());

            } else if (upper.startsWith("MATCHING:")) {

                insideSuggestions = false;
                report.setMatchingSkills(line.substring(9).trim());

            } else if (upper.startsWith("MISSING:")) {

                insideSuggestions = false;
                report.setMissingSkills(line.substring(8).trim());

            } else if (upper.startsWith("SUGGESTIONS:")) {

                insideSuggestions = true;

                String rest = line.substring(12).trim();

                if (!rest.isEmpty()) {
                    suggestions.append(rest).append("\n");
                }

            } else if (insideSuggestions) {

                // Remove the leading symbol from entries such as "- Point" or "1. Point".
                String point = line.replaceFirst("^(-|\\d+\\.)\\s*", "");

                suggestions.append(point).append("\n");
            }
        }

        report.setSuggestions(suggestions.toString().trim());

        return report;
    }

    // Extracts a number from values such as "72/100" or "72" and limits it to 0–100.
    private static int readNumber(String text) {

        StringBuilder digits = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {

            char c = text.charAt(i);

            if (Character.isDigit(c)) {

                digits.append(c);

            } else if (digits.length() > 0) {

                break; // Stop after finding the first number.
            }
        }

        if (digits.length() == 0 || digits.length() > 3) {
            return 0;
        }

        int number = Integer.parseInt(digits.toString());

        return Math.min(number, 100);
    }
}