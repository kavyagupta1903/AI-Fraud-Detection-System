<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Initiate Payment | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<!-- Top Navigation -->
<nav class="navbar navbar-expand-lg fg-topnav sticky-top">
    <div class="container-xxl px-4">
        <a class="fg-brand" href="${pageContext.request.contextPath}/user/dashboard">
            <span class="fg-brand-icon"><i class="bi bi-shield-check"></i></span>
            <span class="fg-brand-text text-dark">
                FRAUDGUARD <span class="text-primary">AI</span>
                <span class="fg-brand-sub text-muted">Payment Initiation</span>
            </span>
        </a>

        <div class="d-flex align-items-center gap-2 ms-auto">
            <a href="${pageContext.request.contextPath}/user/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">
                <i class="bi bi-arrow-left"></i> Back to Ledger
            </a>
            <a href="${pageContext.request.contextPath}/alerts" class="fg-btn fg-btn-outline fg-btn-sm">
                <i class="bi bi-bell"></i> Alerts
            </a>
            <div class="dropdown">
                <button class="fg-btn fg-btn-outline fg-btn-sm dropdown-toggle" type="button" data-bs-toggle="dropdown">
                    <i class="bi bi-person-circle text-primary"></i>
                    <span><c:out value="${sessionScope.username}"/></span>
                </button>
                <ul class="dropdown-menu dropdown-menu-end shadow-sm border">
                    <c:if test="${sessionScope.role == 'ADMIN'}">
                        <li>
                            <a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/admin/dashboard">
                                <i class="bi bi-speedometer2 me-2 text-primary"></i>Admin Dashboard
                            </a>
                        </li>
                        <li><hr class="dropdown-divider my-1"></li>
                    </c:if>
                    <li>
                        <a class="dropdown-item small py-2 text-danger" href="${pageContext.request.contextPath}/logout">
                            <i class="bi bi-box-arrow-right me-2"></i>Sign Out
                        </a>
                    </li>
                </ul>
            </div>
        </div>
    </div>
</nav>

