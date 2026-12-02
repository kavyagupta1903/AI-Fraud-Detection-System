<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Fraud Intelligence Analytics &amp; Risk Heatmap | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
</head>
<body class="fg-app">

<c:set var="activeNav" value="analytics"/>
<div class="fg-shell">
    <%@ include file="/WEB-INF/fragments/admin-sidebar.jspf" %>

    <div class="fg-main-wrap">
        <header class="fg-topbar">
            <div class="d-flex align-items-center gap-3">
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-none d-lg-inline-flex" id="fgSidebarToggle"><i class="bi bi-layout-sidebar-inset"></i></button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-lg-none" id="fgMobileMenuBtn"><i class="bi bi-list fs-5"></i></button>
                <div>
                    <h1 class="h6 fw-bold text-dark mb-0">Fraud Intelligence Analytics &amp; Risk Heatmap</h1>
                    <div class="small text-muted">SQL-backed trends, regional concentration, device risk &amp; rule hits</div>
                </div>
            </div>
            <div class="d-flex gap-2">
                <a href="${pageContext.request.contextPath}/export/transactions" class="fg-btn fg-btn-outline fg-btn-sm">
                    <i class="bi bi-download"></i> Export CSV
                </a>
                <a href="${pageContext.request.contextPath}/admin/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">
                    <i class="bi bi-arrow-left"></i> Overview
                </a>
            </div>
        </header>

        <main class="container-fluid px-4 py-4 fg-fade-in">
            <!-- Date Range Filter Bar -->
            <div class="fg-card mb-4">
                <div class="fg-card-body py-3">
                    <form action="${pageContext.request.contextPath}/admin/analytics" method="GET" class="row g-2 align-items-end">
                        <div class="col-md-3">
                            <label class="fg-label">Start Date</label>
                            <input type="date" name="startDate" class="form-control form-control-sm fg-input" value="<c:out value='${startDate}'/>">
                        </div>
                        <div class="col-md-3">
                            <label class="fg-label">End Date</label>
                            <input type="date" name="endDate" class="form-control form-control-sm fg-input" value="<c:out value='${endDate}'/>">
                        </div>
                        <div class="col-md-3 d-flex gap-2">
                            <button type="submit" class="fg-btn fg-btn-primary fg-btn-sm">Apply Date Range</button>
                            <a href="${pageContext.request.contextPath}/admin/analytics" class="fg-btn fg-btn-soft fg-btn-sm">All Dates</a>
                        </div>
                        <div class="col-md-3 text-md-end small text-muted fg-mono">
                            Transactions: <strong>${analytics.totalCount}</strong> &bull; Fraud Rate: <strong class="text-danger">${analytics.fraudRatePct}</strong> &bull; FP: <strong>${analytics.falsePositives}</strong>
                        </div>
                    </form>
                </div>
            </div>

            <!-- Geographical Risk Heatmap & Regional Concentration -->
            <div class="row g-4 mb-4">
                <div class="col-lg-7">
                    <div class="fg-card h-100">
                        <div class="fg-card-header">
                            <h2 class="h6 fw-bold mb-0"><i class="bi bi-geo-alt-fill text-danger me-2"></i>Geographical Fraud Risk Heatmap</h2>
                            <span class="fg-badge fg-badge-blocked">Real Location Coordinates</span>
                        </div>
                        <div class="fg-card-body p-0">
                            <div id="geoRiskMap" style="height: 330px; width: 100%; background: #e2e8f0;"></div>
                        </div>
                    </div>
                </div>
                <div class="col-lg-5">
                    <div class="fg-card h-100">
                        <div class="fg-card-header">
                            <h2 class="h6 fw-bold mb-0">Fraud Concentration by Region</h2>
                            <span class="small text-muted">SQL Aggregation</span>
                        </div>
                        <div class="table-responsive" style="max-height: 330px; overflow-y: auto;">
                            <table class="table fg-table">
                                <thead><tr><th>Location</th><th>Tx</th><th>Flagged</th><th>Avg Risk</th><th>Volume</th></tr></thead>
                                <tbody>
                                <c:forEach var="reg" items="${analytics.regionStats}">
                                    <tr class="geo-region-row"
                                        data-loc="${reg.location}"
                                        data-lat="${reg.lat}"
                                        data-lon="${reg.lon}"
                                        data-tx="${reg.txCount}"
                                        data-flagged="${reg.flaggedCount}"
                                        data-risk="${reg.avgRisk}">
                                        <td class="fw-semibold text-dark"><c:out value="${reg.location}"/></td>
                                        <td class="fg-mono">${reg.txCount}</td>
                                        <td class="fg-mono text-danger fw-bold">${reg.flaggedCount}</td>
                                        <td class="fg-mono"><fmt:formatNumber value="${reg.avgRisk}" pattern="0.00"/></td>
                                        <td class="fg-mono small">$<fmt:formatNumber value="${reg.totalVolume}" pattern="#,##0"/></td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Charts Row: Fraud Trends, Risk Score Distribution, Type Breakdown -->
            <div class="row g-4 mb-4">
                <div class="col-lg-4">
                    <div class="fg-card h-100">
                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Daily Volume &amp; Fraud Trends</h3></div>
                        <div class="fg-card-body"><div style="height: 230px;"><canvas id="anTrendChart"></canvas></div></div>
                    </div>
                </div>
                <div class="col-lg-4">
                    <div class="fg-card h-100">
                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Risk Score Distribution</h3></div>
                        <div class="fg-card-body"><div style="height: 230px;"><canvas id="anRiskChart"></canvas></div></div>
                    </div>
                </div>
                <div class="col-lg-4">
                    <div class="fg-card h-100">
                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Fraud by Payment Type</h3></div>
                        <div class="fg-card-body"><div style="height: 230px;"><canvas id="anTypeChart"></canvas></div></div>
                    </div>
                </div>
            </div>

            <!-- Suspicious Devices & Most Triggered Rules -->
            <div class="row g-4">
                <div class="col-lg-6">
                    <div class="fg-card h-100">
                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Most Suspicious Devices</h3></div>
                        <div class="table-responsive">
                            <table class="table fg-table">
                                <thead><tr><th>Device Fingerprint</th><th>Browser</th><th>Tx</th><th>Flagged</th><th>Avg Risk</th></tr></thead>
                                <tbody>
                                <c:forEach var="dev" items="${analytics.suspiciousDevices}">
                                    <tr>
                                        <td class="fg-mono small fw-semibold text-dark"><c:out value="${dev.deviceFingerprint}"/></td>
                                        <td class="small text-truncate" style="max-width: 140px;"><c:out value="${dev.browserInfo}"/></td>
                                        <td class="fg-mono">${dev.txCount}</td>
                                        <td class="fg-mono text-danger fw-bold">${dev.flaggedCount}</td>
                                        <td class="fg-mono"><fmt:formatNumber value="${dev.avgRisk}" pattern="0.00"/></td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>

                <div class="col-lg-6">
                    <div class="fg-card h-100">
                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Most Frequently Triggered Rules</h3></div>
                        <div class="table-responsive">
                            <table class="table fg-table">
                                <thead><tr><th>Rule Code</th><th>Name</th><th>Type</th><th>Trigger Count</th></tr></thead>
                                <tbody>
                                <c:forEach var="rule" items="${analytics.topRules}">
                                    <tr>
                                        <td class="fg-mono small text-primary fw-semibold"><c:out value="${rule.ruleCode}"/></td>
                                        <td class="small text-dark"><c:out value="${rule.ruleName}"/></td>
                                        <td><span class="fg-badge fg-badge-info">${rule.ruleType}</span></td>
                                        <td class="fg-mono fw-bold text-dark">${rule.triggerCount}</td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>

            <%-- Hidden real dataset rows for Chart.js hydration --%>
            <div class="d-none" id="anTxDataset">
                <c:forEach var="t" items="${analytics.transactions}">
                    <span class="an-tx" data-day="<fmt:formatDate value='${t.timestamp}' pattern='yyyy-MM-dd'/>" data-risk="${t.riskScore}" data-status="${t.status}" data-amount="${t.amount}"></span>
                </c:forEach>
                <c:forEach var="tp" items="${analytics.typeStats}">
                    <span class="an-type" data-type="${tp.type}" data-tx="${tp.txCount}" data-flagged="${tp.flaggedCount}"></span>
                </c:forEach>
            </div>
        </main>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
