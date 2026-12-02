<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Fraud Intelligence Overview | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
</head>
<body class="fg-app">

<c:set var="activeNav" value="overview"/>
<c:set var="flaggedAndBlocked" value="${metrics.totalFlagged + metrics.totalBlocked}"/>
<c:set var="detectionRate" value="${metrics.totalProcessed > 0 ? (flaggedAndBlocked * 100.0) / metrics.totalProcessed : 0.0}"/>

<div class="fg-shell">
    <%@ include file="/WEB-INF/fragments/admin-sidebar.jspf" %>

    <div class="fg-main-wrap">
        <header class="fg-topbar">
            <div class="d-flex align-items-center gap-3">
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-none d-lg-inline-flex" id="fgSidebarToggle" title="Collapse or expand sidebar">
                    <i class="bi bi-layout-sidebar-inset"></i>
                </button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-lg-none" id="fgMobileMenuBtn" title="Open navigation">
                    <i class="bi bi-list fs-5"></i>
                </button>
                <div>
                    <h1 class="h6 fw-bold text-dark mb-0">Fraud Intelligence Overview</h1>
                    <div class="small text-muted d-none d-sm-block">Real-time monitoring, system health &amp; governance</div>
                </div>
            </div>

            <div class="d-flex align-items-center gap-2">
                <span class="fg-live-pill d-none d-md-inline-flex">
                    <span class="fg-pulse-dot"></span>
                    <span>Engine: <strong class="fg-mono">${metrics.activeEngine}</strong></span>
                </span>

                <div class="input-group input-group-sm d-none d-xl-flex" style="width: 210px;">
                    <span class="input-group-text bg-white text-muted"><i class="bi bi-search"></i></span>
                    <input type="text" id="topbarQuickSearch" class="form-control" placeholder="Search TX ID, user, city...">
                </div>

                <a href="${pageContext.request.contextPath}/alerts" class="fg-btn fg-btn-soft fg-btn-sm position-relative" title="Alert Notification Center">
                    <i class="bi bi-bell"></i>
                    <c:if test="${metrics.priorityAlertsCount > 0}">
                        <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">${metrics.priorityAlertsCount}</span>
                    </c:if>
                </a>

                <div class="dropdown">
                    <button class="fg-btn fg-btn-outline fg-btn-sm dropdown-toggle" type="button" data-bs-toggle="dropdown">
                        <i class="bi bi-person-circle text-primary"></i>
                        <span class="d-none d-sm-inline"><c:out value="${sessionScope.username}"/></span>
                    </button>
                    <ul class="dropdown-menu dropdown-menu-end shadow-sm border">
                        <li class="px-3 py-2 border-bottom">
                            <div class="small fw-bold text-dark"><c:out value="${sessionScope.username}"/></div>
                            <div class="fg-mono text-muted" style="font-size: 0.72rem;">Administrator</div>
                        </li>
                        <li><a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/admin/investigation"><i class="bi bi-search-heart me-2 text-primary"></i>Investigation Workspace</a></li>
                        <li><a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/admin/analytics"><i class="bi bi-globe-americas me-2 text-info"></i>Analytics &amp; Heatmap</a></li>
                        <li><a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/user/dashboard"><i class="bi bi-arrow-repeat me-2 text-secondary"></i>Switch to Member View</a></li>
                        <li><hr class="dropdown-divider my-1"></li>
                        <li><a class="dropdown-item small py-2 text-danger" href="${pageContext.request.contextPath}/logout"><i class="bi bi-box-arrow-right me-2"></i>Sign Out</a></li>
                    </ul>
                </div>
            </div>
        </header>

        <main class="container-fluid px-4 py-4 fg-fade-in">

            <c:if test="${not empty sessionScope.flashSuccess}">
                <div class="alert alert-success alert-dismissible fade show d-flex align-items-center gap-2 rounded-3 mb-4" role="alert">
                    <i class="bi bi-check-circle-fill"></i>
                    <span id="fgFlashSuccessText"><c:out value="${sessionScope.flashSuccess}"/></span>
                    <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                </div>
                <script>document.addEventListener("DOMContentLoaded", function(){ var el = document.getElementById("fgFlashSuccessText"); if (el) FraudGuardUI.toast(el.textContent, "success"); });</script>
                <c:remove var="flashSuccess" scope="session"/>
            </c:if>

            <c:if test="${not empty sessionScope.flashError}">
                <div class="alert alert-danger alert-dismissible fade show d-flex align-items-center gap-2 rounded-3 mb-4" role="alert">
                    <i class="bi bi-exclamation-octagon-fill"></i>
                    <span id="fgFlashErrorText"><c:out value="${sessionScope.flashError}"/></span>
                    <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                </div>
                <script>document.addEventListener("DOMContentLoaded", function(){ var el = document.getElementById("fgFlashErrorText"); if (el) FraudGuardUI.toast(el.textContent, "danger"); });</script>
                <c:remove var="flashError" scope="session"/>
            </c:if>

            <!-- SECTION 1: LIVE KPI OVERVIEW & REAL-TIME MONITOR -->
            <section id="overview" class="mb-4">
                <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
                    <div>
                        <span class="fg-overline text-primary">Real-Time Fraud Monitoring</span>
                        <h2 class="h5 fw-bold text-dark mb-0">Live Pipeline KPIs &amp; Telemetry</h2>
                    </div>
                    <div class="d-flex flex-wrap align-items-center gap-2">
                        <span class="fg-badge fg-badge-info" id="sseStatusBadge">
                            <i class="bi bi-activity"></i> SSE Stream Active
                        </span>
                        <a href="${pageContext.request.contextPath}/admin/simulation" class="fg-btn fg-btn-outline fg-btn-sm">
                            <i class="bi bi-flask text-primary"></i> Isolated Lab
                        </a>
                        <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="d-inline fg-loading-form">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="action" value="simulate_traffic">
                            <input type="hidden" name="count" value="50">
                            <button type="submit" class="fg-btn fg-btn-navy fg-btn-sm" data-loading-text="Injecting 50 Tx...">
                                <i class="bi bi-lightning-charge-fill text-warning"></i>
                                <span>Generate Batch Traffic (50 Tx)</span>
                            </button>
                        </form>
                    </div>
                </div>

                <div class="row g-3 mb-3">
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="fg-kpi-card">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <span class="fg-kpi-label">Total Processed</span>
                                <span class="fg-kpi-icon bg-primary bg-opacity-10 text-primary"><i class="bi bi-layers"></i></span>
                            </div>
                            <div class="fg-kpi-value fg-mono" id="mTotalProcessed">${metrics.totalProcessed}</div>
                            <div class="fg-kpi-meta">In-flight: <span class="fg-mono" id="mInFlight">${metrics.inFlightEvaluations}</span></div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="fg-kpi-card">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <span class="fg-kpi-label">Approved</span>
                                <span class="fg-kpi-icon bg-success bg-opacity-10 text-success"><i class="bi bi-check-circle"></i></span>
                            </div>
                            <div class="fg-kpi-value fg-mono text-success" id="mTotalApproved">${metrics.totalApproved}</div>
                            <div class="fg-kpi-meta">Monitored: <span class="fg-mono" id="mTotalMonitored">${metrics.totalMonitored}</span></div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="fg-kpi-card">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <span class="fg-kpi-label">Flagged (Review)</span>
                                <span class="fg-kpi-icon bg-warning bg-opacity-10 text-warning"><i class="bi bi-exclamation-triangle"></i></span>
                            </div>
                            <div class="fg-kpi-value fg-mono text-warning" id="mTotalFlagged">${metrics.totalFlagged}</div>
                            <div class="fg-kpi-meta">Alerts queued: <span class="fg-mono" id="mPriorityAlerts">${metrics.priorityAlertsCount}</span></div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="fg-kpi-card">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <span class="fg-kpi-label">Blocked</span>
                                <span class="fg-kpi-icon bg-danger bg-opacity-10 text-danger"><i class="bi bi-shield-slash"></i></span>
                            </div>
                            <div class="fg-kpi-value fg-mono text-danger" id="mTotalBlocked">${metrics.totalBlocked}</div>
                            <div class="fg-kpi-meta">Halted pre-clearing</div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="fg-kpi-card">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <span class="fg-kpi-label">Detection Rate</span>
                                <span class="fg-kpi-icon bg-info bg-opacity-10 text-info"><i class="bi bi-bullseye"></i></span>
                            </div>
                            <div class="fg-kpi-value fg-mono text-primary" id="mDetectionRate"><fmt:formatNumber value="${detectionRate}" pattern="0.0"/>%</div>
                            <div class="fg-kpi-meta">Accuracy: <span class="fg-mono" id="mAccuracyRate">${metrics.accuracyRate}</span></div>
                        </div>
                    </div>
                    <div class="col-6 col-md-4 col-xl-2">
                        <div class="fg-kpi-card">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <span class="fg-kpi-label">False Positives</span>
                                <span class="fg-kpi-icon bg-secondary bg-opacity-10 text-secondary"><i class="bi bi-arrow-counterclockwise"></i></span>
                            </div>
                            <div class="fg-kpi-value fg-mono" id="mFalsePositives">${metrics.falsePositives}</div>
                            <div class="fg-kpi-meta">Avg Latency: <span class="fg-mono" id="mAvgLatency">${metrics.averageLatencyMs}ms</span></div>
                        </div>
                    </div>
                </div>

                <!-- PHASE 3 REQUIREMENT 12: SYSTEM HEALTH MONITORING PANEL -->
                <div class="fg-navy-panel p-3 px-4">
                    <div class="d-flex flex-wrap justify-content-between align-items-center gap-3">
                        <div class="d-flex align-items-center gap-2">
                            <i class="bi bi-heart-pulse-fill text-info fs-5"></i>
                            <div>
                                <div class="fg-overline" style="color: #93c5fd;">System Health Monitoring</div>
                                <div class="small text-light">Thread pool, bounded queue &amp; Pure JDBC pool telemetry</div>
                            </div>
                        </div>

                        <div class="d-flex flex-wrap gap-4 fg-mono small">
                            <div>
                                <div style="color: #94a3b8; font-size: 0.68rem;">UPTIME</div>
                                <div class="fw-bold text-white" id="hUptime">${metrics.uptimeSeconds}s</div>
                            </div>
                            <div>
                                <div style="color: #94a3b8; font-size: 0.68rem;">WORKERS / IN-FLIGHT</div>
                                <div class="fw-bold text-info"><span id="hWorkers">${metrics.activeWorkerCount}</span> / <span id="hInFlight">${metrics.inFlightEvaluations}</span></div>
                            </div>
                            <div>
                                <div style="color: #94a3b8; font-size: 0.68rem;">QUEUE UTILIZATION</div>
                                <div class="fw-bold text-white"><span id="hQueueDepth">${metrics.queueDepth}</span>/${metrics.queueCapacity} (<span id="hQueuePct">${metrics.queueUtilizationPct}</span>%)</div>
                            </div>
                            <div>
                                <div style="color: #94a3b8; font-size: 0.68rem;">JDBC POOL UTIL</div>
                                <div class="fw-bold text-white"><span id="hDbActive">${metrics.activeDBConnections}</span>/<span id="hDbMax">${metrics.maxDBConnections}</span> (<span id="hDbPct">${metrics.dbPoolUtilizationPct}</span>%)</div>
                            </div>
                            <div>
                                <div style="color: #94a3b8; font-size: 0.68rem;">DB OK / FAIL</div>
                                <div class="fw-bold"><span class="text-success" id="hDbOk">${metrics.successfulDBConnections}</span> / <span class="text-danger" id="hDbFail">${metrics.failedDBOperations}</span></div>
                            </div>
                            <div>
                                <div style="color: #94a3b8; font-size: 0.68rem;">AVG EVAL TIME</div>
                                <div class="fw-bold text-warning" id="hAvgLat">${metrics.averageLatencyMs} ms</div>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- SECTION 2: VISUALIZATIONS (REAL DB + LIVE SSE DATA) -->
            <section class="mb-4">
                <div class="row g-4">
                    <div class="col-lg-8">
                        <div class="fg-card h-100">
                            <div class="fg-card-header">
                                <div>
                                    <h3 class="h6 fw-bold text-dark mb-0">Transaction Volume &amp; Anomaly Trends</h3>
                                    <div class="small text-muted">Computed from persisted transaction records</div>
                                </div>
                                <a href="${pageContext.request.contextPath}/admin/analytics" class="fg-btn fg-btn-soft fg-btn-sm">
                                    Full Analytics &amp; Heatmap <i class="bi bi-arrow-right"></i>
                                </a>
                            </div>
                            <div class="fg-card-body">
                                <div style="height: 240px; position: relative;">
                                    <canvas id="trendChart"></canvas>
                                </div>
                            </div>
                        </div>
                    </div>

                    <div class="col-lg-4">
                        <div class="fg-card h-100">
                            <div class="fg-card-header">
                                <div>
                                    <h3 class="h6 fw-bold text-dark mb-0">Live Classification Breakdown</h3>
                                    <div class="small text-muted">Active session stream counters</div>
                                </div>
                                <span class="fg-badge fg-badge-approved">Live SSE</span>
                            </div>
                            <div class="fg-card-body d-flex flex-column justify-content-between">
                                <div style="height: 195px; position: relative;">
                                    <canvas id="verdictChart"></canvas>
                                </div>
                                <div class="d-flex justify-content-around text-center pt-2 border-top small">
                                    <div><span class="text-success fw-semibold">Approved</span> <span class="fg-mono fw-bold" id="lblApproved">${metrics.totalApproved}</span></div>
                                    <div><span class="text-warning fw-semibold">Review</span> <span class="fg-mono fw-bold" id="lblReview">${metrics.totalFlagged}</span></div>
                                    <div><span class="text-danger fw-semibold">Blocked</span> <span class="fg-mono fw-bold" id="lblBlocked">${metrics.totalBlocked}</span></div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- SECTION 3: ENGINES, WEIGHTS, THRESHOLDS & VELOCITY CONFIG -->
            <section id="engines" class="mb-4">
                <div class="row g-4">
                    <!-- Engine Switcher & Anomaly Feature Weights -->
                    <div class="col-xl-4">
                        <div class="fg-card h-100">
                            <div class="fg-card-header">
                                <div>
                                    <h3 class="h6 fw-bold text-dark mb-0">Detection Engine &amp; Heuristic Weights</h3>
                                    <div class="small text-muted">Weighted statistical anomaly scoring</div>
                                </div>
                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="switch_engine">
                                    <select name="engineName" class="form-select fg-select form-select-sm" onchange="this.form.submit()">
                                        <option value="HYBRID" ${metrics.activeEngine == 'HYBRID' ? 'selected' : ''}>Hybrid Ensemble</option>
                                        <option value="ML_ANOMALY" ${metrics.activeEngine == 'ML_ANOMALY' ? 'selected' : ''}>Statistical Anomaly</option>
                                        <option value="RULE_BASED" ${metrics.activeEngine == 'RULE_BASED' ? 'selected' : ''}>Rule-Based</option>
                                    </select>
                                </form>
                            </div>
                            <div class="fg-card-body d-flex flex-column justify-content-between">
                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="fg-loading-form">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="update_weights">
                                    <div class="row g-2 mb-3">
                                        <div class="col-6">
                                            <label class="fg-label">Amount Weight</label>
                                            <input type="number" step="0.05" min="0.0" max="1.0" name="weightAmount" class="form-control fg-input fg-mono form-control-sm" value="${metrics.weightAmount}" required>
                                        </div>
                                        <div class="col-6">
                                            <label class="fg-label">Location Weight</label>
                                            <input type="number" step="0.05" min="0.0" max="1.0" name="weightLocation" class="form-control fg-input fg-mono form-control-sm" value="${metrics.weightLocation}" required>
                                        </div>
                                        <div class="col-6">
                                            <label class="fg-label">Device Weight</label>
                                            <input type="number" step="0.05" min="0.0" max="1.0" name="weightDevice" class="form-control fg-input fg-mono form-control-sm" value="${metrics.weightDevice}" required>
                                        </div>
                                        <div class="col-6">
                                            <label class="fg-label">Velocity Weight</label>
                                            <input type="number" step="0.05" min="0.0" max="1.0" name="weightVelocity" class="form-control fg-input fg-mono form-control-sm" value="${metrics.weightVelocity}" required>
                                        </div>
                                    </div>
                                    <button type="submit" class="fg-btn fg-btn-primary fg-btn-sm w-100 mb-2" data-loading-text="Saving Weights...">
                                        <i class="bi bi-check2-circle"></i> Update Feature Weights
                                    </button>
                                </form>
                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="fg-loading-form">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="recalculate">
                                    <button type="submit" class="fg-btn fg-btn-soft fg-btn-sm w-100" data-loading-text="Reloading...">
                                        <i class="bi bi-arrow-clockwise"></i> Refresh Config Cache
                                    </button>
                                </form>
                            </div>
                        </div>
                    </div>

                    <!-- Risk Classification Thresholds (Approved / Monitor / Review / Blocked) -->
                    <div class="col-xl-4" id="config">
                        <div class="fg-card h-100">
                            <div class="fg-card-header">
                                <div>
                                    <h3 class="h6 fw-bold text-dark mb-0">4-Tier Classification Thresholds</h3>
                                    <div class="small text-muted">Monitor, Review &amp; Block boundaries</div>
                                </div>
                                <span class="fg-badge fg-badge-violet">JDBC Config</span>
                            </div>
                            <div class="fg-card-body">
                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="fg-loading-form">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="update_thresholds">
                                    <div class="mb-2">
                                        <label class="fg-label">Monitor Threshold (0.00 - Flag)</label>
                                        <input type="number" step="0.01" min="0.01" max="0.95" name="monitorThreshold"
                                               class="form-control fg-input fg-mono form-control-sm" value="${metrics.monitorThreshold}" required>
                                    </div>
                                    <div class="mb-2">
                                        <label class="fg-label">Under Review Threshold (Flag)</label>
                                        <input type="number" step="0.01" min="0.05" max="0.98" name="flagThreshold"
                                               class="form-control fg-input fg-mono form-control-sm" value="${metrics.flagThreshold}" required>
                                    </div>
                                    <div class="mb-3">
                                        <label class="fg-label">Blocked Threshold (Hard Stop)</label>
                                        <input type="number" step="0.01" min="0.10" max="1.00" name="blockThreshold"
                                               class="form-control fg-input fg-mono form-control-sm" value="${metrics.blockThreshold}" required>
                                    </div>
                                    <button type="submit" class="fg-btn fg-btn-navy fg-btn-sm w-100" data-loading-text="Saving...">
                                        <i class="bi bi-save"></i> Save Classification Boundaries
                                    </button>
                                </form>
                            </div>
                        </div>
                    </div>

                    <!-- Multi-Window Velocity Configuration -->
                    <div class="col-xl-4">
                        <div class="fg-card h-100">
                            <div class="fg-card-header">
                                <div>
                                    <h3 class="h6 fw-bold text-dark mb-0">Multi-Window Velocity Limits</h3>
                                    <div class="small text-muted">Configurable 1m / 5m / 1h burst thresholds</div>
                                </div>
                                <span class="fg-badge fg-badge-cyan">Velocity</span>
                            </div>
                            <div class="fg-card-body d-flex flex-column justify-content-between">
                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="fg-loading-form">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                    <input type="hidden" name="action" value="update_velocity">
                                    <div class="mb-2">
                                        <label class="fg-label">Max Transactions / 1 Minute</label>
                                        <input type="number" min="1" max="100" name="velocity1mMax" class="form-control fg-input fg-mono form-control-sm" value="${metrics.velocity1mMax}" required>
                                    </div>
                                    <div class="mb-2">
                                        <label class="fg-label">Max Transactions / 5 Minutes</label>
                                        <input type="number" min="1" max="500" name="velocity5mMax" class="form-control fg-input fg-mono form-control-sm" value="${metrics.velocity5mMax}" required>
                                    </div>
                                    <div class="mb-3">
                                        <label class="fg-label">Max Transactions / 1 Hour</label>
                                        <input type="number" min="1" max="2000" name="velocity1hMax" class="form-control fg-input fg-mono form-control-sm" value="${metrics.velocity1hMax}" required>
                                    </div>
                                    <button type="submit" class="fg-btn fg-btn-primary fg-btn-sm w-100" data-loading-text="Saving...">
                                        <i class="bi bi-speedometer2"></i> Update Velocity Policy
                                    </button>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- SECTION 4: TRANSACTION MONITORING, LIVE STREAM & COMPLIANCE AUDIT -->
            <section id="monitoring" class="fg-card mb-4">
                <div class="fg-card-header pb-0 border-bottom-0">
                    <ul class="nav nav-tabs w-100 border-bottom" id="adminTabs" role="tablist">
                        <li class="nav-item" role="presentation">
                            <button class="nav-link active fw-semibold" id="ledger-tab" data-bs-toggle="tab" data-bs-target="#tabLedger" type="button" role="tab">
                                <i class="bi bi-table me-1"></i> Transaction Monitoring
                            </button>
                        </li>
                        <li class="nav-item" role="presentation">
                            <button class="nav-link fw-semibold" id="stream-tab" data-bs-toggle="tab" data-bs-target="#tabLiveFeed" type="button" role="tab">
                                <i class="bi bi-broadcast me-1"></i> Live Evaluation Feed
                            </button>
                        </li>
                        <li class="nav-item" role="presentation">
                            <button class="nav-link fw-semibold" id="audit-tab" data-bs-toggle="tab" data-bs-target="#tabAudit" type="button" role="tab">
                                <i class="bi bi-file-earmark-lock2 me-1"></i> Audit Trail
                            </button>
                        </li>
                    </ul>
                </div>

                <div class="tab-content" id="analytics">
                    <!-- TAB 1: TRANSACTION MONITORING TABLE -->
                    <div class="tab-pane fade show active" id="tabLedger" role="tabpanel">
                        <div class="p-3 d-flex flex-wrap justify-content-between align-items-center border-bottom gap-2 bg-light bg-opacity-50">
                            <div class="btn-group btn-group-sm" role="group">
                                <a href="${pageContext.request.contextPath}/admin/dashboard?status=ALL" class="btn ${currentFilter == 'ALL' ? 'btn-primary' : 'btn-outline-secondary'}">All</a>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?status=MONITOR" class="btn ${currentFilter == 'MONITOR' ? 'btn-info text-white' : 'btn-outline-secondary'}">Monitor</a>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?status=REVIEW" class="btn ${currentFilter == 'REVIEW' ? 'btn-warning' : 'btn-outline-secondary'}">Under Review</a>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?status=BLOCKED" class="btn ${currentFilter == 'BLOCKED' ? 'btn-danger' : 'btn-outline-secondary'}">Blocked</a>
                                <a href="${pageContext.request.contextPath}/admin/dashboard?status=APPROVED" class="btn ${currentFilter == 'APPROVED' ? 'btn-success' : 'btn-outline-secondary'}">Approved</a>
                            </div>

                            <div class="d-flex flex-wrap align-items-center gap-2">
                                <div class="input-group input-group-sm" style="width: 210px;">
                                    <span class="input-group-text bg-white text-muted"><i class="bi bi-search"></i></span>
                                    <input type="text" id="adminTableSearch" class="form-control" placeholder="Filter table rows...">
                                </div>
                                <a href="${pageContext.request.contextPath}/export/transactions" class="fg-btn fg-btn-outline fg-btn-sm">
                                    <i class="bi bi-download"></i> Export CSV
                                </a>
                            </div>
                        </div>

                        <div class="table-responsive">
                            <table class="table fg-table fg-table-compact" id="adminTxTable">
                                <thead>
                                <tr>
                                    <th>Transaction ID</th>
                                    <th>User</th>
                                    <th>Type</th>
                                    <th>Amount</th>
                                    <th>Location</th>
                                    <th>Risk</th>
                                    <th>Engine</th>
                                    <th>Status</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="tx" items="${transactions}">
                                    <tr class="admin-tx-row"
                                        data-id="${tx.transactionId}"
                                        data-user="${tx.userId}"
                                        data-type="${tx.transactionType}"
                                        data-amount="${tx.amount}"
                                        data-currency="${tx.currency}"
                                        data-location="${tx.location}"
                                        data-ip="${tx.ipAddress}"
                                        data-timestamp="${tx.timestamp}"
                                        data-risk="${tx.riskScore}"
                                        data-engine="${not empty tx.decisionEngine ? tx.decisionEngine : 'RULE_BASED'}"
                                        data-status="${tx.status}"
                                        data-details="${tx.transactionDetails}"
                                        data-notes="${tx.evaluationNotes}"
                                        data-search="${tx.transactionId} #${tx.userId} ${tx.transactionType} ${tx.location} ${tx.ipAddress} ${tx.decisionEngine} ${tx.status}">
                                        <td class="fg-mono fw-semibold text-primary text-nowrap" style="font-size: 0.78rem;">
                                            <a href="${pageContext.request.contextPath}/admin/investigation?txId=${tx.transactionId}" class="text-decoration-none">
                                                <c:out value="${tx.transactionId}"/>
                                            </a>
                                        </td>
                                        <td class="fg-mono text-dark">#${tx.userId}</td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${tx.transactionType == 'CREDIT_CARD'}"><span class="fg-badge fg-badge-info"><i class="bi bi-credit-card"></i> Card</span></c:when>
                                                <c:otherwise><span class="fg-badge fg-badge-cyan"><i class="bi bi-bank"></i> Wire</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="fg-mono fw-bold text-dark text-nowrap">$<fmt:formatNumber value="${tx.amount}" pattern="#,##0.00"/></td>
                                        <td>
                                            <div class="fw-medium text-dark text-truncate" style="max-width: 115px;" title="${tx.location} (${tx.ipAddress})"><c:out value="${tx.location}"/></div>
                                            <div class="fg-mono text-muted" style="font-size: 0.7rem;"><c:out value="${tx.ipAddress}"/></div>
                                        </td>
                                        <td>
                                            <span class="fg-risk-score ${tx.riskScore >= metrics.blockThreshold ? 'fg-badge-blocked' : (tx.riskScore >= metrics.flagThreshold ? 'fg-badge-review' : (tx.riskScore >= metrics.monitorThreshold ? 'fg-badge-info' : 'fg-badge-approved'))}">
                                                <fmt:formatNumber value="${tx.riskScore}" pattern="0.00"/>
                                            </span>
                                        </td>
                                        <td><span class="fg-mono fw-semibold text-dark" style="font-size: 0.72rem;"><c:out value="${not empty tx.decisionEngine ? tx.decisionEngine : 'PENDING'}"/></span></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${tx.status == 'APPROVED'}"><span class="fg-badge fg-badge-approved"><i class="bi bi-check-circle-fill"></i> APPROVED</span></c:when>
                                                <c:when test="${tx.status == 'MONITOR'}"><span class="fg-badge fg-badge-info"><i class="bi bi-eye-fill"></i> MONITOR</span></c:when>
                                                <c:when test="${tx.status == 'REVIEW'}"><span class="fg-badge fg-badge-review"><i class="bi bi-exclamation-triangle-fill"></i> REVIEW</span></c:when>
                                                <c:otherwise><span class="fg-badge fg-badge-blocked"><i class="bi bi-x-octagon-fill"></i> BLOCKED</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-end text-nowrap">
                                            <div class="d-inline-flex align-items-center gap-1">
                                                <a href="${pageContext.request.contextPath}/admin/investigation?txId=${tx.transactionId}"
                                                   class="btn btn-outline-primary btn-sm px-2 py-1" title="Open Investigation Case">
                                                    <i class="bi bi-search-heart"></i>
                                                </a>
                                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="d-inline">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="approve">
                                                    <input type="hidden" name="transactionId" value="${tx.transactionId}">
                                                    <button type="submit" class="btn btn-outline-success btn-sm px-2 py-1" title="Approve">
                                                        <i class="bi bi-check-lg"></i>
                                                    </button>
                                                </form>
                                                <form action="${pageContext.request.contextPath}/admin/actions" method="POST" class="d-inline">
                                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                    <input type="hidden" name="action" value="block">
                                                    <input type="hidden" name="transactionId" value="${tx.transactionId}">
                                                    <input type="hidden" name="reason" value="Admin manual block">
                                                    <button type="submit" class="btn btn-outline-danger btn-sm px-2 py-1" title="Block">
                                                        <i class="bi bi-slash-circle"></i>
                                                    </button>
                                                </form>
                                                <div class="dropdown d-inline">
                                                    <button class="btn btn-outline-secondary btn-sm px-2 py-1" type="button" data-bs-toggle="dropdown" aria-label="More actions">
                                                        <i class="bi bi-three-dots-vertical"></i>
                                                    </button>
                                                    <ul class="dropdown-menu dropdown-menu-end shadow-sm border">
                                                        <li><button type="button" class="dropdown-item small py-2 btn-view-tx"><i class="bi bi-eye me-2 text-primary"></i>Quick Modal Preview</button></li>
                                                        <li>
                                                            <a href="${pageContext.request.contextPath}/export/sar?transactionId=${tx.transactionId}" target="_blank" class="dropdown-item small py-2">
                                                                <i class="bi bi-file-earmark-text me-2 text-info"></i>FinCEN SAR Report
                                                            </a>
                                                        </li>
                                                    </ul>
                                                </div>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <!-- TAB 2: LIVE SSE STREAM EVALUATION FEED -->
                    <div class="tab-pane fade p-4" id="tabLiveFeed" role="tabpanel">
                        <div class="d-flex justify-content-between align-items-center mb-3">
                            <div>
                                <h4 class="h6 fw-bold text-dark mb-0">Live Incoming Worker Evaluations</h4>
                                <div class="small text-muted">Populated dynamically from Server-Sent Events (<code>/api/v1/stream</code>)</div>
                            </div>
                            <span class="fg-live-pill"><span class="fg-pulse-dot"></span> Streaming Live</span>
                        </div>
                        <div class="table-responsive">
                            <table class="table fg-table">
                                <thead>
                                <tr>
                                    <th>TX ID</th>
                                    <th>User</th>
                                    <th>Amount</th>
                                    <th>Location</th>
                                    <th>Engine</th>
                                    <th>Latency</th>
                                    <th>Risk Score</th>
                                    <th>Verdict</th>
                                </tr>
                                </thead>
                                <tbody id="liveEventsBody">
                                <tr>
                                    <td colspan="8" class="text-center py-4 text-muted">Listening for incoming live evaluations...</td>
                                </tr>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <!-- TAB 3: AUDIT TRAIL -->
                    <div class="tab-pane fade" id="tabAudit" role="tabpanel">
                        <div class="p-3 d-flex justify-content-between align-items-center border-bottom bg-light bg-opacity-50 flex-wrap gap-2">
                            <span class="small text-muted">Immutable append-only security, auth, rule, and triage events.</span>
                            <a href="${pageContext.request.contextPath}/export/audit" class="fg-btn fg-btn-outline fg-btn-sm">
                                <i class="bi bi-shield-shaded"></i> Export Audit CSV
                            </a>
                        </div>
                        <div class="table-responsive">
                            <table class="table fg-table">
                                <thead>
                                <tr>
                                    <th>Audit ID</th>
                                    <th>Action</th>
                                    <th>Actor</th>
                                    <th>Target</th>
                                    <th>Details</th>
                                    <th>Timestamp</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="log" items="${auditLogs}">
                                    <tr>
                                        <td class="fg-mono text-muted">#${log.auditId}</td>
                                        <td><span class="fg-badge fg-badge-info"><c:out value="${log.actionType}"/></span></td>
                                        <td class="fw-medium text-dark"><c:out value="${log.performedBy}"/></td>
                                        <td class="fg-mono text-primary"><c:out value="${log.targetId}"/></td>
                                        <td class="small text-dark"><c:out value="${log.details}"/></td>
                                        <td class="fg-mono small text-muted">${log.timestamp}</td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </section>
        </main>
    </div>
