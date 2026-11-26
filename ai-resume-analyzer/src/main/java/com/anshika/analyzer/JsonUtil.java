package com.anshika.analyzer;

/**
 * A simple JSON helper.
 * We are not using external libraries like Gson or Jackson
 * to keep the project simple and demonstrate how JSON works internally.
 */
public class JsonUtil {

    // Safely escapes a string before adding it to JSON (quotes, newlines, etc.).
    public static String escape(String text) {
        if (text == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;

                case '\\':
                    sb.append("\\\\");
                    break;

                case '\n':
                    sb.append("\\n");
                    break;

                case '\r':
                    sb.append("\\r");
                    break;

                case '\t':
                    sb.append("\\t");
                    break;

                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }

        return sb.toString();
    }

    // Finds the first "key": "value" pair in JSON text and returns its string value.
    public static String getString(String json, String key) {
        if (json == null) {
            return null;
        }

        String pattern = "\"" + key + "\"";
        int index = json.indexOf(pattern);

        if (index == -1) {
            return null;
        }

        int colon = json.indexOf(':', index + pattern.length());

        if (colon == -1) {
            return null;
        }

        int i = colon + 1;

        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }

        if (i >= json.length() || json.charAt(i) != '"') {
            return null;
        }

        i++; // Skip the opening quotation mark.

        StringBuilder sb = new StringBuilder();

        while (i < json.length()) {
            char c = json.charAt(i);

            if (c == '"') {
                break; // Closing quotation mark.
            }

            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);

                if (next == 'n') {
                    sb.append('\n');
                } else if (next == 't') {
                    sb.append('\t');
                } else if (next == 'r') {
                    sb.append('\r');
                } else if (next == 'u' && i + 5 < json.length()) {
                    sb.append((char) Integer.parseInt(json.substring(i + 2, i + 6), 16));
                    i += 6;
                    continue;
                } else {
                    sb.append(next); // Handles escaped quotes, backslashes, slashes, etc.
                }

                i += 2;
                continue;
            }

            sb.append(c);
            i++;
        }

        return sb.toString();
    }
}