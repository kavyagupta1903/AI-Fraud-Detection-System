<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Transaction Security Centre | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<nav class="navbar navbar-expand-lg fg-topnav sticky-top">
    <div class="container-xxl px-4">
        <a class="fg-brand" href="${pageContext.request.contextPath}/user/dashboard">
            <span class="fg-brand-icon"><i class="bi bi-shield-check"></i></span>
            <span class="fg-brand-text text-dark">
                FRAUDGUARD <span class="text-primary">AI</span>
                <span class="fg-brand-sub text-muted">Security Centre</span>
            </span>
        </a>
        <div class="d-flex align-items-center gap-2 ms-auto">
            <a href="${pageContext.request.contextPath}/user/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">
                <i class="bi bi-arrow-left"></i> Member Dashboard
            </a>
            <a href="${pageContext.request.contextPath}/logout" class="fg-btn fg-btn-outline fg-btn-sm text-danger">Sign Out</a>
        </div>
    </div>
</nav>

<main class="container-xxl px-4 py-4 fg-fade-in">

    <c:if test="${not empty sessionScope.flashSuccess}">
        <div class="alert alert-success alert-dismissible fade show rounded-3 mb-4"><c:out value="${sessionScope.flashSuccess}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="flashSuccess" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.flashError}">
        <div class="alert alert-danger alert-dismissible fade show rounded-3 mb-4"><c:out value="${sessionScope.flashError}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
        <c:remove var="flashError" scope="session"/>
    </c:if>

    <div class="d-flex justify-content-between align-items-end flex-wrap gap-3 mb-4">
        <div>
            <span class="fg-overline text-primary d-block mb-1">Account Protection &amp; Notifications</span>
            <h1 class="fg-serif h2 fw-semibold text-dark mb-1">Transaction Security Centre</h1>
            <p class="text-muted small mb-0">Review trusted devices, authentication activity, behavioral baselines, and security alerts.</p>
        </div>
        <div class="fg-navy-panel px-4 py-3 d-flex align-items-center gap-3">
            <i class="bi bi-shield-fill-check text-success fs-3"></i>
            <div>
                <div class="small text-light">Account Status: <strong class="text-white">${accountUser.accountStatus}</strong></div>
                <div class="fg-mono small" style="color: #93c5fd;">Risk Classification: ${accountUser.riskClassification} &bull; Unread: ${unreadCount}</div>
            </div>
        </div>
    </div>

    <div class="row g-4 mb-4">
        <!-- Security Notification Centre -->
        <div class="col-lg-6">
            <div class="fg-card h-100">
                <div class="fg-card-header">
                    <h2 class="h6 fw-bold text-dark mb-0"><i class="bi bi-bell-fill text-primary me-2"></i>Security Notification Centre</h2>
                    <span class="fg-badge fg-badge-info">${unreadCount} Unread</span>
                </div>
                <div class="fg-card-body d-flex flex-column gap-2" style="max-height: 420px; overflow-y: auto;">
                    <c:forEach var="n" items="${notifications}">
                        <div class="p-3 rounded-3 border ${n.read ? 'bg-light' : 'bg-white border-primary'}">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                                <div class="d-flex align-items-center gap-2">
                                    <span class="fg-badge ${n.severity == 'CRITICAL' ? 'fg-badge-blocked' : (n.severity == 'HIGH' || n.severity == 'MEDIUM' ? 'fg-badge-review' : 'fg-badge-info')}">${n.severity}</span>
                                    <strong class="small text-dark"><c:out value="${n.title}"/></strong>
                                </div>
                                <c:if test="${not n.read}">
                                    <form action="${pageContext.request.contextPath}/user/security" method="POST">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="action" value="read_notification">
                                        <input type="hidden" name="notificationId" value="${n.notificationId}">
                                        <button type="submit" class="fg-btn fg-btn-soft fg-btn-sm">Mark Read</button>
                                    </form>
                                </c:if>
                            </div>
                            <div class="small text-muted mb-1"><c:out value="${n.message}"/></div>
                            <div class="fg-mono text-muted" style="font-size: 0.72rem;"><fmt:formatDate value="${n.createdAt}" pattern="yyyy-MM-dd HH:mm"/></div>
                        </div>
                    </c:forEach>
                    <c:if test="${empty notifications}">
                        <div class="text-center py-4 text-muted small">No security notifications recorded.</div>
                    </c:if>
                </div>
            </div>
        </div>

        <!-- Trusted Devices & Revocation -->
        <div class="col-lg-6">
            <div class="fg-card h-100">
                <div class="fg-card-header">
                    <h2 class="h6 fw-bold text-dark mb-0"><i class="bi bi-laptop text-primary me-2"></i>Trusted Devices</h2>
                    <span class="small text-muted">Revoke unfamiliar hardware</span>
                </div>
                <div class="table-responsive">
                    <table class="table fg-table">
                        <thead>
                        <tr>
                            <th>Device Fingerprint</th>
                            <th>Browser / IP</th>
                            <th>Trust</th>
                            <th class="text-end">Action</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="d" items="${devices}">
                            <tr>
                                <td class="fg-mono small fw-semibold text-dark"><c:out value="${d.deviceFingerprint}"/></td>
                                <td>
                                    <div class="small text-dark text-truncate" style="max-width: 160px;"><c:out value="${d.browserInfo}"/></div>
                                    <div class="fg-mono text-muted" style="font-size: 0.72rem;"><c:out value="${d.ipAddress}"/></div>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${d.trusted}"><span class="fg-badge fg-badge-approved">Trusted</span></c:when>
                                        <c:otherwise><span class="fg-badge fg-badge-blocked">Revoked / Untrusted</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="text-end">
                                    <c:if test="${d.trusted}">
                                        <form action="${pageContext.request.contextPath}/user/security" method="POST" class="d-inline">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="action" value="revoke_device">
                                            <input type="hidden" name="deviceId" value="${d.deviceId}">
                                            <button type="submit" class="btn btn-outline-danger btn-sm">Revoke</button>
                                        </form>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty devices}">
                            <tr><td colspan="4" class="text-center py-4 text-muted small">No devices registered yet.</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>

    <div class="row g-4">
        <!-- Recent Login Activity -->
        <div class="col-lg-6">
            <div class="fg-card h-100">
                <div class="fg-card-header">
                    <h2 class="h6 fw-bold text-dark mb-0"><i class="bi bi-key text-primary me-2"></i>Recent Authentication Activity</h2>
                    <span class="fg-mono small text-muted">Last 20 attempts</span>
                </div>
                <div class="table-responsive">
                    <table class="table fg-table">
                        <thead>
                        <tr><th>Status</th><th>IP Address</th><th>Client</th><th>Time</th></tr>
                        </thead>
                        <tbody>
                        <c:forEach var="la" items="${loginAttempts}">
                            <tr>
                                <td>
                                    <c:choose>
                                        <c:when test="${la.success}"><span class="fg-badge fg-badge-approved">Success</span></c:when>
                                        <c:otherwise><span class="fg-badge fg-badge-blocked" title="${la.failureReason}">Failed</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="fg-mono small"><c:out value="${la.ipAddress}"/></td>
                                <td class="small text-truncate" style="max-width: 170px;"><c:out value="${la.userAgent}"/></td>
                                <td class="fg-mono small text-muted"><fmt:formatDate value="${la.attemptedAt}" pattern="MM-dd HH:mm"/></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty loginAttempts}">
                            <tr><td colspan="4" class="text-center py-4 text-muted small">No login attempts recorded yet.</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <!-- Recent Suspicious Transactions -->
        <div class="col-lg-6">
            <div class="fg-card h-100">
                <div class="fg-card-header">
                    <h2 class="h6 fw-bold text-dark mb-0"><i class="bi bi-exclamation-triangle text-warning me-2"></i>Recent Suspicious Activity</h2>
                    <span class="small text-muted">Monitored, Review &amp; Blocked</span>
                </div>
                <div class="table-responsive">
                    <table class="table fg-table">
                        <thead><tr><th>TX ID</th><th>Amount</th><th>Location</th><th>Status</th></tr></thead>
                        <tbody>
                        <c:forEach var="stx" items="${suspiciousTransactions}" begin="0" end="9">
                            <tr>
                                <td class="fg-mono small fw-semibold text-primary"><c:out value="${stx.transactionId}"/></td>
                                <td class="fg-mono fw-bold">$<fmt:formatNumber value="${stx.amount}" pattern="#,##0.00"/></td>
                                <td class="small"><c:out value="${stx.location}"/></td>
                                <td><span class="fg-badge ${stx.status == 'BLOCKED' ? 'fg-badge-blocked' : 'fg-badge-review'}">${stx.status}</span></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty suspiciousTransactions}">
                            <tr><td colspan="4" class="text-center py-4 text-muted small">No suspicious transactions on your account.</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
</body>
</html>
