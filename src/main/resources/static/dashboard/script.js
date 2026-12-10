
"use strict";

/* =========================================================
   VOAPI2+ INTEGRATED DASHBOARD
   Backend: Spring Boot on http://localhost:8080
   ========================================================= */

const API_BASE = "http://localhost:8080";
const TRAFFIC_API = `${API_BASE}/api/monitoring/traffic`;
const TARGETS_API = `${API_BASE}/api/targets`;
const SPECIFICATION_API = `${API_BASE}/api/specification/analyze`;
const VULNERABILITY_API = `${API_BASE}/api/vulnerability/test`;
const STATEFUL_API = `${API_BASE}/api/stateful/execute`;

let latestRecords = [];
let registeredTargets = [];
let analyzedEndpoints = [];
let selectedTarget = null;

/* ---------------- DOM helpers ---------------- */

function element(id) {
    return document.getElementById(id);
}

function setMessage(id, message, isError = false) {
    const node = element(id);
    if (!node) return;

    node.textContent = message;
    node.classList.toggle("error-message", isError);
}

function setConnectionStatus(message, connected = false) {
    const node = element("connectionStatus");
    if (!node) return;

    node.textContent = message;
    node.classList.toggle("connected", connected);
    node.classList.toggle("disconnected", !connected);
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function getToken() {
    return element("jwtToken")?.value.trim() || "";
}

function getAuthHeaders(extraHeaders = {}) {
    const token = getToken();

    return {
        ...extraHeaders,
        ...(token ? { Authorization: `Bearer ${token}` } : {})
    };
}

async function apiRequest(url, options = {}) {
    const headers = getAuthHeaders(options.headers || {});

    const response = await fetch(url, {
        ...options,
        headers
    });

    const responseText = await response.text();

    let data = null;

    if (responseText) {
        try {
            data = JSON.parse(responseText);
        } catch {
            data = responseText;
        }
    }

    if (!response.ok) {
        let details = "";

        if (typeof data === "string") {
            details = data;
        } else if (data) {
            details = data.details || data.message || data.error
                || JSON.stringify(data);
        }

        if (response.status === 401) {
            throw new Error("401 Unauthorized. Check your JWT token.");
        }

        if (response.status === 403) {
            throw new Error(
                `403 Forbidden. Access denied. ${details}`
            );
        }

        throw new Error(
            `HTTP ${response.status}: ${details || response.statusText}`
        );
    }

    return data;
}

/* ---------------- API target configuration ---------------- */

function updateTargetTypeControls() {
    const targetType = element("targetType")?.value;
    const checkbox = element("authorizedToTest");

    if (!checkbox) return;

    const external = targetType === "EXTERNAL";

    checkbox.disabled = !external;

    if (!external) {
        checkbox.checked = false;
    }
}

async function loadTargets() {
    setMessage("targetMessage", "Loading registered targets...");

    try {
        const data = await apiRequest(TARGETS_API);

        registeredTargets = Array.isArray(data) ? data : [];

        const selector = element("targetSelector");
        selector.innerHTML = "";

        const defaultOption = document.createElement("option");
        defaultOption.value = "";
        defaultOption.textContent = "Select a registered API target";
        selector.appendChild(defaultOption);

        registeredTargets.forEach(target => {
            const option = document.createElement("option");
            option.value = target.id;
            option.textContent =
                `${target.targetName} (ID: ${target.id}, ${target.targetType})`;

            selector.appendChild(option);
        });

        setMessage(
            "targetMessage",
            `${registeredTargets.length} registered target(s) loaded.`
        );

        if (registeredTargets.length === 0) {
            setMessage(
                "targetMessage",
                "No registered targets found. Register an API target first."
            );
        }

        updateActionButtons();
    } catch (error) {
        setMessage("targetMessage", error.message, true);
    }
}

async function registerTarget() {
    const targetName = element("targetName").value.trim();
    const targetType = element("targetType").value;
    const baseUrl = element("baseUrl").value.trim();
    const specification = element("specification").value.trim();
    const authorizedToTest = element("authorizedToTest").checked;

    if (!targetName || !baseUrl || !specification) {
        setMessage(
            "specificationMessage",
            "Enter the target name, base URL and OpenAPI specification.",
            true
        );
        return;
    }

    if (analyzedEndpoints.length === 0) {
        setMessage(
            "specificationMessage",
            "Analyze the OpenAPI specification successfully before registering.",
            true
        );
        return;
    }

    if (targetType === "EXTERNAL" && !authorizedToTest) {
        setMessage(
            "specificationMessage",
            "Confirm authorization before registering an external API.",
            true
        );
        return;
    }

    const button = element("registerTargetButton");
    button.disabled = true;
    button.textContent = "Registering...";

    try {
        const result = await apiRequest(TARGETS_API, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                targetName,
                targetType,
                baseUrl,
                specification,
                authorizedToTest
            })
        });

        setMessage(
            "specificationMessage",
            `Target registered successfully. Target ID: ${result.id}`
        );

        await loadTargets();

        if (result.id != null) {
            element("targetSelector").value = String(result.id);
            handleTargetSelection();
        }
    } catch (error) {
        setMessage("specificationMessage", error.message, true);
    } finally {
        button.textContent = "Register API Target";
        updateActionButtons();
    }
}

