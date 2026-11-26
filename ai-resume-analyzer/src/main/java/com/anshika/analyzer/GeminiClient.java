package com.anshika.analyzer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Sends the resume and job description to Gemini AI and retrieves the analysis.
 */
public class GeminiClient {

    public static String analyze(String resumeText, String jobDescription) throws IOException {

        String apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IOException("GEMINI_API_KEY is not configured.");
        }

        String model = System.getenv("GEMINI_MODEL");

        if (model == null || model.trim().isEmpty()) {
            model = "gemini-3.8-flash";
        }

        String prompt = "You are an expert technical recruiter. Compare the RESUME with the JOB DESCRIPTION.\n"
                + "Reply ONLY in exactly this format (no extra text, no markdown):\n"
                + "SCORE: <number from 0 to 100>\n"
                + "SUMMARY: <2 lines about overall fit>\n"
                + "MATCHING: <comma separated skills that are in both resume and job description>\n"
                + "MISSING: <comma separated skills required by job but missing in resume>\n"
                + "SUGGESTIONS:\n"
                + "- <specific improvement for resume>\n"
                + "- <specific improvement for resume>\n"
                + "- <specific improvement for resume>\n\n"
                + "RESUME:\n" + resumeText + "\n\n"
                + "JOB DESCRIPTION:\n" + jobDescription;

        String body = "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":\""
                + JsonUtil.escape(prompt) + "\"}]}]}";

        URL url = new URL(
                "https://generativelanguage.googleapis.com/v1beta/models/"
                        + model + ":generateContent"
        );

        HttpURLConnection con = (HttpURLConnection) url.openConnection();

        con.setRequestMethod("POST");
        con.setRequestProperty("Content-Type", "application/json");
        con.setRequestProperty("x-goog-api-key", apiKey);
        con.setConnectTimeout(15000);
        con.setReadTimeout(180000);
        con.setDoOutput(true);

        try (OutputStream os = con.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = con.getResponseCode();

        InputStream is = code >= 400
                ? con.getErrorStream()
                : con.getInputStream();

        String response = readAll(is);

        String reply = JsonUtil.getString(response, "text");

        if (reply == null) {
            String error = JsonUtil.getString(response, "message");

            throw new IOException(
                    "Gemini error: "
                            + (error != null
                                    ? error
                                    : "Empty response (HTTP " + code + ")")
            );
        }

        return reply;
    }

    // Reads the complete response from the input stream.
    private static String readAll(InputStream is) throws IOException {

        if (is == null) {
            return "";
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        byte[] buffer = new byte[4096];

        int n;

        while ((n = is.read(buffer)) != -1) {
            out.write(buffer, 0, n);
        }

        is.close();

        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
