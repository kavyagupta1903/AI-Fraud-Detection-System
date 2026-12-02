<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Member Dashboard | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<c:set var="totalTxCount" value="0"/>
<c:set var="approvedTxCount" value="0"/>
<c:set var="reviewTxCount" value="0"/>
<c:set var="blockedTxCount" value="0"/>
<c:forEach var="t" items="${transactions}">
    <c:set var="totalTxCount" value="${totalTxCount + 1}"/>
    <c:choose>
        <c:when test="${t.status == 'APPROVED' || t.status == 'MONITOR'}"><c:set var="approvedTxCount" value="${approvedTxCount + 1}"/></c:when>
        <c:when test="${t.status == 'REVIEW'}"><c:set var="reviewTxCount" value="${reviewTxCount + 1}"/></c:when>
        <c:otherwise><c:set var="blockedTxCount" value="${blockedTxCount + 1}"/></c:otherwise>
    </c:choose>
</c:forEach>

<c:set var="unreadAlertCount" value="${not empty unreadNotifs ? unreadNotifs : 0}"/>

<!-- Top Banking Navigation -->
<nav class="navbar navbar-expand-lg fg-topnav sticky-top">
    <div class="container-xxl px-4">
        <a class="fg-brand" href="${pageContext.request.contextPath}/user/dashboard">
            <span class="fg-brand-icon"><i class="bi bi-shield-check"></i></span>
            <span class="fg-brand-text text-dark">
                FRAUDGUARD <span class="text-primary">AI</span>
                <span class="fg-brand-sub text-muted">Member Banking</span>
            </span>
        </a>

        <button class="navbar-toggler border-0" type="button" data-bs-toggle="collapse" data-bs-target="#userNavbar">
            <span class="navbar-toggler-icon"></span>
        </button>

        <div class="collapse navbar-collapse pb-3 pb-lg-0" id="userNavbar">
            <ul class="navbar-nav mx-auto gap-1 mt-2 mt-lg-0">
                <li class="nav-item">
                    <a class="nav-link active" href="${pageContext.request.contextPath}/user/dashboard">
                        <i class="bi bi-grid-1x2 me-1"></i> Dashboard
                    </a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="#history">
                        <i class="bi bi-clock-history me-1"></i> Transaction History
                    </a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="${pageContext.request.contextPath}/transactions/new">
                        <i class="bi bi-send me-1"></i> New Payment
                    </a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="${pageContext.request.contextPath}/user/security">
                        <i class="bi bi-shield-lock me-1"></i> Security Centre
                    </a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="${pageContext.request.contextPath}/alerts">
                        <i class="bi bi-exclamation-diamond me-1"></i> Alerts
                    </a>
                </li>
            </ul>

            <div class="d-flex align-items-center gap-2 mt-3 mt-lg-0">
                <a href="${pageContext.request.contextPath}/user/security"
                   class="fg-btn fg-btn-soft fg-btn-sm position-relative"
                   title="Security Notification Centre">
                    <i class="bi bi-bell"></i>
                    <c:if test="${unreadAlertCount > 0}">
                        <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
                            ${unreadAlertCount}
                        </span>
                    </c:if>
                </a>

                <a href="${pageContext.request.contextPath}/transactions/new" class="fg-btn fg-btn-primary fg-btn-sm">
                    <i class="bi bi-plus-lg"></i>
                    <span>Send Payment</span>
                </a>

                <div class="dropdown">
                    <button class="fg-btn fg-btn-outline fg-btn-sm dropdown-toggle" type="button" data-bs-toggle="dropdown">
                        <i class="bi bi-person-circle text-primary"></i>
                        <span><c:out value="${sessionScope.username}"/></span>
                    </button>
                    <ul class="dropdown-menu dropdown-menu-end shadow-sm border">
                        <li class="px-3 py-2 border-bottom">
                            <div class="small fw-bold text-dark"><c:out value="${sessionScope.username}"/></div>
                            <div class="fg-mono text-muted" style="font-size: 0.72rem;">Role: ${sessionScope.role}</div>
                        </li>
                        <c:if test="${sessionScope.role == 'ADMIN'}">
                            <li>
                                <a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/admin/dashboard">
                                    <i class="bi bi-speedometer2 me-2 text-primary"></i>Admin Intelligence Console
                                </a>
                            </li>
                        </c:if>
                        <li>
                            <a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/user/security">
                                <i class="bi bi-shield-lock me-2 text-primary"></i>Transaction Security Centre
                            </a>
                        </li>
                        <li>
                            <a class="dropdown-item small py-2" href="${pageContext.request.contextPath}/alerts">
                                <i class="bi bi-bell me-2 text-warning"></i>Fraud Alerts
                            </a>
                        </li>
                        <li><hr class="dropdown-divider my-1"></li>
                        <li>
                            <a class="dropdown-item small py-2 text-danger" href="${pageContext.request.contextPath}/logout">
                                <i class="bi bi-box-arrow-right me-2"></i>Sign Out
                            </a>
                        </li>
                    </ul>
                </div>
            </div>
        </div>
    </div>