function handleTargetSelection() {
    const targetId = element("targetSelector").value;

    selectedTarget = registeredTargets.find(
        target => String(target.id) === String(targetId)
    ) || null;

    const details = element("targetDetails");

    if (!selectedTarget) {
        details.textContent = "No target selected.";
        setMessage("targetMessage", "Select a registered target.");
    } else {
        details.innerHTML = `
            <p><strong>Target ID:</strong> ${escapeHtml(selectedTarget.id)}</p>
            <p><strong>Name:</strong> ${escapeHtml(selectedTarget.targetName)}</p>
            <p><strong>Type:</strong> ${escapeHtml(selectedTarget.targetType)}</p>
            <p><strong>Base URL:</strong> ${escapeHtml(selectedTarget.baseUrl)}</p>
        `;

        setMessage(
            "targetMessage",
            `Selected ${selectedTarget.targetName}.`
        );
    }

    updateActionButtons();
    renderDashboard();
}

/* ---------------- OpenAPI specification analysis ---------------- */

async function readSpecificationFile() {
    const file = element("specificationFile").files[0];

    if (!file) return;

    try {
        const content = await file.text();
        element("specification").value = content;

        setMessage(
            "specificationMessage",
            `${file.name} loaded. Click Analyze Specification.`
        );
    } catch (error) {
        setMessage(
            "specificationMessage",
            `Could not read file: ${error.message}`,
            true
        );
    }
}

async function analyzeSpecification() {
    const specification = element("specification").value.trim();

    if (!specification) {
        setMessage(
            "specificationMessage",
            "Paste or upload an OpenAPI JSON/YAML specification first.",
            true
        );
        return;
    }

    const button = element("analyzeSpecificationButton");
    button.disabled = true;
    button.textContent = "Analyzing...";

    try {
        const data = await apiRequest(SPECIFICATION_API, {
            method: "POST",
            headers: {
                "Content-Type": "text/plain;charset=UTF-8"
            },
            body: specification
        });

        analyzedEndpoints = Array.isArray(data.endpoints)
            ? data.endpoints
            : [];

        renderAnalyzedEndpoints();

        setMessage(
            "specificationMessage",
            `Specification analyzed successfully. ${data.totalEndpoints ?? analyzedEndpoints.length} endpoint(s) found.`
        );

        element("registerTargetButton").disabled =
            analyzedEndpoints.length === 0;

    } catch (error) {
        analyzedEndpoints = [];
        renderAnalyzedEndpoints();

        element("registerTargetButton").disabled = true;

        setMessage("specificationMessage", error.message, true);
    } finally {
        button.disabled = false;
        button.textContent = "Analyze Specification";
    }

    updateActionButtons();
}

