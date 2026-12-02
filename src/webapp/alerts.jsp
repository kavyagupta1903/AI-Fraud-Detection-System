<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Security Incident Center | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<%-- Compute live alert counts via JSTL from backend alerts list --%>
<c:set var="totalAlerts" value="0"/>
<c:set var="criticalAlerts" value="0"/>
<c:set var="highMedAlerts" value="0"/>
<c:set var="unreadAlerts" value="0"/>
<c:forEach var="al" items="${alerts}">
    <c:set var="totalAlerts" value="${totalAlerts + 1}"/>
    <c:if test="${al.severity == 'CRITICAL'}"><c:set var="criticalAlerts" value="${criticalAlerts + 1}"/></c:if>
    <c:if test="${al.severity == 'HIGH' || al.severity == 'MEDIUM'}"><c:set var="highMedAlerts" value="${highMedAlerts + 1}"/></c:if>
    <c:if test="${not al.read}"><c:set var="unreadAlerts" value="${unreadAlerts + 1}"/></c:if>
</c:forEach>

<!-- Top Navigation -->
<nav class="navbar navbar-expand-lg fg-topnav sticky-top">
    <div class="container-xxl px-4">
        <a class="fg-brand" href="${pageContext.request.contextPath}/${sessionScope.role == 'ADMIN' ? 'admin/dashboard' : 'user/dashboard'}">
            <span class="fg-brand-icon"><i class="bi bi-shield-exclamation"></i></span>
            <span class="fg-brand-text text-dark">
                FRAUDGUARD <span class="text-primary">AI</span>
                <span class="fg-brand-sub text-muted">Incident Response</span>
            </span>
        </a>

        <div class="d-flex align-items-center gap-2 ms-auto">
            <c:choose>
                <c:when test="${sessionScope.role == 'ADMIN'}">
                    <a href="${pageContext.request.contextPath}/admin/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">
                        <i class="bi bi-arrow-left"></i> Admin Overview
                    </a>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/user/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">
                        <i class="bi bi-arrow-left"></i> Member Dashboard
                    </a>
                </c:otherwise>
            </c:choose>

            <div class="dropdown">
                <button class="fg-btn fg-btn-outline fg-btn-sm dropdown-toggle" type="button" data-bs-toggle="dropdown">
                    <i class="bi bi-person-circle text-primary"></i>
                    <span><c:out value="${sessionScope.username}"/></span>
                </button>
                <ul class="dropdown-menu dropdown-menu-end shadow-sm border">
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