</div>

<!-- Quick Transaction Preview Modal -->
<div class="modal fade" id="txDetailModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-lg modal-dialog-centered">
        <div class="modal-content border-0 shadow-lg" style="border-radius: 14px; overflow: hidden;">
            <div class="modal-header text-white border-0" style="background: linear-gradient(135deg, #0b1324 0%, #16233d 100%);">
                <div>
                    <div class="fg-overline text-info">Transaction Risk Snapshot</div>
                    <h5 class="modal-title fg-mono fw-bold" id="txDetailModalLabel">TX-ID</h5>
                </div>
                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
            </div>
            <div class="modal-body p-4">
                <div class="row g-3 mb-3">
                    <div class="col-sm-4"><div class="small text-muted">Amount</div><div class="fg-mono fs-5 fw-bold text-dark" id="mdAmount">$0.00</div></div>
                    <div class="col-sm-4"><div class="small text-muted">Risk Score</div><div class="fg-mono fs-5 fw-bold" id="mdRisk">0.00</div></div>
                    <div class="col-sm-4"><div class="small text-muted">Status</div><div id="mdStatus" class="mt-1"></div></div>
                </div>
                <div class="border rounded-3 p-3 bg-light small mb-3">
                    <div class="row g-2">
                        <div class="col-md-6"><strong>User ID:</strong> <span class="fg-mono" id="mdUser"></span></div>
                        <div class="col-md-6"><strong>Rail:</strong> <span id="mdType"></span></div>
                        <div class="col-md-6"><strong>Location:</strong> <span id="mdLocation"></span></div>
                        <div class="col-md-6"><strong>IP Address:</strong> <span class="fg-mono" id="mdIp"></span></div>
                        <div class="col-md-6"><strong>Engine:</strong> <span class="fg-mono" id="mdEngine"></span></div>
                        <div class="col-md-6"><strong>Timestamp:</strong> <span class="fg-mono" id="mdTime"></span></div>
                        <div class="col-12 border-top pt-2 mt-2"><strong>Masked Details:</strong> <span id="mdDetails"></span></div>
                        <div class="col-12"><strong>Evaluation Notes:</strong> <span id="mdNotes"></span></div>
                    </div>
                </div>
                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <div class="d-flex gap-2">
                        <a id="mdInvestigateLink" href="#" class="fg-btn fg-btn-primary fg-btn-sm"><i class="bi bi-search-heart"></i> Full Investigation Case</a>
                        <a id="mdSarLink" href="#" target="_blank" class="fg-btn fg-btn-outline fg-btn-sm"><i class="bi bi-file-earmark-text"></i> FinCEN SAR</a>
                    </div>
                    <div class="d-flex gap-2">
                        <form action="${pageContext.request.contextPath}/admin/actions" method="POST">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="action" value="approve">
                            <input type="hidden" name="transactionId" id="mdApproveId">
                            <button type="submit" class="btn btn-sm btn-success fw-semibold">Approve</button>
                        </form>
                        <form action="${pageContext.request.contextPath}/admin/actions" method="POST">
                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                            <input type="hidden" name="action" value="block">
                            <input type="hidden" name="transactionId" id="mdBlockId">
                            <input type="hidden" name="reason" value="Confirmed Fraud via Quick Review">
                            <button type="submit" class="btn btn-sm btn-danger fw-semibold">Block</button>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