function renderAnalyzedEndpoints() {
    const table = element("endpointsTable");
    const selector = element("endpointSelector");

    table.innerHTML = "";
    selector.innerHTML = "";

    if (analyzedEndpoints.length === 0) {
        table.innerHTML =
            '<tr><td colspan="4">No endpoints analyzed yet.</td></tr>';

        selector.innerHTML =
            '<option value="">Analyze a specification first</option>';

        return;
    }

    const defaultOption = document.createElement("option");
    defaultOption.value = "";
    defaultOption.textContent = "Select an analyzed endpoint";
    selector.appendChild(defaultOption);

    analyzedEndpoints.forEach((endpoint, index) => {
        const row = document.createElement("tr");

        row.innerHTML = `
            <td>${escapeHtml(endpoint.path)}</td>
            <td>${escapeHtml(endpoint.method)}</td>
            <td>${escapeHtml(endpoint.operation || "-")}</td>
            <td>${endpoint.securityCritical ? "Yes" : "No"}</td>
        `;

        table.appendChild(row);

        const option = document.createElement("option");
        option.value = String(index);
        option.textContent =
            `${endpoint.method} ${endpoint.path}`;

        selector.appendChild(option);
    });
}

/* ---------------- Vulnerability testing ---------------- */

function getSelectedEndpoint() {
    const index = element("endpointSelector").value;

    if (index === "") return null;

    return analyzedEndpoints[Number(index)] || null;
}

async function runVulnerabilityTests() {
    if (!selectedTarget) {
        setMessage("vulnerabilityMessage", "Select a target first.", true);
        return;
    }

    const endpoint = getSelectedEndpoint();

    if (!endpoint) {
        setMessage(
            "vulnerabilityMessage",
            "Select an analyzed endpoint first.",
            true
        );
        return;
    }

    const button = element("runVulnerabilityButton");
    button.disabled = true;
    button.textContent = "Testing...";

    setMessage(
        "vulnerabilityMessage",
        `Testing ${endpoint.method} ${endpoint.path}...`
    );

    try {
        const url =
            `${VULNERABILITY_API}?targetId=${encodeURIComponent(selectedTarget.id)}`;

        const results = await apiRequest(url, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                path: endpoint.path,
                method: endpoint.method,
                operation: endpoint.operation,
                securityCritical: endpoint.securityCritical
            })
        });

        renderVulnerabilityResults(results);

        setMessage(
            "vulnerabilityMessage",
            `Vulnerability testing completed for target ID ${selectedTarget.id}.`
        );

        await loadTraffic();
    } catch (error) {
        setMessage("vulnerabilityMessage", error.message, true);
    } finally {
        button.textContent = "Run Vulnerability Tests";
        updateActionButtons();
    }
}

function renderVulnerabilityResults(results) {
    const container = element("vulnerabilityResults");

    if (!Array.isArray(results) || results.length === 0) {
        container.textContent = "No vulnerability test results returned.";
        return;
    }

    const table = document.createElement("table");
    table.innerHTML = `
        <thead>
            <tr>
                <th>Endpoint</th>
                <th>Method</th>
                <th>Vulnerability</th>
                <th>HTTP Status</th>
                <th>Result</th>
                <th>Message</th>
            </tr>
        </thead>
        <tbody></tbody>
    `;

    const tbody = table.querySelector("tbody");

    results.forEach(result => {
        const row = document.createElement("tr");

        row.innerHTML = `
            <td>${escapeHtml(result.endpoint)}</td>
            <td>${escapeHtml(result.method)}</td>
            <td>${escapeHtml(result.vulnerabilityType)}</td>
            <td>${escapeHtml(result.statusCode)}</td>
            <td>${escapeHtml(result.result)}</td>
            <td>${escapeHtml(result.message)}</td>
        `;

        tbody.appendChild(row);
    });

    container.replaceChildren(table);
}