<main class="container-xxl px-4 py-4 fg-fade-in" style="max-width: 1120px;">

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger d-flex align-items-center gap-2 rounded-3 mb-4">
            <i class="bi bi-exclamation-triangle-fill"></i>
            <span><c:out value="${errorMessage}"/></span>
        </div>
    </c:if>

    <!-- Header -->
    <div class="d-flex justify-content-between align-items-end flex-wrap gap-3 mb-4">
        <div>
            <span class="fg-overline text-danger d-block mb-1">Priority Triage Queue</span>
            <h1 class="fg-serif h2 fw-semibold text-dark mb-1">Security Incident Management</h1>
            <p class="text-muted small mb-0">
                Real-time escalations ordered by severity and chronological priority from the detection pipeline.
            </p>
        </div>
        <a href="${pageContext.request.contextPath}/alerts" class="fg-btn fg-btn-outline fg-btn-sm">
            <i class="bi bi-arrow-clockwise"></i> Refresh Feed
        </a>
    </div>

    <!-- Summary KPI Row -->
    <div class="row g-3 mb-4">
        <div class="col-6 col-md-3">
            <div class="fg-kpi-card">
                <div class="fg-kpi-label mb-1">Total Incidents</div>
                <div class="fg-kpi-value fg-mono">${totalAlerts}</div>
                <div class="fg-kpi-meta">Historical + active notices</div>
            </div>
        </div>
        <div class="col-6 col-md-3">
            <div class="fg-kpi-card">
                <div class="fg-kpi-label mb-1">Critical Priority</div>
                <div class="fg-kpi-value fg-mono text-danger">${criticalAlerts}</div>
                <div class="fg-kpi-meta">Immediate block triggers</div>
            </div>
        </div>
        <div class="col-6 col-md-3">
            <div class="fg-kpi-card">
                <div class="fg-kpi-label mb-1">High &amp; Medium</div>
                <div class="fg-kpi-value fg-mono text-warning">${highMedAlerts}</div>
                <div class="fg-kpi-meta">Escalated for review</div>
            </div>
        </div>
        <div class="col-6 col-md-3">
            <div class="fg-kpi-card">
                <div class="fg-kpi-label mb-1">Unread Notices</div>
                <div class="fg-kpi-value fg-mono text-primary">${unreadAlerts}</div>
                <div class="fg-kpi-meta">Awaiting acknowledgment</div>
            </div>
        </div>
    </div>

    <!-- Alert Feed Card -->
    <div class="fg-card">
        <div class="fg-card-header">
            <div class="d-flex flex-wrap gap-1" id="alertFilterGroup">
                <button type="button" class="fg-btn fg-btn-navy fg-btn-sm alert-filter-btn active" data-filter="ALL">All</button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm alert-filter-btn" data-filter="CRITICAL">Critical</button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm alert-filter-btn" data-filter="HIGH">High</button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm alert-filter-btn" data-filter="MEDIUM">Medium</button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm alert-filter-btn" data-filter="UNREAD">Unread Only</button>
            </div>

            <div class="input-group input-group-sm" style="width: 240px;">
                <span class="input-group-text bg-white text-muted"><i class="bi bi-search"></i></span>
                <input type="text" id="alertSearchInput" class="form-control" placeholder="Filter by TX ID or reason...">
            </div>
        </div>

        <div class="fg-card-body">
            <div class="d-flex flex-column gap-3" id="alertList">
                <c:forEach var="al" items="${alerts}">
                    <c:set var="severityBarPct"
                           value="${al.severity == 'CRITICAL' ? 95 : (al.severity == 'HIGH' ? 78 : (al.severity == 'MEDIUM' ? 58 : 30))}"/>
                    <c:set var="severityBarColor"
                           value="${al.severity == 'CRITICAL' ? '#dc2626' : (al.severity == 'HIGH' ? '#ea580c' : (al.severity == 'MEDIUM' ? '#d97706' : '#2563eb'))}"/>

                    <div class="fg-alert-card alert-row ${al.severity == 'CRITICAL' ? 'fg-alert-critical' : (al.severity == 'HIGH' ? 'fg-alert-high' : (al.severity == 'MEDIUM' ? 'fg-alert-medium' : 'fg-alert-low'))}"
                         data-severity="${al.severity}"
                         data-unread="${not al.read}"
                         data-search="${al.transactionId} ${al.alertReason} ${al.userId}">

                        <div class="d-flex justify-content-between align-items-start gap-3 flex-wrap">
                            <div class="flex-grow-1" style="min-width: 240px;">
                                <div class="d-flex flex-wrap align-items-center gap-2 mb-2">
                                    <span class="fg-badge ${al.severity == 'CRITICAL' ? 'fg-badge-blocked' : (al.severity == 'HIGH' || al.severity == 'MEDIUM' ? 'fg-badge-review' : 'fg-badge-info')}">
                                        <i class="bi ${al.severity == 'CRITICAL' ? 'bi-exclamation-octagon-fill' : 'bi-exclamation-triangle-fill'}"></i>
                                        ${al.severity} PRIORITY
                                    </span>

                                    <span class="fg-mono small fw-semibold text-primary">
                                        TX: <c:out value="${al.transactionId}"/>
                                    </span>

                                    <c:choose>
                                        <c:when test="${al.read}">
                                            <span class="fg-badge fg-badge-approved">
                                                <i class="bi bi-check2-all"></i> Acknowledged
                                            </span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="fg-badge fg-badge-violet">
                                                <i class="bi bi-dot"></i> Unread
                                            </span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>

                                <div class="text-dark fw-medium mb-2">
                                    <c:out value="${al.alertReason}"/>
                                </div>

                                <!-- Severity / Risk Visualization Bar -->
                                <div class="d-flex align-items-center gap-3 mb-2" style="max-width: 340px;">
                                    <span class="small text-muted" style="font-size: 0.74rem;">Threat Index</span>
                                    <div class="fg-gauge-track flex-grow-1" style="height: 6px;">
                                        <div class="fg-gauge-fill" style="width: ${severityBarPct}%; background-color: ${severityBarColor};"></div>
                                    </div>
                                    <span class="fg-mono small fw-semibold" style="color: ${severityBarColor};">${severityBarPct}%</span>
                                </div>

                                <div class="d-flex flex-wrap align-items-center gap-3 small text-muted fg-mono" style="font-size: 0.76rem;">
                                    <span><i class="bi bi-clock me-1"></i><fmt:formatDate value="${al.createdAt}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
                                    <span><i class="bi bi-person me-1"></i>Account User #${al.userId}</span>
                                </div>
                            </div>

                            <div class="d-flex align-items-center gap-2">
                                <c:if test="${sessionScope.role == 'ADMIN'}">
                                    <a href="${pageContext.request.contextPath}/admin/investigation?txId=${al.transactionId}"
                                       class="fg-btn fg-btn-soft fg-btn-sm">
                                        <i class="bi bi-search"></i> Investigate
                                    </a>
                                </c:if>
                                <c:if test="${not al.read}">
                                    <form action="${pageContext.request.contextPath}/alerts" method="POST" class="fg-loading-form">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="alertId" value="${al.alertId}">
                                        <button type="submit"
                                                class="fg-btn fg-btn-outline fg-btn-sm"
                                                data-loading-text="Updating...">
                                            <i class="bi bi-check2-circle text-success"></i>
                                            <span>Mark Read</span>
                                        </button>
                                    </form>
                                </c:if>
                            </div>
                        </div>
                    </div>
                </c:forEach>

                <c:if test="${empty alerts}">
                    <div class="text-center py-5">
                        <i class="bi bi-shield-check fs-1 text-success d-block mb-2"></i>
                        <h3 class="h5 fw-bold text-dark">All Clear — Zero Active Security Incidents</h3>
                        <p class="small text-muted mb-0">
                            The fraud detection pipeline has not logged any suspicious incidents for this scope.
                        </p>
                    </div>
                </c:if>

                <div id="alertsNoMatch" class="text-center py-4 text-muted" style="display: none;">
                    <i class="bi bi-search fs-3 d-block mb-1"></i>
                    No alerts match your current filter.
                </div>
            </div>
        </div>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