<script>
    // 1. Initialize Leaflet Geo Risk Heatmap from real SQL coordinates
    (function initGeoMap() {
        const mapEl = document.getElementById("geoRiskMap");
        if (!mapEl || typeof L === "undefined") {
            if (mapEl) mapEl.innerHTML = '<div class="p-4 text-center text-muted small">Interactive map tiles unavailable offline; see regional aggregation table.</div>';
            return;
        }
        const map = L.map("geoRiskMap").setView([25.0, 10.0], 2);
        L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
            attribution: "&copy; OpenStreetMap contributors",
            maxZoom: 18
        }).addTo(map);

        document.querySelectorAll(".geo-region-row").forEach(row => {
            const lat = parseFloat(row.dataset.lat);
            const lon = parseFloat(row.dataset.lon);
            if (isNaN(lat) || isNaN(lon)) return;
            const risk = parseFloat(row.dataset.risk) || 0;
            const flagged = parseInt(row.dataset.flagged, 10) || 0;
            const tx = parseInt(row.dataset.tx, 10) || 1;
            const color = risk >= 0.70 || flagged > 0 ? "#dc2626" : (risk >= 0.30 ? "#d97706" : "#059669");

            L.circleMarker([lat, lon], {
                radius: Math.min(28, 8 + tx * 2 + flagged * 3),
                color: color,
                fillColor: color,
                fillOpacity: 0.48,
                weight: 2
            }).addTo(map).bindPopup(
                "<strong>" + row.dataset.loc + "</strong><br>Transactions: " + tx +
                "<br>Flagged/Blocked: " + flagged + "<br>Avg Risk: " + risk.toFixed(2)
            );
        });
    })();

    // 2. Charts hydrated strictly from database rows
    const anTxs = Array.from(document.querySelectorAll(".an-tx"));
    const byDay = {};
    const riskBins = [0, 0, 0, 0];
    anTxs.forEach(el => {
        const d = el.dataset.day || "Unknown";
        const r = parseFloat(el.dataset.risk) || 0;
        const s = el.dataset.status;
        if (!byDay[d]) byDay[d] = { total: 0, flagged: 0 };
        byDay[d].total++;
        if (s === "REVIEW" || s === "BLOCKED") byDay[d].flagged++;

        if (r < 0.30) riskBins[0]++;
        else if (r < 0.70) riskBins[1]++;
        else if (r < 0.90) riskBins[2]++;
        else riskBins[3]++;
    });

    const dayLabels = Object.keys(byDay).sort();
    new Chart(document.getElementById("anTrendChart"), {
        type: "line",
        data: {
            labels: dayLabels.length ? dayLabels : ["No Data"],
            datasets: [
                { label: "Total Tx", data: dayLabels.length ? dayLabels.map(d => byDay[d].total) : [0], borderColor: "#2563eb", tension: 0.3 },
                { label: "Flagged / Blocked", data: dayLabels.length ? dayLabels.map(d => byDay[d].flagged) : [0], borderColor: "#dc2626", tension: 0.3 }
            ]
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } }
    });

    new Chart(document.getElementById("anRiskChart"), {
        type: "bar",
        data: {
            labels: ["0-0.29", "0.30-0.69", "0.70-0.89", "0.90-1.0"],
            datasets: [{ label: "Count", data: riskBins, backgroundColor: ["#059669", "#2563eb", "#d97706", "#dc2626"], borderRadius: 5 }]
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } }
    });

    const typeEls = Array.from(document.querySelectorAll(".an-type"));
    new Chart(document.getElementById("anTypeChart"), {
        type: "bar",
        data: {
            labels: typeEls.map(e => e.dataset.type),
            datasets: [
                { label: "Total", data: typeEls.map(e => parseInt(e.dataset.tx, 10) || 0), backgroundColor: "#2563eb", borderRadius: 5 },
                { label: "Flagged/Blocked", data: typeEls.map(e => parseInt(e.dataset.flagged, 10) || 0), backgroundColor: "#dc2626", borderRadius: 5 }
            ]
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } }
    });
</script>
</body>
</html>