/* ---------------- Stateful execution ---------------- */

async function runStatefulExecution() {
    if (!selectedTarget) {
        setMessage("statefulMessage", "Select a target first.", true);
        return;
    }

    const button = element("runStatefulButton");
    button.disabled = true;
    button.textContent = "Executing...";

    setMessage(
        "statefulMessage",
        `Executing stateful sequence for ${selectedTarget.targetName}...`
    );

    try {
        const url =
            `${STATEFUL_API}?targetId=${encodeURIComponent(selectedTarget.id)}`;

        const data = await apiRequest(url, {
            method: "POST"
        });

        renderStatefulResults(data);

        setMessage(
            "statefulMessage",
            `Stateful sequence completed. ${data.sequenceSize} step(s) executed.`
        );

        await loadTraffic();
    } catch (error) {
        setMessage("statefulMessage", error.message, true);
    } finally {
        button.textContent = "Execute Stateful Sequence";
        updateActionButtons();
    }
}

function renderStatefulResults(data) {
    const container = element("statefulResults");
    const results = data.results || [];

    if (!Array.isArray(results) || results.length === 0) {
        container.textContent = "No stateful execution results returned.";
        return;
    }

    const table = document.createElement("table");

    table.innerHTML = `
        <thead>
            <tr>
                <th>Step</th>
                <th>Endpoint</th>
                <th>Method</th>
                <th>HTTP Status</th>
                <th>Response</th>
            </tr>
        </thead>
        <tbody></tbody>
    `;

    const tbody = table.querySelector("tbody");

    results.forEach((result, index) => {
        const row = document.createElement("tr");

        const response = result.responseBody
            ?? result.response
            ?? result.message
            ?? "-";

        row.innerHTML = `
            <td>${index + 1}</td>
            <td>${escapeHtml(result.endpoint)}</td>
            <td>${escapeHtml(result.method)}</td>
            <td>${escapeHtml(result.statusCode)}</td>
            <td>${escapeHtml(
                typeof response === "object"
                    ? JSON.stringify(response)
                    : response
            )}</td>
        `;

        tbody.appendChild(row);
    });

    container.replaceChildren(table);
}

/* ---------------- Traffic field helpers ---------------- */

function getField(record, camelName, snakeName) {
    return record?.[camelName] ?? record?.[snakeName] ?? null;
}

function getThreat(record) {
    return getField(record, "threatType", "threat_type")
        || "NORMAL";
}

function getMlPrediction(record) {
    return getField(record, "mlPrediction", "ml_prediction")
        || "N/A";
}

function getStatus(record) {
    return Number(getField(record, "statusCode", "status_code") ?? 0);
}

function getRisk(record) {
    return Number(getField(record, "riskScore", "risk_score") ?? 0);
}

function getDirection(record) {
    return getField(record, "trafficDirection", "traffic_direction")
        || "INBOUND";
}

function getTargetId(record) {
    return getField(record, "targetId", "target_id");
}

function getTargetType(record) {
    return getField(record, "targetType", "target_type")
        || "N/A";
}

function getTrafficId(record) {
    return getField(record, "id", "id") ?? "-";
}

function isThreat(record) {
    const threat = String(getThreat(record)).toUpperCase();

    return threat !== "NORMAL"
        && threat !== "NULL"
        && threat !== "NONE"
        && threat !== "OUTBOUND_API_TEST"
        && threat !== "";
}

function isBlocked(record) {
    return getStatus(record) === 403 && isThreat(record);
}

function isHighRisk(record) {
    return getRisk(record) >= 8 && isThreat(record);
}

function getSeverity(record) {
    const score = getRisk(record);

    if (score >= 8) return "HIGH";
    if (score >= 5) return "MEDIUM";
    if (score > 0) return "LOW";

    return "INFORMATIONAL";
}

function displayValue(value) {
    return value === null || value === undefined || value === ""
        ? "-"
        : String(value);
}