<main class="container-xxl px-4 py-4 fg-fade-in" style="max-width: 1180px;">

    <!-- Page Header -->
    <div class="d-flex justify-content-between align-items-end flex-wrap gap-3 mb-4">
        <div>
            <span class="fg-overline text-primary d-block mb-1">Real-Time Risk Screening</span>
            <h1 class="fg-serif h2 fw-semibold text-dark mb-1">Initiate Financial Transaction</h1>
            <p class="text-muted small mb-0">
                Submit a Credit Card purchase or High-Value Wire Transfer for immediate fraud engine scoring.
            </p>
        </div>

        <div class="d-flex flex-wrap gap-2">
            <button type="button" class="fg-btn fg-btn-soft fg-btn-sm" onclick="fillPreset('safeCard')">
                <i class="bi bi-check-circle text-success"></i> Fill Safe Card Example
            </button>
            <button type="button" class="fg-btn fg-btn-soft fg-btn-sm" onclick="fillPreset('riskyWire')">
                <i class="bi bi-exclamation-triangle text-danger"></i> Fill High-Risk Wire Example
            </button>
        </div>
    </div>

    <c:if test="${not empty errorMessage && empty evaluatedTx}">
        <div class="alert alert-danger d-flex align-items-center gap-2 rounded-3 mb-4">
            <i class="bi bi-exclamation-triangle-fill"></i>
            <span><c:out value="${errorMessage}"/></span>
        </div>
    </c:if>

    <div class="row g-4">

        <!-- Left Column: Guided Payment Form -->
        <div class="col-lg-7">
            <div class="fg-card">
                <div class="fg-card-header">
                    <h2 class="h6 fw-bold text-dark mb-0">1. Select Payment Rail &amp; Details</h2>
                    <span class="fg-badge fg-badge-info"><i class="bi bi-lock-fill"></i> Masked PAN Hygiene</span>
                </div>
                <div class="fg-card-body">

                    <!-- Segmented Payment Rail Switcher -->
                    <ul class="nav fg-rail-tabs mb-4" id="paymentRailTabs" role="tablist">
                        <li class="nav-item flex-fill" role="presentation">
                            <button class="nav-link active w-100" id="card-tab" data-bs-toggle="pill" data-bs-target="#tab-card" type="button" role="tab">
                                <i class="bi bi-credit-card me-2"></i>Credit Card Payment
                            </button>
                        </li>
                        <li class="nav-item flex-fill" role="presentation">
                            <button class="nav-link w-100" id="wire-tab" data-bs-toggle="pill" data-bs-target="#tab-wire" type="button" role="tab">
                                <i class="bi bi-bank me-2"></i>Wire Transfer Rail
                            </button>
                        </li>
                    </ul>

                    <div class="tab-content">

                        <!-- CREDIT CARD FORM -->
                        <div class="tab-pane fade show active" id="tab-card" role="tabpanel">
                            <form id="cardPaymentForm" action="${pageContext.request.contextPath}/transactions/new" method="POST" class="fg-loading-form needs-validation" novalidate>
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="paymentType" value="CREDIT_CARD">

                                <div class="mb-4">
                                    <div class="fg-overline text-muted mb-2">Transaction Value</div>
                                    <div class="row g-3">
                                        <div class="col-md-7">
                                            <label class="fg-label">Payment Amount</label>
                                            <div class="input-group">
                                                <span class="input-group-text bg-light text-muted fw-semibold">$</span>
                                                <input type="number" step="0.01" min="1.00" id="ccAmount" name="amount" class="form-control fg-input" placeholder="125.00" required>
                                            </div>
                                            <div class="invalid-feedback">Enter a valid amount ($1.00 minimum).</div>
                                        </div>
                                        <div class="col-md-5">
                                            <label class="fg-label">Currency</label>
                                            <select name="currency" class="form-select fg-select">
                                                <option value="USD" selected>USD — US Dollar</option>
                                                <option value="EUR">EUR — Euro</option>
                                                <option value="GBP">GBP — British Pound</option>
                                            </select>
                                        </div>
                                    </div>
                                </div>

                                <div class="mb-4 pt-3 border-top">
                                    <div class="fg-overline text-muted mb-2">Card Instrument (Tokenized — Last 4 Only)</div>
                                    <div class="row g-3">
                                        <div class="col-md-6">
                                            <label class="fg-label">Card Last 4 Digits</label>
                                            <input type="text" maxlength="4" pattern="\d{4}" id="ccLast4" name="cardNumberLast4"
                                                   class="form-control fg-input fg-mono" placeholder="4242" required>
                                            <div class="form-text small">Full PAN is never stored or displayed.</div>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Card Network</label>
                                            <select id="ccNetwork" name="cardNetwork" class="form-select fg-select">
                                                <option value="VISA">Visa</option>
                                                <option value="MASTERCARD">Mastercard</option>
                                                <option value="AMEX">American Express</option>
                                                <option value="DISCOVER">Discover</option>
                                            </select>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Billing ZIP / Postal Code</label>
                                            <input type="text" id="ccZip" name="billingZip" class="form-control fg-input fg-mono" placeholder="10001" value="10001">
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">CVV Verification Result</label>
                                            <div class="p-2 px-3 rounded-3 border bg-light mt-1">
                                                <div class="form-check form-switch mb-0">
                                                    <input class="form-check-input" type="checkbox" id="ccCvv" name="cvvVerified" value="true" checked>
                                                    <label class="form-check-label small fw-medium text-dark" for="ccCvv">
                                                        Issuer CVV Check Matched
                                                    </label>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <div class="mb-4 pt-3 border-top">
                                    <div class="fg-overline text-muted mb-2">Context &amp; Execution Telemetry</div>
                                    <div class="row g-3">
                                        <div class="col-md-6">
                                            <label class="fg-label">Transaction Location</label>
                                            <input type="text" id="ccLocation" name="location" class="form-control fg-input" placeholder="New York, US" value="New York, US" required>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Device Fingerprint Hash</label>
                                            <input type="text" id="ccDevice" name="deviceFingerprint" class="form-control fg-input fg-mono" value="dev-fp-john-laptop" required>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Merchant Category</label>
                                            <select id="ccCategory" name="category" class="form-select fg-select">
                                                <option value="RETAIL">Retail Shopping</option>
                                                <option value="ELECTRONICS">Electronics &amp; Gadgets</option>
                                                <option value="TRAVEL">Airlines &amp; Travel</option>
                                                <option value="CRYPTO">Cryptocurrency Exchange</option>
                                            </select>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Pipeline Mode</label>
                                            <div class="p-2 px-3 rounded-3 border bg-light">
                                                <div class="form-check mb-0">
                                                    <input class="form-check-input" type="checkbox" name="asyncEvaluation" value="true" id="asyncCheckCard">
                                                    <label class="form-check-label small text-dark" for="asyncCheckCard">
                                                        Async Worker Queue
                                                    </label>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <div class="d-flex justify-content-end">
                                    <button type="submit" class="fg-btn fg-btn-primary px-4" data-loading-text="Evaluating Card Risk...">
                                        <i class="bi bi-shield-lock-fill"></i>
                                        <span>Authorize &amp; Screen Card Payment</span>
                                    </button>
                                </div>
                            </form>
                        </div>

                        <!-- WIRE TRANSFER FORM -->
                        <div class="tab-pane fade" id="tab-wire" role="tabpanel">
                            <form id="wirePaymentForm" action="${pageContext.request.contextPath}/transactions/new" method="POST" class="fg-loading-form needs-validation" novalidate>
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="paymentType" value="WIRE_TRANSFER">

                                <div class="mb-4">
                                    <div class="fg-overline text-muted mb-2">Settlement Value</div>
                                    <div class="row g-3">
                                        <div class="col-md-7">
                                            <label class="fg-label">Wire Amount</label>
                                            <div class="input-group">
                                                <span class="input-group-text bg-light text-muted fw-semibold">$</span>
                                                <input type="number" step="0.01" min="10.00" id="wireAmount" name="amount" class="form-control fg-input" placeholder="12500.00" required>
                                            </div>
                                        </div>
                                        <div class="col-md-5">
                                            <label class="fg-label">Currency</label>
                                            <select name="currency" class="form-select fg-select">
                                                <option value="USD" selected>USD — US Dollar</option>
                                                <option value="EUR">EUR — Euro</option>
                                                <option value="CHF">CHF — Swiss Franc</option>
                                            </select>
                                        </div>
                                    </div>
                                </div>

                                <div class="mb-4 pt-3 border-top">
                                    <div class="fg-overline text-muted mb-2">Beneficiary &amp; Routing Details</div>
                                    <div class="row g-3">
                                        <div class="col-md-6">
                                            <label class="fg-label">Recipient Bank Name</label>
                                            <input type="text" id="wireBank" name="recipientBank" class="form-control fg-input" placeholder="Standard Chartered Bank" required>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">SWIFT / BIC Code</label>
                                            <input type="text" id="wireSwift" name="swiftCode" class="form-control fg-input fg-mono" placeholder="SCBLUS33" required>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Target Account / IBAN</label>
                                            <input type="text" id="wireAccount" name="recipientAccount" class="form-control fg-input fg-mono" placeholder="US89370400440532013000" required>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Transfer Purpose</label>
                                            <input type="text" id="wirePurpose" name="wirePurpose" class="form-control fg-input" value="Commercial Invoicing">
                                        </div>
                                    </div>
                                </div>

                                <div class="mb-4 pt-3 border-top">
                                    <div class="fg-overline text-muted mb-2">Origin, Device &amp; Compliance Context</div>
                                    <div class="row g-3">
                                        <div class="col-md-6">
                                            <label class="fg-label">Destination Location / Country</label>
                                            <input type="text" id="wireLocation" name="location" class="form-control fg-input" placeholder="London, UK" value="London, UK" required>
                                            <div class="form-text small">High-risk jurisdictions (e.g. Lagos, NG) elevate anomaly scoring.</div>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Device Fingerprint Hash</label>
                                            <input type="text" id="wireDevice" name="deviceFingerprint" class="form-control fg-input fg-mono" value="dev-fp-john-laptop" required>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Transfer Category</label>
                                            <select id="wireCategory" name="category" class="form-select fg-select">
                                                <option value="BUSINESS">Corporate Settlement</option>
                                                <option value="REAL_ESTATE">Real Estate Escrow</option>
                                                <option value="INVESTMENT">Capital Investment</option>
                                            </select>
                                        </div>
                                        <div class="col-md-6">
                                            <label class="fg-label">Pipeline Mode</label>
                                            <div class="p-2 px-3 rounded-3 border bg-light">
                                                <div class="form-check mb-0">
                                                    <input class="form-check-input" type="checkbox" name="asyncEvaluation" value="true" id="asyncCheckWire">
                                                    <label class="form-check-label small text-dark" for="asyncCheckWire">
                                                        Async Worker Queue
                                                    </label>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <div class="d-flex justify-content-end">
                                    <button type="submit" class="fg-btn fg-btn-primary px-4" data-loading-text="Screening Wire Transfer...">
                                        <i class="bi bi-bank2"></i>
                                        <span>Authorize &amp; Transmit Wire</span>
                                    </button>
                                </div>
                            </form>
                        </div>

                    </div>
                </div>
            </div>
        </div>

        <!-- Right Column: Real-Time Risk Assessment Feedback Panel -->
        <div class="col-lg-5">
            <div class="fg-card mb-4">
                <div class="fg-card-header">
                    <h2 class="h6 fw-bold text-dark mb-0">
                        <i class="bi bi-activity text-primary me-2"></i>Risk Assessment Result
                    </h2>
                    <span class="fg-mono small text-muted">Engine Output</span>
                </div>

                <div class="fg-card-body">
                    <c:choose>
                        <c:when test="${not empty evaluatedTx}">
                            <fmt:formatNumber var="scorePercent" value="${evaluatedTx.riskScore * 100}" maxFractionDigits="0"/>
                            <fmt:formatNumber var="formattedScore" value="${evaluatedTx.riskScore}" pattern="0.00"/>

                            <c:choose>
                                <c:when test="${evaluatedTx.status == 'APPROVED'}">
                                    <div class="p-3 rounded-3 mb-3" style="background: var(--fg-approved-bg); border: 1px solid var(--fg-approved-border);">
                                        <div class="d-flex align-items-center gap-2 text-success fw-bold mb-1">
                                            <i class="bi bi-check-circle-fill fs-5"></i>
                                            <span>PAYMENT APPROVED</span>
                                        </div>
                                        <div class="small text-dark">Transaction cleared security screening with nominal risk.</div>
                                    </div>
                                    <c:set var="barColor" value="#059669"/>
                                </c:when>
                                <c:when test="${evaluatedTx.status == 'MONITOR'}">
                                    <div class="p-3 rounded-3 mb-3" style="background: var(--fg-primary-soft); border: 1px solid #bfdbfe;">
                                        <div class="d-flex align-items-center gap-2 text-primary fw-bold mb-1">
                                            <i class="bi bi-eye-fill fs-5"></i>
                                            <span>APPROVED &amp; MONITORED</span>
                                        </div>
                                        <div class="small text-dark">Approved with mild variance logged for routine behavioral monitoring.</div>
                                    </div>
                                    <c:set var="barColor" value="#2563eb"/>
                                </c:when>
                                <c:when test="${evaluatedTx.status == 'REVIEW'}">
                                    <div class="p-3 rounded-3 mb-3" style="background: var(--fg-review-bg); border: 1px solid var(--fg-review-border);">
                                        <div class="d-flex align-items-center gap-2 text-warning fw-bold mb-1">
                                            <i class="bi bi-exclamation-triangle-fill fs-5"></i>
                                            <span>UNDER REVIEW</span>
                                        </div>
                                        <div class="small text-dark">
                                            <c:out value="${not empty successMessage ? successMessage : 'Elevated anomaly markers flagged for analyst triage.'}"/>
                                        </div>
                                    </div>
                                    <c:set var="barColor" value="#d97706"/>
                                </c:when>
                                <c:otherwise>
                                    <div class="p-3 rounded-3 mb-3" style="background: var(--fg-blocked-bg); border: 1px solid var(--fg-blocked-border);">
                                        <div class="d-flex align-items-center gap-2 text-danger fw-bold mb-1">
                                            <i class="bi bi-shield-x fs-5"></i>
                                            <span>TRANSACTION BLOCKED</span>
                                        </div>
                                        <div class="small text-dark">Critical fraud threshold exceeded. Settlement halted pre-clearing.</div>
                                    </div>
                                    <c:set var="barColor" value="#dc2626"/>
                                </c:otherwise>
                            </c:choose>

                            <!-- Risk Score Meter -->
                            <div class="mb-3">
                                <div class="d-flex justify-content-between align-items-center mb-1">
                                    <span class="small fw-semibold text-muted">Computed Risk Score</span>
                                    <span class="fg-mono fw-bold" style="color: ${barColor};">${formattedScore} (${scorePercent}%)</span>
                                </div>
                                <div class="fg-gauge-track">
                                    <div class="fg-gauge-fill" style="width: ${scorePercent}%; background-color: ${barColor};"></div>
                                </div>
                            </div>

                            <!-- Structured Telemetry Details -->
                            <div class="border rounded-3 p-3 bg-light small">
                                <div class="d-flex justify-content-between py-1 border-bottom">
                                    <span class="text-muted">Transaction ID</span>
                                    <span class="fg-mono fw-semibold text-dark"><c:out value="${evaluatedTx.transactionId}"/></span>
                                </div>
                                <div class="d-flex justify-content-between py-1 border-bottom">
                                    <span class="text-muted">Detection Engine</span>
                                    <span class="fg-mono fw-semibold text-primary">
                                        <c:out value="${not empty evaluatedTx.decisionEngine ? evaluatedTx.decisionEngine : 'ASYNC_QUEUE'}"/>
                                    </span>
                                </div>
                                <div class="d-flex justify-content-between py-1 border-bottom">
                                    <span class="text-muted">Amount</span>
                                    <span class="fg-mono fw-semibold text-dark">$<fmt:formatNumber value="${evaluatedTx.amount}" pattern="#,##0.00"/> ${evaluatedTx.currency}</span>
                                </div>
                                <div class="pt-2">
                                    <div class="text-muted mb-1">Contributing Risk Factors</div>
                                    <c:choose>
                                        <c:when test="${not empty evaluatedTx.riskFactors}">
                                            <ul class="list-unstyled mb-0 text-dark">
                                                <c:forEach var="rf" items="${evaluatedTx.riskFactors}">
                                                    <li class="mb-1">
                                                        <i class="bi bi-exclamation-circle text-primary me-1"></i>
                                                        <c:out value="${rf.userExplanation}"/>
                                                    </li>
                                                </c:forEach>
                                            </ul>
                                        </c:when>
                                        <c:otherwise>
                                            <div class="text-dark fw-medium">
                                                <c:out value="${not empty evaluatedTx.evaluationNotes ? evaluatedTx.evaluationNotes : 'Queued for asynchronous worker scoring.'}"/>
                                            </div>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>

                            <div class="mt-3 d-flex gap-2">
                                <a href="${pageContext.request.contextPath}/user/dashboard" class="fg-btn fg-btn-soft fg-btn-sm flex-fill">
                                    View in Ledger
                                </a>
                                <a href="${pageContext.request.contextPath}/alerts" class="fg-btn fg-btn-outline fg-btn-sm flex-fill">
                                    Inspect Alerts
                                </a>
                            </div>
                        </c:when>

                        <c:otherwise>
                            <div class="text-center py-4">
                                <div class="d-inline-flex align-items-center justify-content-center rounded-circle bg-light text-primary mb-3" style="width: 56px; height: 56px;">
                                    <i class="bi bi-radar fs-3"></i>
                                </div>
                                <h3 class="h6 fw-bold text-dark mb-1">Awaiting Payment Submission</h3>
                                <p class="small text-muted mb-0">
                                    Complete the payment form to observe real-time risk score calculation, verdict badges, and diagnostic feature attribution.
                                </p>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- Security Guardrails Info Plate -->
            <div class="fg-navy-panel p-4">
                <span class="fg-overline" style="color: #93c5fd;">Active Screening Pipeline</span>
                <h3 class="h6 fw-bold text-white mt-1 mb-3">Automated Checks Applied</h3>
                <ul class="list-unstyled small mb-0 d-flex flex-column gap-2" style="color: #cbd5e1;">
                    <li class="d-flex align-items-center gap-2">
                        <i class="bi bi-check2-circle text-info"></i>
                        <span>Polymorphic base risk per rail (<code class="text-info">CreditCard</code> vs <code class="text-info">Wire</code>)</span>
                    </li>
                    <li class="d-flex align-items-center gap-2">
                        <i class="bi bi-check2-circle text-info"></i>
                        <span>Statistical Z-Score &amp; velocity burst window checks</span>
                    </li>
                    <li class="d-flex align-items-center gap-2">
                        <i class="bi bi-check2-circle text-info"></i>
                        <span>Haversine travel feasibility &amp; mule fan-in graph scoring</span>
                    </li>
                    <li class="d-flex align-items-center gap-2">
                        <i class="bi bi-check2-circle text-info"></i>
                        <span>PreparedStatement JDBC ACID transaction commit</span>
                    </li>
                </ul>
            </div>
        </div>

    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