<script>
    const txRows = Array.from(document.querySelectorAll(".admin-tx-row"));
    const txRecords = txRows.map(r => ({
        amount: parseFloat(r.dataset.amount) || 0,
        timestamp: r.dataset.timestamp || "",
        risk: parseFloat(r.dataset.risk) || 0,
        status: (r.dataset.status || "REVIEW").toUpperCase()
    }));

    function filterAdminTable(query) {
        const q = (query || "").trim().toLowerCase();
        txRows.forEach(row => { row.style.display = (!q || (row.dataset.search || "").toLowerCase().includes(q)) ? "" : "none"; });
    }
    const topSearch = document.getElementById("topbarQuickSearch");
    const tblSearch = document.getElementById("adminTableSearch");
    if (topSearch) topSearch.addEventListener("input", () => { if (tblSearch) tblSearch.value = topSearch.value; filterAdminTable(topSearch.value); });
    if (tblSearch) tblSearch.addEventListener("input", () => { if (topSearch) topSearch.value = tblSearch.value; filterAdminTable(tblSearch.value); });

    const modalEl = document.getElementById("txDetailModal");
    const txModal = modalEl ? new bootstrap.Modal(modalEl) : null;
    document.querySelectorAll(".btn-view-tx").forEach(btn => {
        btn.addEventListener("click", () => {
            const row = btn.closest("tr");
            if (!row || !txModal) return;
            document.getElementById("txDetailModalLabel").textContent = row.dataset.id;
            document.getElementById("mdAmount").textContent = "$" + (parseFloat(row.dataset.amount) || 0).toLocaleString(undefined, { minimumFractionDigits: 2 }) + " " + (row.dataset.currency || "USD");
            document.getElementById("mdRisk").textContent = (parseFloat(row.dataset.risk) || 0).toFixed(2);
            document.getElementById("mdUser").textContent = "#" + row.dataset.user;
            document.getElementById("mdType").textContent = row.dataset.type;
            document.getElementById("mdLocation").textContent = row.dataset.location;
            document.getElementById("mdIp").textContent = row.dataset.ip;
            document.getElementById("mdEngine").textContent = row.dataset.engine;
            document.getElementById("mdTime").textContent = row.dataset.timestamp;
            document.getElementById("mdDetails").textContent = row.dataset.details;
            document.getElementById("mdNotes").textContent = row.dataset.notes || "";
            const st = row.dataset.status;
            const stEl = document.getElementById("mdStatus");
            stEl.className = "fg-badge " + (st === "APPROVED" ? "fg-badge-approved" : (st === "MONITOR" ? "fg-badge-info" : (st === "REVIEW" ? "fg-badge-review" : "fg-badge-blocked")));
            stEl.textContent = st;
            document.getElementById("mdApproveId").value = row.dataset.id;
            document.getElementById("mdBlockId").value = row.dataset.id;
            document.getElementById("mdInvestigateLink").href = "${pageContext.request.contextPath}/admin/investigation?txId=" + encodeURIComponent(row.dataset.id);
            document.getElementById("mdSarLink").href = "${pageContext.request.contextPath}/export/sar?transactionId=" + encodeURIComponent(row.dataset.id);
            txModal.show();
        });
    });

    Chart.defaults.color = "#64748b";
    Chart.defaults.font.family = "'Inter', system-ui, sans-serif";

    const verdictChart = new Chart(document.getElementById("verdictChart"), {
        type: "doughnut",
        data: {
            labels: ["Approved", "Under Review", "Blocked"],
            datasets: [{
                data: [Number("${metrics.totalApproved}") || 0, Number("${metrics.totalFlagged}") || 0, Number("${metrics.totalBlocked}") || 0],
                backgroundColor: ["#059669", "#d97706", "#dc2626"],
                borderWidth: 1,
                borderColor: "#ffffff"
            }]
        },
        options: { responsive: true, maintainAspectRatio: false, cutout: "70%", plugins: { legend: { display: false } } }
    });

    (function buildTrendChart() {
        const buckets = {};
        txRecords.slice().reverse().forEach(tx => {
            const label = tx.timestamp ? tx.timestamp.substring(0, 13) + ":00" : "Latest";
            if (!buckets[label]) buckets[label] = { volume: 0, flaggedOrBlocked: 0, approved: 0 };
            buckets[label].volume += tx.amount;
            if (tx.status === "APPROVED" || tx.status === "MONITOR") buckets[label].approved += 1;
            else buckets[label].flaggedOrBlocked += 1;
        });
        const labels = Object.keys(buckets).slice(-8);
        new Chart(document.getElementById("trendChart"), {
            type: "bar",
            data: {
                labels: labels.length ? labels : ["No Data"],
                datasets: [
                    { label: "Cleared", data: labels.length ? labels.map(k => buckets[k].approved) : [0], backgroundColor: "rgba(5, 150, 105, 0.78)", borderRadius: 5, yAxisID: "y" },
                    { label: "Flagged / Blocked", data: labels.length ? labels.map(k => buckets[k].flaggedOrBlocked) : [0], backgroundColor: "rgba(220, 38, 38, 0.82)", borderRadius: 5, yAxisID: "y" },
                    { type: "line", label: "Volume ($ USD)", data: labels.length ? labels.map(k => Math.round(buckets[k].volume)) : [0], borderColor: "#2563eb", backgroundColor: "rgba(37, 99, 235, 0.1)", tension: 0.35, fill: true, yAxisID: "y1" }
                ]
            },
            options: {
                responsive: true, maintainAspectRatio: false,
                scales: { x: { grid: { display: false } }, y: { beginAtZero: true }, y1: { beginAtZero: true, position: "right", grid: { drawOnChartArea: false } } },
                plugins: { legend: { position: "bottom" } }
            }
        });
    })();

    function applyTelemetryPayload(data) {
        if (!data) return;
        const setTxt = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val; };
        setTxt("mTotalProcessed", data.totalProcessed);
        setTxt("mInFlight", data.inFlightEvaluations);
        setTxt("mTotalApproved", data.totalApproved);
        setTxt("mTotalMonitored", data.totalMonitored);
        setTxt("mTotalFlagged", data.totalFlagged);
        setTxt("mTotalBlocked", data.totalBlocked);
        setTxt("mPriorityAlerts", data.priorityAlertsCount);
        setTxt("mAccuracyRate", data.accuracyRate);
        setTxt("mFalsePositives", data.falsePositives);
        setTxt("mAvgLatency", data.averageLatencyMs + "ms");
        setTxt("lblApproved", data.totalApproved);
        setTxt("lblReview", data.totalFlagged);
        setTxt("lblBlocked", data.totalBlocked);

        setTxt("hUptime", data.uptimeSeconds + "s");
        setTxt("hWorkers", data.activeWorkerCount);
        setTxt("hInFlight", data.inFlightEvaluations);
        setTxt("hQueueDepth", data.queueDepth);
        setTxt("hQueuePct", data.queueUtilizationPct);
        setTxt("hDbActive", data.activeDBConnections);
        setTxt("hDbMax", data.maxDBConnections);
        setTxt("hDbPct", data.dbPoolUtilizationPct);
        setTxt("hDbOk", data.successfulDBConnections);
        setTxt("hDbFail", data.failedDBOperations);
        setTxt("hAvgLat", data.averageLatencyMs + " ms");

        const total = Number(data.totalProcessed) || 0;
        const det = (Number(data.totalFlagged) || 0) + (Number(data.totalBlocked) || 0);
        setTxt("mDetectionRate", (total > 0 ? ((det * 100) / total).toFixed(1) : "0.0") + "%");

        if (verdictChart && verdictChart.data && verdictChart.data.datasets[0]) {
            verdictChart.data.datasets[0].data = [data.totalApproved || 0, data.totalFlagged || 0, data.totalBlocked || 0];
            verdictChart.update();
        }

        const tbody = document.getElementById("liveEventsBody");
        if (tbody && Array.isArray(data.recentEvents) && data.recentEvents.length > 0) {
            tbody.innerHTML = "";
            data.recentEvents.forEach(ev => {
                const tr = document.createElement("tr");
                const badgeCls = ev.status === "APPROVED" ? "fg-badge-approved" : (ev.status === "MONITOR" ? "fg-badge-info" : (ev.status === "REVIEW" ? "fg-badge-review" : "fg-badge-blocked"));
                tr.innerHTML =
                    '<td class="fg-mono text-primary fw-semibold"></td>' +
                    '<td class="fg-mono"></td>' +
                    '<td class="fg-mono fw-bold"></td>' +
                    '<td></td>' +
                    '<td class="fg-mono small"></td>' +
                    '<td class="fg-mono small"></td>' +
                    '<td class="fg-mono fw-semibold"></td>' +
                    '<td><span class="fg-badge ' + badgeCls + '"></span></td>';
                tr.children[0].textContent = ev.transactionId;
                tr.children[1].textContent = "#" + ev.userId;
                tr.children[2].textContent = "$" + Number(ev.amount).toFixed(2);
                tr.children[3].textContent = ev.location;
                tr.children[4].textContent = ev.engine;
                tr.children[5].textContent = ev.latencyMs + " ms";
                tr.children[6].textContent = Number(ev.riskScore).toFixed(2);
                tr.children[7].querySelector("span").textContent = ev.status;
                tbody.appendChild(tr);
            });
        }
    }

    // Server-Sent Events (SSE) real-time telemetry with smooth reconnect
    if (window.EventSource) {
        const es = new EventSource("${pageContext.request.contextPath}/api/v1/stream");
        es.addEventListener("telemetry", function (event) {
            try { applyTelemetryPayload(JSON.parse(event.data)); } catch (e) {}
        });
    } else {
        setInterval(() => {
            fetch("${pageContext.request.contextPath}/api/v1/metrics").then(r => r.json()).then(applyTelemetryPayload).catch(() => {});
        }, 4000);
    }
</script>
</body>
</html>