/* ---------------- Traffic filtering and rendering ---------------- */

function getFilteredTrafficRecords() {
    const threatFilter = element("threatFilter").value;
    const directionFilter = element("directionFilter").value;

    return latestRecords.filter(record => {
        const threat = getThreat(record);
        const direction = getDirection(record);

        const threatMatches =
            threatFilter === "ALL"
            || (
                threatFilter === "NORMAL"
                    ? !isThreat(record)
                    : threat === threatFilter
            );

        const directionMatches =
            directionFilter === "ALL"
            || direction === directionFilter;

        return threatMatches && directionMatches;
    });
}

function renderTraffic() {
    const table = element("trafficTable");
    const records = getFilteredTrafficRecords();

    table.innerHTML = "";

    if (records.length === 0) {
        table.innerHTML =
            '<tr><td colspan="10">No matching traffic records.</td></tr>';
        return;
    }

    // Sort by traffic ID: newest records first.
    const newestRecords = [...records].sort((a, b) => {
        return Number(getTrafficId(b)) - Number(getTrafficId(a));
    });

    // Display only the latest 200 records.
    newestRecords.slice(0, 200).forEach(record => {
        const row = document.createElement("tr");

        row.innerHTML = `
            <td>${escapeHtml(getTrafficId(record))}</td>
            <td>${escapeHtml(getDirection(record))}</td>
            <td>${escapeHtml(displayValue(getTargetId(record)))}</td>
            <td>${escapeHtml(getTargetType(record))}</td>
            <td>${escapeHtml(getField(record, "endpoint", "endpoint"))}</td>
            <td>${escapeHtml(getField(record, "method", "method"))}</td>
            <td>${escapeHtml(getStatus(record))}</td>
            <td>${escapeHtml(getThreat(record))}</td>
            <td>${escapeHtml(getRisk(record))}</td>
            <td>${escapeHtml(getMlPrediction(record))}</td>
        `;

        table.appendChild(row);
    });
}

function renderAlerts() {
    const table = element("alertsTable");

    const alerts = latestRecords
        .filter(isThreat)
        .sort((a, b) => getRisk(b) - getRisk(a));

    table.innerHTML = "";

    element("alertCount").textContent =
        `${alerts.length} alerts`;

    if (alerts.length === 0) {
        table.innerHTML =
            '<tr><td colspan="6">No detected threats found.</td></tr>';

        setMessage("alertMessage", "No confirmed threat records found.");
        return;
    }

    alerts.slice(0, 100).forEach(record => {
        const row = document.createElement("tr");

        row.innerHTML = `
            <td>${escapeHtml(getTrafficId(record))}</td>
            <td>${escapeHtml(getThreat(record))}</td>
            <td>${escapeHtml(getField(record, "endpoint", "endpoint"))}</td>
            <td>${escapeHtml(getStatus(record))}</td>
            <td>${escapeHtml(getRisk(record))}</td>
            <td>${escapeHtml(getSeverity(record))}</td>
        `;

        table.appendChild(row);
    });

    setMessage(
        "alertMessage",
        `${alerts.length} threat record(s) identified from traffic data.`
    );
}

/* ---------------- Summary and report ---------------- */

function getReportRecords() {
    if (!selectedTarget) {
        return latestRecords;
    }

    /*
     * Outbound records carry targetId.
     * Existing inbound records may have no targetId, so they
     * must not be incorrectly assigned to the selected target.
     */
    return latestRecords.filter(record =>
        getDirection(record) === "OUTBOUND"
        && String(getTargetId(record)) === String(selectedTarget.id)
    );
}