<script>
    (function () {
        let activeFilter = "ALL";
        const buttons = document.querySelectorAll(".alert-filter-btn");
        const searchInput = document.getElementById("alertSearchInput");
        const rows = document.querySelectorAll(".alert-row");
        const noMatch = document.getElementById("alertsNoMatch");

        function filterAlerts() {
            const q = (searchInput.value || "").trim().toLowerCase();
            let visible = 0;

            rows.forEach(function (row) {
                let matchCat = true;
                if (activeFilter === "UNREAD") {
                    matchCat = row.dataset.unread === "true";
                } else if (activeFilter !== "ALL") {
                    matchCat = row.dataset.severity === activeFilter;
                }
                const matchText = !q || (row.dataset.search || "").toLowerCase().includes(q);
                const show = matchCat && matchText;
                row.style.display = show ? "" : "none";
                if (show) visible++;
            });

            if (noMatch && rows.length > 0) {
                noMatch.style.display = visible === 0 ? "block" : "none";
            }
        }

        buttons.forEach(function (btn) {
            btn.addEventListener("click", function () {
                buttons.forEach(function (b) {
                    b.classList.remove("fg-btn-navy", "active");
                    b.classList.add("fg-btn-soft");
                });
                btn.classList.remove("fg-btn-soft");
                btn.classList.add("fg-btn-navy", "active");
                activeFilter = btn.dataset.filter;
                filterAlerts();
            });
        });

        if (searchInput) {
            searchInput.addEventListener("input", filterAlerts);
        }
    })();
</script>
</body>
</html>
