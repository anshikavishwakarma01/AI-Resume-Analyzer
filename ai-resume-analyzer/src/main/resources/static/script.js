var pdfFile = document.getElementById("pdfFile");
var jobDescription = document.getElementById("jobDescription");
var analyzeBtn = document.getElementById("analyzeBtn");
var statusText = document.getElementById("status");
var resultCard = document.getElementById("resultCard");
var reportList = document.getElementById("reportList");

// ---------- Helper Functions ----------

function setStatus(text, isError) {
    statusText.textContent = text;
    statusText.className = isError ? "status error" : "status";
}

// Converts comma-separated skills into individual chips
function fillChips(boxId, text) {
    var box = document.getElementById(boxId);
    box.innerHTML = "";

    if (!text) {
        box.textContent = "-";
        return;
    }

    var items = text.split(",");

    for (var i = 0; i < items.length; i++) {
        var name = items[i].trim();

        if (name === "") {
            continue;
        }

        var chip = document.createElement("span");
        chip.className = "chip";
        chip.textContent = name;
        box.appendChild(chip);
    }
}

// Displays the resume analysis report
function showReport(report) {
    var circle = document.getElementById("scoreCircle");

    circle.textContent = report.score + "%";
    circle.className = "score-circle";

    if (report.score < 40) {
        circle.className += " low";
    } else if (report.score < 70) {
        circle.className += " medium";
    }

    document.getElementById("summary").textContent = report.summary;

    fillChips("matchingSkills", report.matchingSkills);
    fillChips("missingSkills", report.missingSkills);

    var list = document.getElementById("suggestions");
    list.innerHTML = "";

    var points = report.suggestions ? report.suggestions.split("\n") : [];

    for (var i = 0; i < points.length; i++) {
        var li = document.createElement("li");
        li.textContent = points[i];
        list.appendChild(li);
    }

    resultCard.classList.remove("hidden");
    resultCard.scrollIntoView({ behavior: "smooth" });
}

// ---------- Resume Analysis ----------

function analyze() {
    var file = pdfFile.files[0];
    var jd = jobDescription.value.trim();

    if (!file) {
        setStatus("Please select a PDF resume first.", true);
        return;
    }

    if (file.type !== "application/pdf") {
        setStatus("Only PDF files are allowed.", true);
        return;
    }

    if (file.size > 5 * 1024 * 1024) {
        setStatus("The PDF file size must be less than 5 MB.", true);
        return;
    }

    if (jd.length < 20) {
        setStatus("Please enter a more detailed job description.", true);
        return;
    }

    analyzeBtn.disabled = true;

    setStatus("Analyzing your resume... This may take 10–20 seconds.", false);

    // Convert the PDF file into Base64 format
    var reader = new FileReader();

    reader.onload = function () {
        var base64 = reader.result.split(",")[1];

        fetch("/api/analyze", {
            method: "POST",
            headers: { "Content-Type": "application/json" },

            body: JSON.stringify({
                fileName: file.name,
                jobDescription: jd,
                pdfBase64: base64
            })
        })
            .then(function (res) {
                return res.json();
            })
            .then(function (data) {
                if (data.error) {
                    setStatus("Error: " + data.error, true);
                } else {
                    setStatus("Analysis completed successfully!", false);
                    showReport(data);
                    loadReports();
                }
            })
            .catch(function () {
                setStatus("Unable to connect to the server. Please try again.", true);
            })
            .then(function () {
                analyzeBtn.disabled = false;
            });
    };

    reader.onerror = function () {
        setStatus("Unable to read the selected PDF file.", true);
        analyzeBtn.disabled = false;
    };

    reader.readAsDataURL(file);
}

// ---------- Previous Reports ----------

function loadReports() {
    fetch("/api/reports")
        .then(function (res) {
            return res.json();
        })
        .then(function (reports) {
            reportList.innerHTML = "";

            if (!reports.length) {
                var empty = document.createElement("p");
                empty.className = "empty";
                empty.textContent = "No reports available yet.";

                reportList.appendChild(empty);
                return;
            }

            for (var i = 0; i < reports.length; i++) {
                reportList.appendChild(makeReportItem(reports[i]));
            }
        });
}

function makeReportItem(report) {
    var item = document.createElement("div");
    item.className = "report-item";

    var left = document.createElement("div");

    var name = document.createElement("div");
    name.textContent = report.fileName + " - " + report.score + "%";

    var time = document.createElement("small");
    time.textContent = report.createdAt;

    left.appendChild(name);
    left.appendChild(time);

    var del = document.createElement("button");
    del.textContent = "Delete";

    del.onclick = function (event) {
        event.stopPropagation();

        fetch("/api/delete?id=" + report.id, {
            method: "POST"
        }).then(loadReports);
    };

    var right = document.createElement("div");
    right.className = "right";
    right.appendChild(del);

    item.onclick = function () {
        showReport(report);
    };

    item.appendChild(left);
    item.appendChild(right);

    return item;
}

// ---------- Event Listeners ----------

analyzeBtn.onclick = analyze;

loadReports();