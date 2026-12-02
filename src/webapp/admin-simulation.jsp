<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Fraud Simulation Laboratory | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<c:set var="activeNav" value="simulation"/>
<div class="fg-shell">
    <%@ include file="/WEB-INF/fragments/admin-sidebar.jspf" %>

    <div class="fg-main-wrap">
        <header class="fg-topbar">
            <div class="d-flex align-items-center gap-3">
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-none d-lg-inline-flex" id="fgSidebarToggle"><i class="bi bi-layout-sidebar-inset"></i></button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-lg-none" id="fgMobileMenuBtn"><i class="bi bi-list fs-5"></i></button>
                <div>
                    <h1 class="h6 fw-bold text-dark mb-0">Fraud Simulation Laboratory (Isolated Sandbox)</h1>
                    <div class="small text-muted">Zero impact on production transactions, alerts, or metrics</div>
                </div>
            </div>
            <span class="fg-badge fg-badge-violet"><i class="bi bi-shield-lock"></i> Read-Only Sandbox Mode</span>
        </header>

        <main class="container-fluid px-4 py-4 fg-fade-in">
            <c:if test="${not empty errorMessage}">
                <div class="alert alert-danger rounded-3 mb-4"><c:out value="${errorMessage}"/></div>
            </c:if>

            <div class="row g-4">
                <!-- Scenario Selector -->
                <div class="col-lg-5">
                    <div class="fg-card">
                        <div class="fg-card-header">
                            <h2 class="h6 fw-bold mb-0"><i class="bi bi-sliders text-primary me-2"></i>Run Controlled Fraud Scenario</h2>
                        </div>
                        <div class="fg-card-body">
                            <form action="${pageContext.request.contextPath}/admin/simulation" method="POST" class="fg-loading-form">
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <div class="mb-3">
                                    <label class="fg-label">Select Attack / Baseline Scenario</label>
                                    <select name="scenario" class="form-select fg-select">
                                        <option value="NORMAL" ${selectedScenario == 'NORMAL' ? 'selected' : ''}>1. Normal Baseline Transaction ($95 Retail)</option>
                                        <option value="HIGH_VALUE" ${selectedScenario == 'HIGH_VALUE' ? 'selected' : ''}>2. High-Value Wire Transaction ($18,500)</option>
                                        <option value="UNUSUAL_GEO" ${selectedScenario == 'UNUSUAL_GEO' ? 'selected' : ''}>3. Unusual Geographic Corridor (Lagos, NG)</option>
                                        <option value="IMPOSSIBLE_TRAVEL" ${selectedScenario == 'IMPOSSIBLE_TRAVEL' ? 'selected' : ''}>4. Impossible Travel (New York -&gt; Lagos in 20m)</option>
                                        <option value="RAPID_SEQUENCE" ${selectedScenario == 'RAPID_SEQUENCE' ? 'selected' : ''}>5. Rapid Transaction Sequence (5 Tx / 1 Min)</option>
                                        <option value="UNKNOWN_DEVICE" ${selectedScenario == 'UNKNOWN_DEVICE' ? 'selected' : ''}>6. Unknown Bot Device &amp; Browser Mismatch</option>
                                        <option value="REPEATED_FAILED" ${selectedScenario == 'REPEATED_FAILED' ? 'selected' : ''}>7. Repeated Failed Payment + Bad CVV/Luhn</option>
                                        <option value="COMBINED_HIGH_RISK" ${selectedScenario == 'COMBINED_HIGH_RISK' ? 'selected' : ''}>8. Combined Multi-Vector Critical Attack</option>
                                    </select>
                                </div>
                                <div class="mb-4">
                                    <label class="fg-label">Detection Engine Strategy</label>
                                    <select name="engineName" class="form-select fg-select">
                                        <option value="HYBRID" ${selectedEngine == 'HYBRID' ? 'selected' : ''}>Hybrid Ensemble (Rule + Statistical Anomaly)</option>
                                        <option value="ML_ANOMALY" ${selectedEngine == 'ML_ANOMALY' ? 'selected' : ''}>Statistical &amp; Behavioral Anomaly Heuristic</option>
                                        <option value="RULE_BASED" ${selectedEngine == 'RULE_BASED' ? 'selected' : ''}>Deterministic Rule-Based Engine</option>
                                    </select>
                                </div>
                                <button type="submit" class="fg-btn fg-btn-primary w-100" data-loading-text="Simulating in Sandbox...">
                                    <i class="bi bi-play-circle-fill"></i> Execute Isolated Scenario
                                </button>
                            </form>

                            <div class="mt-4 p-3 rounded-3 bg-light border small text-muted">
                                <i class="bi bi-info-circle text-primary me-1"></i>
                                Scenarios are evaluated against a simulated profile ($20–$200 shopper) without writing to database tables or altering live counters.
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Simulation Output Panel -->
                <div class="col-lg-7">
                    <div class="fg-card h-100">
                        <div class="fg-card-header">
                            <h2 class="h6 fw-bold mb-0"><i class="bi bi-terminal text-primary me-2"></i>Simulation Engine Output</h2>
                            <c:if test="${not empty simResult}">
                                <span class="fg-mono small text-muted">${simResult.evaluationTimeMs} ms</span>
                            </c:if>
                        </div>
                        <div class="fg-card-body">
                            <c:choose>
                                <c:when test="${not empty simResult}">
                                    <c:set var="stx" value="${simResult.syntheticTransaction}"/>
                                    <c:set var="res" value="${simResult.evaluationResult}"/>
                                    <fmt:formatNumber var="pct" value="${res.riskScore * 100}" maxFractionDigits="0"/>

                                    <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
                                        <div>
                                            <div class="fg-overline text-primary">${simResult.engineUsed}</div>
                                            <h3 class="h5 fw-bold text-dark mb-0"><c:out value="${simResult.scenarioName}"/></h3>
                                        </div>
                                        <span class="fg-badge ${res.status == 'APPROVED' ? 'fg-badge-approved' : (res.status == 'MONITOR' ? 'fg-badge-info' : (res.status == 'REVIEW' ? 'fg-badge-review' : 'fg-badge-blocked'))}">
                                            ${res.status} &bull; <fmt:formatNumber value="${res.riskScore}" pattern="0.00"/> (${pct}%)
                                        </span>
                                    </div>

                                    <div class="fg-gauge-track mb-3">
                                        <div class="fg-gauge-fill" style="width: ${pct}%; background-color: ${res.riskScore >= 0.90 ? '#dc2626' : (res.riskScore >= 0.70 ? '#d97706' : (res.riskScore >= 0.30 ? '#2563eb' : '#059669'))};"></div>
                                    </div>

                                    <div class="row g-2 small border rounded-3 p-3 bg-light mb-3">
                                        <div class="col-sm-4"><strong>Synthetic TX ID:</strong> <div class="fg-mono">${stx.transactionId}</div></div>
                                        <div class="col-sm-4"><strong>Amount / Rail:</strong> <div class="fg-mono">$<fmt:formatNumber value="${stx.amount}" pattern="#,##0.00"/> (${stx.transactionType})</div></div>
                                        <div class="col-sm-4"><strong>Location / Device:</strong> <div>${stx.location} / <span class="fg-mono">${stx.deviceFingerprint}</span></div></div>
                                    </div>

                                    <div class="mb-3">
                                        <div class="fg-overline text-muted mb-2">Triggered Rules &amp; Signals</div>
                                        <div class="d-flex flex-wrap gap-2">
                                            <c:forEach var="tr" items="${res.triggeredRules}">
                                                <span class="fg-badge fg-badge-review fg-mono"><c:out value="${tr}"/></span>
                                            </c:forEach>
                                            <c:if test="${empty res.triggeredRules}">
                                                <span class="fg-badge fg-badge-approved">No Risk Rules Triggered</span>
                                            </c:if>
                                        </div>
                                    </div>

                                    <div>
                                        <div class="fg-overline text-muted mb-2">Feature Score Breakdown &amp; Explanation</div>
                                        <div class="small text-dark p-3 rounded border bg-white mb-2"><c:out value="${res.explanation}"/></div>
                                        <div class="row g-2 small">
                                            <c:forEach var="entry" items="${res.riskBreakdown}">
                                                <div class="col-sm-6">
                                                    <div class="d-flex justify-content-between px-2 py-1 border rounded bg-light">
                                                        <span><c:out value="${entry.key}"/></span>
                                                        <strong class="fg-mono"><fmt:formatNumber value="${entry.value}" pattern="0.00"/></strong>
                                                    </div>
                                                </div>
                                            </c:forEach>
                                        </div>
                                    </div>
                                </c:when>
                                <c:otherwise>
                                    <div class="text-center py-5 text-muted">
                                        <i class="bi bi-flask fs-1 d-block mb-2 text-primary"></i>
                                        Select a fraud scenario on the left and click <strong>Execute Isolated Scenario</strong> to inspect scoring behavior.
                                    </div>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </div>
            </div>
        </main>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
</body>
</html>
