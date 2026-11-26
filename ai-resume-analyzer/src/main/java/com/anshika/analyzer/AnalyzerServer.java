package com.anshika.analyzer;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Executors;

public class AnalyzerServer {

    // Maximum allowed PDF file size: 5 MB
    private static final int MAX_PDF_BYTES = 5 * 1024 * 1024;

    public static void main(String[] args) throws Exception {

        int port = 8080;

        String envPort = System.getenv("PORT");

        if (envPort != null && !envPort.isEmpty()) {
            port = Integer.parseInt(envPort);
        }

        Database.createTables();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/analyze", new AnalyzeHandler());
        server.createContext("/api/reports", new ReportsHandler());
        server.createContext("/api/report", new OneReportHandler());
        server.createContext("/api/delete", new DeleteHandler());
        server.createContext("/", new StaticHandler());

        server.setExecutor(Executors.newFixedThreadPool(10));

        server.start();

        System.out.println("AI Resume Analyzer is running at: http://localhost:" + port);
    }

    // ---------- Helper Methods ----------

    static String readBody(HttpExchange ex) throws IOException {

        InputStream is = ex.getRequestBody();

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        byte[] buffer = new byte[8192];

        int n;

        while ((n = is.read(buffer)) != -1) {

            out.write(buffer, 0, n);

            // Allow additional space for Base64 encoding
            if (out.size() > 8 * 1024 * 1024) {
                throw new IOException("Request is too large.");
            }
        }

        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    static void send(HttpExchange ex, int status, String contentType, byte[] data)
            throws IOException {

        ex.getResponseHeaders().set("Content-Type", contentType);

        ex.sendResponseHeaders(status, data.length);

        OutputStream os = ex.getResponseBody();

        os.write(data);

        os.close();
    }

    static void sendJson(HttpExchange ex, int status, String json)
            throws IOException {

        send(
            ex,
            status,
            "application/json; charset=UTF-8",
            json.getBytes(StandardCharsets.UTF_8)
        );
    }

    static void sendError(HttpExchange ex, int status, String message)
            throws IOException {

        sendJson(
            ex,
            status,
            "{\"error\":\"" + JsonUtil.escape(message) + "\"}"
        );
    }

    // Extracts the report ID from the URL query parameter
    static int getIdParam(HttpExchange ex) {

        String query = ex.getRequestURI().getQuery();

        if (query == null) {
            return -1;
        }

        String[] pairs = query.split("&");

        for (String pair : pairs) {

            String[] parts = pair.split("=", 2);

            if (parts.length == 2 && parts[0].equals("id")) {

                try {
                    return Integer.parseInt(parts[1]);

                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        }

        return -1;
    }

    // ---------- Request Handlers ----------

    static class AnalyzeHandler implements HttpHandler {

        public void handle(HttpExchange ex) throws IOException {

            if (!ex.getRequestMethod().equals("POST")) {

                sendError(ex, 405, "Only POST requests are allowed.");

                return;
            }

            try {

                String body = readBody(ex);

                String fileName = JsonUtil.getString(body, "fileName");

                String jobDescription = JsonUtil.getString(body, "jobDescription");

                String pdfBase64 = JsonUtil.getString(body, "pdfBase64");

                if (pdfBase64 == null || pdfBase64.isEmpty()) {

                    sendError(ex, 400, "Please upload a resume PDF.");

                    return;
                }

                if (jobDescription == null || jobDescription.trim().length() < 20) {

                    sendError(ex, 400, "Please provide a more detailed job description.");

                    return;
                }

                if (fileName == null || fileName.isEmpty()) {
                    fileName = "resume.pdf";
                }

                // Step 1: Decode Base64 data into PDF bytes
                byte[] pdfBytes;

                try {

                    pdfBytes = Base64.getDecoder().decode(pdfBase64);

                } catch (IllegalArgumentException e) {

                    sendError(ex, 400, "Invalid PDF file.");

                    return;
                }

                if (pdfBytes.length > MAX_PDF_BYTES) {

                    sendError(ex, 400, "PDF file must be smaller than 5 MB.");

                    return;
                }

                // Step 2: Extract text from the PDF using PDFBox
                String resumeText;

                try {

                    resumeText = PdfReader.extractText(pdfBytes);

                } catch (IOException e) {

                    sendError(ex, 400, "Unable to read the PDF file.");

                    return;
                }

                if (resumeText.trim().length() < 30) {

                    sendError(
                        ex,
                        400,
                        "No readable text found in the PDF. It may be a scanned image."
                    );

                    return;
                }

                // Step 3: Analyze the resume using Gemini AI
                String reply = GeminiClient.analyze(resumeText, jobDescription);

                // Step 4: Convert the AI response into a report and save it
                Report report = ReportParser.parse(reply);

                report.setFileName(fileName);

                int newId = Database.saveReport(report);

                // Step 5: Retrieve and return the saved report
                Report saved = Database.getReport(newId);

                sendJson(ex, 200, saved.toJson());

            } catch (Exception e) {

                e.printStackTrace();

                sendError(
                    ex,
                    500,
                    e.getMessage() == null ? "Internal server error." : e.getMessage()
                );
            }
        }
    }

    static class ReportsHandler implements HttpHandler {

        public void handle(HttpExchange ex) throws IOException {

            try {

                List<Report> reports = Database.getAllReports();

                StringBuilder json = new StringBuilder("[");

                for (int i = 0; i < reports.size(); i++) {

                    if (i > 0) {
                        json.append(",");
                    }

                    json.append(reports.get(i).toJson());
                }

                json.append("]");

                sendJson(ex, 200, json.toString());

            } catch (Exception e) {

                e.printStackTrace();

                sendError(ex, 500, "Unable to load reports.");
            }
        }
    }

    static class OneReportHandler implements HttpHandler {

        public void handle(HttpExchange ex) throws IOException {

            int id = getIdParam(ex);

            if (id < 0) {

                sendError(ex, 400, "Invalid report ID.");

                return;
            }

            try {

                Report report = Database.getReport(id);

                if (report == null) {

                    sendError(ex, 404, "Report not found.");

                    return;
                }

                sendJson(ex, 200, report.toJson());

            } catch (Exception e) {

                e.printStackTrace();

                sendError(ex, 500, "Unable to load the report.");
            }
        }
    }

    static class DeleteHandler implements HttpHandler {

        public void handle(HttpExchange ex) throws IOException {

            if (!ex.getRequestMethod().equals("POST")) {

                sendError(ex, 405, "Only POST requests are allowed.");

                return;
            }

            int id = getIdParam(ex);

            if (id < 0) {

                sendError(ex, 400, "Invalid report ID.");

                return;
            }

            try {

                Database.deleteReport(id);

                sendJson(ex, 200, "{\"ok\":true}");

            } catch (Exception e) {

                e.printStackTrace();

                sendError(ex, 500, "Unable to delete the report.");
            }
        }
    }

    static class StaticHandler implements HttpHandler {

        public void handle(HttpExchange ex) throws IOException {

            String path = ex.getRequestURI().getPath();

            if (path.equals("/")) {
                path = "/index.html";
            }

            String contentType;

            if (path.equals("/index.html")) {

                contentType = "text/html; charset=UTF-8";

            } else if (path.equals("/style.css")) {

                contentType = "text/css; charset=UTF-8";

            } else if (path.equals("/script.js")) {

                contentType = "application/javascript; charset=UTF-8";

            } else {

                send(
                    ex,
                    404,
                    "text/plain",
                    "Not found".getBytes(StandardCharsets.UTF_8)
                );

                return;
            }

            InputStream is =
                AnalyzerServer.class.getResourceAsStream("/static" + path);

            if (is == null) {

                send(
                    ex,
                    404,
                    "text/plain",
                    "Not found".getBytes(StandardCharsets.UTF_8)
                );

                return;
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();

            byte[] buffer = new byte[4096];

            int n;

            while ((n = is.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }

            is.close();

            send(ex, 200, contentType, out.toByteArray());
        }
    }
}
