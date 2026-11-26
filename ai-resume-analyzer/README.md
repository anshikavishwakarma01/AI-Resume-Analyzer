# AI Resume Analyzer

An AI-powered resume analyzer that compares resumes with job descriptions using the Gemini API and generates detailed analysis reports.

Upload a PDF resume and enter a job description to get:
- Resume match score
- Matching skills
- Missing skills
- Resume improvement suggestions

All analysis reports are stored in a MySQL database.

## Tech Stack

- Java
- JDBC
- MySQL
- Gemini REST API
- Apache PDFBox 2.0
- HTML, CSS, JavaScript
- Maven

## Application Workflow

```text
Browser (PDF → Base64 + Job Description)
        ↓
POST /api/analyze
        ↓
Decode Base64 PDF
        ↓
Extract text using Apache PDFBox
        ↓
Send resume text and job description to Gemini API
        ↓
Parse AI response
        ↓
Extract score, matching skills, missing skills, and suggestions
        ↓
Save report in MySQL
        ↓
Return analysis report to the browser
```

## Prerequisites

- Java Development Kit (JDK)
- Maven
- MySQL Server
- Gemini API Key

## Run Locally

1. Start your MySQL Server. The `resume_db` database will be created automatically.

2. Get a Gemini API key from [Google AI Studio](https://aistudio.google.com/app/apikey).

3. Configure the environment variables.

**Windows (PowerShell):**

```powershell
$env:GEMINI_API_KEY="your_api_key"
$env:DB_USER="root"
$env:DB_PASS="your_mysql_password"
```

**Mac/Linux:**

```bash
export GEMINI_API_KEY="your_api_key"
export DB_USER="root"
export DB_PASS="your_mysql_password"
```

4. Build the project:

```bash
mvn clean package
```

5. Run the application:

```bash
java -jar target/ai-resume-analyzer.jar
```

6. Open your browser:

```text
http://localhost:8080
```

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| GEMINI_API_KEY | Yes | Gemini API key |
| DB_URL | No | MySQL database connection URL |
| DB_USER | No | MySQL username (default: root) |
| DB_PASS | No | MySQL password |
| GEMINI_MODEL | No | Gemini model name |
| PORT | No | Server port (default: 8080) |

## Limitations

- Scanned PDFs containing only images are not supported because the application extracts text from PDFs.
- Maximum supported PDF file size is 5 MB.
- Internet access is required for Gemini API requests.

## Project Structure

```text
src/main/java/com/anshika/analyzer/
    AnalyzerServer.java  - HTTP server and API routes
    PdfReader.java       - Extracts text from PDF files
    GeminiClient.java    - Handles Gemini API requests
    ReportParser.java    - Parses Gemini responses
    Report.java          - Report data model
    Database.java        - JDBC and MySQL operations
    JsonUtil.java        - JSON utility methods

src/main/resources/static/
    index.html
    style.css
    script.js
```

## Future Deployment

The application can be deployed using Docker with a cloud-hosted MySQL database and the required environment variables.