function renderReport() {
    const records = getReportRecords();
    const threats = records.filter(isThreat);
    const blocked = records.filter(isBlocked);
    const highRisk = records.filter(isHighRisk);

    const scope = selectedTarget
        ? `${selectedTarget.targetName} (Target ID: ${selectedTarget.id}) — outbound test traffic only`
        : "All available traffic records";

    element("reportSummary").innerHTML = `
        <p><strong>Report Scope:</strong> ${escapeHtml(scope)}</p>
        <p><strong>Total Records:</strong> ${records.length}</p>
        <p><strong>Detected Threat Records:</strong> ${threats.length}</p>
        <p><strong>Blocked Requests:</strong> ${blocked.length}</p>
        <p><strong>High-Risk Events:</strong> ${highRisk.length}</p>
        <p><strong>Generated:</strong> ${new Date().toLocaleString()}</p>
        <p class="hint">
            ML predictions are shown separately and are not counted as confirmed threats.
            Inbound records without a target ID are not attributed to an external target.
        </p>
    `;

    element("downloadReportButton").disabled = records.length === 0;

    setMessage(
        "reportMessage",
        records.length
            ? "Security report is ready."
            : "No records are available for the selected report scope."
    );
}

function renderDashboard() {
    const records = latestRecords;
    const threats = records.filter(isThreat);
    const blocked = records.filter(isBlocked);
    const highRisk = records.filter(isHighRisk);

    element("totalRecords").textContent = records.length;
    element("threatCount").textContent = threats.length;
    element("blockedCount").textContent = blocked.length;
    element("highRiskCount").textContent = highRisk.length;

    renderTraffic();
    renderAlerts();
    renderReport();
}

/* ---------------- Load monitoring data ---------------- */

async function loadTraffic() {
    if (!getToken()) {
        setMessage(
            "message",
            "Enter your JWT access token before loading protected traffic.",
            true
        );
        setConnectionStatus("Token required");
        return;
    }

    setMessage("message", "Loading traffic records...");
    setConnectionStatus("Connecting...");

    try {
        const data = await apiRequest(TRAFFIC_API);

        if (Array.isArray(data)) {
            latestRecords = data;
        } else if (Array.isArray(data?.content)) {
            latestRecords = data.content;
        } else if (Array.isArray(data?.records)) {
            latestRecords = data.records;
        } else {
            throw new Error("Unexpected traffic API response format.");
        }

        setConnectionStatus("Connected", true);

        setMessage(
            "message",
            `${latestRecords.length} traffic record(s) loaded successfully.`
        );

        renderDashboard();
    } catch (error) {
        setConnectionStatus("Connection failed");

        setMessage("message", error.message, true);
    }
}

/* ---------------- PDF report generation ---------------- */