<script>
    // Bootstrap client validation
    document.querySelectorAll(".needs-validation").forEach(function (form) {
        form.addEventListener("submit", function (event) {
            if (!form.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
                form.classList.add("was-validated");
                const btn = form.querySelector('button[type="submit"]');
                if (btn && btn.dataset.originalHtml) {
                    btn.disabled = false;
                    btn.innerHTML = btn.dataset.originalHtml;
                }
            }
        });
    });

    function fillPreset(type) {
        if (type === "safeCard") {
            const tabBtn = document.getElementById("card-tab");
            bootstrap.Tab.getOrCreateInstance(tabBtn).show();
            document.getElementById("ccAmount").value = "85.00";
            document.getElementById("ccLast4").value = "4242";
            document.getElementById("ccNetwork").value = "VISA";
            document.getElementById("ccZip").value = "10001";
            document.getElementById("ccCvv").checked = true;
            document.getElementById("ccLocation").value = "New York, US";
            document.getElementById("ccDevice").value = "dev-fp-john-laptop";
            document.getElementById("ccCategory").value = "RETAIL";
            FraudGuardUI.toast("Loaded safe domestic retail card preset.", "success");
        } else if (type === "riskyWire") {
            const tabBtn = document.getElementById("wire-tab");
            bootstrap.Tab.getOrCreateInstance(tabBtn).show();
            document.getElementById("wireAmount").value = "45000.00";
            document.getElementById("wireBank").value = "Apex International Bank";
            document.getElementById("wireSwift").value = "APEXNG22";
            document.getElementById("wireAccount").value = "MULE-OFFSHORE-902";
            document.getElementById("wirePurpose").value = "Urgent Offshore Settlement";
            document.getElementById("wireLocation").value = "Lagos, NG";
            document.getElementById("wireDevice").value = "dev-fp-unknown-proxy";
            document.getElementById("wireCategory").value = "INVESTMENT";
            FraudGuardUI.toast("Loaded high-risk offshore wire transfer preset.", "warning");
        }
    }
</script>
</body>
</html>