</nav>

<main class="container-xxl px-4 py-4 fg-fade-in">

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger d-flex align-items-center gap-2 rounded-3 mb-4">
            <i class="bi bi-exclamation-triangle-fill"></i>
            <span><c:out value="${errorMessage}"/></span>
        </div>
    </c:if>

    <!-- Active Security Alerts Banner -->
    <c:if test="${not empty alerts}">
        <div class="fg-card mb-4 border-danger" style="border-color: var(--fg-blocked-border) !important;">
            <div class="fg-card-header bg-danger bg-opacity-10">
                <div class="d-flex align-items-center gap-2 text-danger fw-bold">
                    <i class="bi bi-exclamation-octagon-fill"></i>
                    <span>Security Notice: Unusual Activity Detected on Your Account</span>
                </div>
                <div class="d-flex gap-2">
                    <a href="${pageContext.request.contextPath}/user/security" class="fg-btn fg-btn-outline fg-btn-sm">
                        Security Centre
                    </a>
                    <a href="${pageContext.request.contextPath}/alerts" class="fg-btn fg-btn-outline fg-btn-sm">
                        Inspect All Alerts <i class="bi bi-arrow-right"></i>
                    </a>
                </div>
            </div>
            <div class="fg-card-body py-2">
                <c:forEach var="al" items="${alerts}" begin="0" end="2">
                    <div class="d-flex justify-content-between align-items-center py-2 border-bottom gap-3 flex-wrap">
                        <div class="d-flex align-items-center gap-2">
                            <span class="fg-badge ${al.severity == 'CRITICAL' ? 'fg-badge-blocked' : 'fg-badge-review'}">
                                ${al.severity}
                            </span>
                            <span class="small text-dark fw-medium"><c:out value="${al.alertReason}"/></span>
                        </div>
                        <span class="fg-mono text-muted" style="font-size: 0.75rem;">
                            <fmt:formatDate value="${al.createdAt}" pattern="yyyy-MM-dd HH:mm"/>
                        </span>
                    </div>
                </c:forEach>
            </div>
        </div>
    </c:if>

    <!-- Welcome Hero + Account Security Shield Card -->
    <div class="row g-4 mb-4">
        <div class="col-lg-8">
            <div class="fg-card h-100 p-4 d-flex flex-column justify-content-between">
                <div>
                    <div class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-2">
                        <span class="fg-overline text-primary">Account Overview</span>
                        <span class="fg-live-pill">
                            <span class="fg-pulse-dot"></span>
                            Real-Time Guard Active
                        </span>
                    </div>
                    <h1 class="fg-serif h2 fw-semibold text-dark mb-2">
                        Welcome back, <c:out value="${sessionScope.username}"/>
                    </h1>
                    <p class="text-muted mb-4" style="max-width: 580px;">
                        Every card payment and wire transfer is screened in real time using behavioral baselines,
                        impossible-travel checks, device verification, and configurable rule heuristics.
                    </p>
                </div>
                <div class="d-flex flex-wrap gap-2">
                    <a href="${pageContext.request.contextPath}/transactions/new" class="fg-btn fg-btn-primary">
                        <i class="bi bi-send-fill"></i>
                        <span>Initiate Payment</span>
                    </a>
                    <a href="${pageContext.request.contextPath}/user/security" class="fg-btn fg-btn-soft">
                        <i class="bi bi-shield-check"></i>
                        <span>Security Centre</span>
                    </a>
                    <a href="${pageContext.request.contextPath}/transactions/export?q=${param.q}&status=${param.status}&type=${param.type}&startDate=${param.startDate}&endDate=${param.endDate}"
                       class="fg-btn fg-btn-outline">
                        <i class="bi bi-download"></i>
                        <span>Export My CSV</span>
                    </a>
                </div>
            </div>
        </div>

        <!-- Account Security Shield Card -->
        <div class="col-lg-4">
            <div class="fg-navy-panel h-100 p-4 d-flex flex-column justify-content-between">
                <div class="d-flex align-items-start justify-content-between gap-3">
                    <div>
                        <span class="fg-overline" style="color: #93c5fd;">Account Protection</span>
                        <h3 class="h5 fw-bold text-white mt-1 mb-1">
                            <c:choose>
                                <c:when test="${blockedTxCount > 0 || unreadAlertCount > 0}">Elevated Monitoring</c:when>
                                <c:otherwise>Shield Verified</c:otherwise>
                            </c:choose>
                        </h3>
                        <p class="small mb-0" style="color: #cbd5e1;">
                            Behavioral &amp; Device Guard Active
                        </p>
                    </div>
                    <div class="p-2 rounded-3" style="background: rgba(59, 130, 246, 0.16); border: 1px solid rgba(96, 165, 250, 0.3);">
                        <svg width="36" height="36" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                            <path d="M12 2L4 5.5V11.5C4 16.8 7.4 21.6 12 23C16.6 21.6 20 16.8 20 11.5V5.5L12 2Z"
                                  stroke="#60a5fa" stroke-width="1.8" fill="rgba(37, 99, 235, 0.25)"/>
                            <path d="M9 12.2L11.2 14.4L15.5 9.8" stroke="#34d399" stroke-width="2"
                                  stroke-linecap="round" stroke-linejoin="round"/>
                        </svg>
                    </div>
                </div>

                <div class="mt-4 pt-3 border-top" style="border-color: rgba(148, 163, 184, 0.18) !important;">
                    <div class="d-flex justify-content-between small mb-1">
                        <span style="color: #94a3b8;">Trusted Devices &amp; Auth Logs</span>
                        <a href="${pageContext.request.contextPath}/user/security" class="text-info text-decoration-none fw-semibold">Manage &rarr;</a>
                    </div>
                    <div class="d-flex justify-content-between small">
                        <span style="color: #94a3b8;">Unread Security Notifications</span>
                        <span class="fg-mono fw-semibold text-white">${unreadAlertCount}</span>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <!-- Account KPI Summary -->
    <div class="row g-3 mb-4">
        <div class="col-6 col-lg-3">
            <div class="fg-kpi-card">
                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                    <span class="fg-kpi-label">Total Transactions</span>
                    <span class="fg-kpi-icon bg-primary bg-opacity-10 text-primary"><i class="bi bi-receipt"></i></span>
                </div>
                <div class="fg-kpi-value fg-mono">${totalTxCount}</div>
                <div class="fg-kpi-meta">Scoped strictly to your account</div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="fg-kpi-card">
                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                    <span class="fg-kpi-label">Approved / Monitor</span>
                    <span class="fg-kpi-icon bg-success bg-opacity-10 text-success"><i class="bi bi-check-circle"></i></span>
                </div>
                <div class="fg-kpi-value fg-mono text-success">${approvedTxCount}</div>
                <div class="fg-kpi-meta">Cleared payments</div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="fg-kpi-card">
                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                    <span class="fg-kpi-label">Under Review</span>
                    <span class="fg-kpi-icon bg-warning bg-opacity-10 text-warning"><i class="bi bi-hourglass-split"></i></span>
                </div>
                <div class="fg-kpi-value fg-mono text-warning">${reviewTxCount}</div>
                <div class="fg-kpi-meta">Pending verification</div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="fg-kpi-card">
                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                    <span class="fg-kpi-label">Blocked</span>
                    <span class="fg-kpi-icon bg-danger bg-opacity-10 text-danger"><i class="bi bi-shield-x"></i></span>
                </div>
                <div class="fg-kpi-value fg-mono text-danger">${blockedTxCount}</div>
                <div class="fg-kpi-meta">Protected pre-clearing</div>
            </div>
        </div>
    </div>

    <!-- Transaction Search, Date/Amount Filtering & History Ledger -->
    <section id="history" class="fg-card">
        <div class="fg-card-header flex-column align-items-stretch gap-3">
            <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
                <div>
                    <h2 class="h5 fw-bold text-dark mb-0">
                        <i class="bi bi-clock-history text-primary me-2"></i>Transaction History &amp; Risk Explanations
                    </h2>
                    <div class="small text-muted">Search by ID, location, date range, amount, status, or rail</div>
                </div>
                <a href="${pageContext.request.contextPath}/transactions/export?q=${param.q}&status=${param.status}&type=${param.type}&startDate=${param.startDate}&endDate=${param.endDate}&minAmount=${param.minAmount}&maxAmount=${param.maxAmount}"
                   class="fg-btn fg-btn-outline fg-btn-sm">
                    <i class="bi bi-download"></i> Export Filtered CSV
                </a>
            </div>

            <!-- Server-Side Query Form (Strictly user-scoped) -->
            <form action="${pageContext.request.contextPath}/user/dashboard" method="GET" class="row g-2 align-items-end">
                <div class="col-md-3">
                    <label class="fg-label">Transaction ID / City</label>
                    <input type="text" name="q" id="userTxSearch" class="form-control form-control-sm fg-input"
                           value="<c:out value='${param.q}'/>" placeholder="TX-ID or location">
                </div>
                <div class="col-6 col-md-2">
                    <label class="fg-label">Status</label>
                    <select name="status" id="userStatusFilter" class="form-select form-select-sm fg-select">
                        <option value="ALL">All Statuses</option>
                        <option value="APPROVED" ${param.status == 'APPROVED' ? 'selected' : ''}>Approved</option>
                        <option value="MONITOR" ${param.status == 'MONITOR' ? 'selected' : ''}>Monitor</option>
                        <option value="REVIEW" ${param.status == 'REVIEW' ? 'selected' : ''}>Under Review</option>
                        <option value="BLOCKED" ${param.status == 'BLOCKED' ? 'selected' : ''}>Blocked</option>
                    </select>
                </div>
                <div class="col-6 col-md-2">
                    <label class="fg-label">Rail Type</label>
                    <select name="type" id="userTypeFilter" class="form-select form-select-sm fg-select">
                        <option value="ALL">All Rails</option>
                        <option value="CREDIT_CARD" ${param.type == 'CREDIT_CARD' ? 'selected' : ''}>Credit Card</option>
                        <option value="WIRE_TRANSFER" ${param.type == 'WIRE_TRANSFER' ? 'selected' : ''}>Wire Transfer</option>
                    </select>
                </div>
                <div class="col-6 col-md-1">
                    <label class="fg-label">Min $</label>
                    <input type="number" step="0.01" name="minAmount" class="form-control form-control-sm fg-input" value="<c:out value='${param.minAmount}'/>" placeholder="0">
                </div>
                <div class="col-6 col-md-1">
                    <label class="fg-label">Max $</label>
                    <input type="number" step="0.01" name="maxAmount" class="form-control form-control-sm fg-input" value="<c:out value='${param.maxAmount}'/>" placeholder="Any">
                </div>
                <div class="col-6 col-md-1">
                    <label class="fg-label">From</label>
                    <input type="date" name="startDate" class="form-control form-control-sm fg-input" value="<c:out value='${param.startDate}'/>">
                </div>
                <div class="col-6 col-md-2 d-flex gap-1">
                    <button type="submit" class="fg-btn fg-btn-primary fg-btn-sm flex-fill">Search</button>
                    <a href="${pageContext.request.contextPath}/user/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">Reset</a>
                </div>
            </form>
        </div>

        <div class="table-responsive">
            <table class="table fg-table" id="userTxTable">
                <thead>
                <tr>
                    <th>Transaction ID</th>
                    <th>Type &amp; Details</th>
                    <th>Amount</th>
                    <th>Location / IP</th>
                    <th>Date &amp; Time</th>
                    <th>Risk Score</th>
                    <th>Status</th>
                    <th>Risk Explanation</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="tx" items="${transactions}">
                    <tr class="user-tx-row"
                        data-status="${tx.status}"
                        data-type="${tx.transactionType}"
                        data-search="${tx.transactionId} ${tx.location} ${tx.ipAddress} ${tx.transactionDetails} ${tx.evaluationNotes}">
                        <td class="fg-mono fw-semibold text-primary">
                            <c:out value="${tx.transactionId}"/>
                        </td>
                        <td>
                            <div class="fw-semibold text-dark">
                                <c:choose>
                                    <c:when test="${tx.transactionType == 'CREDIT_CARD'}">
                                        <i class="bi bi-credit-card text-primary me-1"></i>Credit Card
                                    </c:when>
                                    <c:otherwise>
                                        <i class="bi bi-bank text-info me-1"></i>Wire Transfer
                                    </c:otherwise>
                                </c:choose>
                            </div>
                            <div class="small text-muted text-truncate" style="max-width: 230px;" title="${tx.transactionDetails}">
                                <c:out value="${tx.transactionDetails}"/>
                            </div>
                        </td>
                        <td class="fg-mono fw-bold text-dark text-nowrap">
                            $<fmt:formatNumber value="${tx.amount}" pattern="#,##0.00"/>
                            <span class="text-muted small fw-normal">${tx.currency}</span>
                        </td>
                        <td>
                            <div class="fw-medium text-dark"><c:out value="${tx.location}"/></div>
                            <div class="fg-mono text-muted" style="font-size: 0.74rem;"><c:out value="${tx.ipAddress}"/></div>
                        </td>
                        <td class="fg-mono small text-muted text-nowrap">
                            <fmt:formatDate value="${tx.timestamp}" pattern="yyyy-MM-dd HH:mm"/>
                        </td>
                        <td>
                            <span class="fg-risk-score ${tx.riskScore >= 0.90 ? 'fg-badge-blocked' : (tx.riskScore >= 0.70 ? 'fg-badge-review' : (tx.riskScore >= 0.30 ? 'fg-badge-info' : 'fg-badge-approved'))}">
                                <fmt:formatNumber value="${tx.riskScore}" pattern="0.00"/>
                            </span>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${tx.status == 'APPROVED'}">
                                    <span class="fg-badge fg-badge-approved"><i class="bi bi-check-circle-fill"></i> APPROVED</span>
                                </c:when>
                                <c:when test="${tx.status == 'MONITOR'}">
                                    <span class="fg-badge fg-badge-info"><i class="bi bi-eye-fill"></i> MONITOR</span>
                                </c:when>
                                <c:when test="${tx.status == 'REVIEW'}">
                                    <span class="fg-badge fg-badge-review"><i class="bi bi-exclamation-triangle-fill"></i> UNDER_REVIEW</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="fg-badge fg-badge-blocked"><i class="bi bi-x-octagon-fill"></i> BLOCKED</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td style="min-width: 240px; max-width: 310px;">
                            <c:choose>
                                <c:when test="${not empty tx.riskFactors}">
                                    <ul class="list-unstyled mb-0 small text-dark">
                                        <c:forEach var="rf" items="${tx.riskFactors}" begin="0" end="2">
                                            <li class="mb-1"><i class="bi bi-dot text-primary"></i><c:out value="${rf.userExplanation}"/></li>
                                        </c:forEach>
                                    </ul>
                                </c:when>
                                <c:otherwise>
                                    <span class="small text-muted">
                                        <c:choose>
                                            <c:when test="${tx.status == 'APPROVED'}">Matched normal account behavior and trusted security checks.</c:when>
                                            <c:otherwise><c:out value="${tx.evaluationNotes}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>

                <c:if test="${empty transactions}">
                    <tr>
                        <td colspan="8" class="text-center py-5">
                            <i class="bi bi-receipt fs-1 text-muted d-block mb-2"></i>
                            <div class="fw-semibold text-dark">No matching transactions found</div>
                            <p class="small text-muted mb-3">Try resetting your filters or initiate a new payment.</p>
                            <a href="${pageContext.request.contextPath}/transactions/new" class="fg-btn fg-btn-primary fg-btn-sm">
                                <i class="bi bi-plus-circle"></i> Initiate Payment
                            </a>
                        </td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </section>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
</body>
</html>