function createPdfBlob(lines) {
    const safeLines = lines.map(line =>
        String(line)
            .replace(/[^\x20-\x7E]/g, "?")
            .replace(/\\/g, "\\\\")
            .replace(/\(/g, "\\(")
            .replace(/\)/g, "\\)")
    );

    const pageLines = safeLines.slice(0, 48);

    let stream = "BT\n/F1 10 Tf\n50 790 Td\n";

    pageLines.forEach((line, index) => {
        if (index > 0) {
            stream += "0 -15 Td\n";
        }

        stream += `(${line}) Tj\n`;
    });

    stream += "ET";

    const objects = [
        "<< /Type /Catalog /Pages 2 0 R >>",
        "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        `<< /Length ${stream.length} >>\nstream\n${stream}\nendstream`
    ];

    let pdf = "%PDF-1.4\n";
    const offsets = [0];

    objects.forEach((object, index) => {
        offsets.push(pdf.length);
        pdf += `${index + 1} 0 obj\n${object}\nendobj\n`;
    });

    const xrefOffset = pdf.length;

    pdf += `xref\n0 ${objects.length + 1}\n`;
    pdf += "0000000000 65535 f \n";

    for (let i = 1; i < offsets.length; i++) {
        pdf += `${String(offsets[i]).padStart(10, "0")} 00000 n \n`;
    }

    pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\n`;
    pdf += `startxref\n${xrefOffset}\n%%EOF`;

    return new Blob([pdf], { type: "application/pdf" });
}

function downloadSecurityReport() {
    const records = getReportRecords();

    if (records.length === 0) {
        setMessage(
            "reportMessage",
            "No records available to generate the report.",
            true
        );
        return;
    }

    const threats = records.filter(isThreat);
    const blocked = records.filter(isBlocked);
    const highRisk = records.filter(isHighRisk);

    const scope = selectedTarget
        ? `${selectedTarget.targetName} (ID ${selectedTarget.id})`
        : "All traffic records";

    const lines = [
        "VOAPI2+ SECURITY REPORT",
        "==========================================",
        `Report Scope: ${scope}`,
        `Generated: ${new Date().toLocaleString()}`,
        "",
        `Total Traffic Records: ${records.length}`,
        `Detected Threat Records: ${threats.length}`,
        `Blocked Requests: ${blocked.length}`,
        `High-Risk Events: ${highRisk.length}`,
        "",
        "THREAT DETAILS",
        "=========================================="
    ];

    threats.slice(0, 30).forEach(record => {
        lines.push(
            `ID: ${getTrafficId(record)} | Threat: ${getThreat(record)}`
        );
        lines.push(
            `Endpoint: ${getField(record, "endpoint", "endpoint")}`
        );
        lines.push(
            `Status: ${getStatus(record)} | Risk: ${getRisk(record)}`
        );
        lines.push("");
    });

    lines.push(
        "Note: ML predictions are separate from confirmed threat records."
    );

    lines.push(
        "Inbound records without a target ID are not attributed to an external target."
    );

    const blob = createPdfBlob(lines);
    const url = URL.createObjectURL(blob);

    const link = document.createElement("a");
    link.href = url;
    link.download = "VOAPI2_Security_Report.pdf";

    document.body.appendChild(link);
    link.click();
    link.remove();

    URL.revokeObjectURL(url);

    setMessage("reportMessage", "Security report downloaded.");
}

/* ---------------- Button availability ---------------- */

function updateActionButtons() {
    const hasTarget = Boolean(selectedTarget);
    const hasEndpoint = Boolean(getSelectedEndpoint());

    if (element("runVulnerabilityButton")) {
        element("runVulnerabilityButton").disabled =
            !hasTarget || !hasEndpoint;
    }

    if (element("runStatefulButton")) {
        element("runStatefulButton").disabled = !hasTarget;
    }

    if (element("registerTargetButton")) {
        element("registerTargetButton").disabled =
            analyzedEndpoints.length === 0;
    }
}

/* ---------------- Event listeners ---------------- */

element("targetType").addEventListener(
    "change",
    updateTargetTypeControls
);

element("specificationFile").addEventListener(
    "change",
    readSpecificationFile
);

element("analyzeSpecificationButton").addEventListener(
    "click",
    analyzeSpecification
);

element("registerTargetButton").addEventListener(
    "click",
    registerTarget
);

element("loadTargetsButton").addEventListener(
    "click",
    loadTargets
);

element("targetSelector").addEventListener(
    "change",
    handleTargetSelection
);

element("endpointSelector").addEventListener(
    "change",
    updateActionButtons
);

element("runVulnerabilityButton").addEventListener(
    "click",
    runVulnerabilityTests
);

element("runStatefulButton").addEventListener(
    "click",
    runStatefulExecution
);

element("refreshButton").addEventListener(
    "click",
    loadTraffic
);

element("threatFilter").addEventListener(
    "change",
    renderTraffic
);

element("directionFilter").addEventListener(
    "change",
    renderTraffic
);

element("downloadReportButton").addEventListener(
    "click",
    downloadSecurityReport
);

element("jwtToken").addEventListener("input", () => {
    setMessage(
        "authMessage",
        getToken()
            ? "JWT token entered for this dashboard session."
            : "Enter your JWT token to access protected operations."
    );
});

/* ---------------- Initial page setup ---------------- */

updateTargetTypeControls();
updateActionButtons();
setConnectionStatus("Not connected");
