<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>User Risk Management | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<c:set var="activeNav" value="users"/>
<div class="fg-shell">
    <%@ include file="/WEB-INF/fragments/admin-sidebar.jspf" %>

    <div class="fg-main-wrap">
        <header class="fg-topbar">
            <div class="d-flex align-items-center gap-3">
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-none d-lg-inline-flex" id="fgSidebarToggle"><i class="bi bi-layout-sidebar-inset"></i></button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-lg-none" id="fgMobileMenuBtn"><i class="bi bi-list fs-5"></i></button>
                <div>
                    <h1 class="h6 fw-bold text-dark mb-0">User Risk Management</h1>
                    <div class="small text-muted">Account risk classification, device trust &amp; explicit security review controls</div>
                </div>
            </div>
            <a href="${pageContext.request.contextPath}/admin/dashboard" class="fg-btn fg-btn-soft fg-btn-sm"><i class="bi bi-arrow-left"></i> Overview</a>
        </header>

        <main class="container-fluid px-4 py-4 fg-fade-in">
            <c:if test="${not empty sessionScope.flashSuccess}">
                <div class="alert alert-success alert-dismissible fade show rounded-3 mb-4"><c:out value="${sessionScope.flashSuccess}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
                <c:remove var="flashSuccess" scope="session"/>
            </c:if>
            <c:if test="${not empty sessionScope.flashError}">
                <div class="alert alert-danger alert-dismissible fade show rounded-3 mb-4"><c:out value="${sessionScope.flashError}"/><button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>
                <c:remove var="flashError" scope="session"/>
            </c:if>

            <div class="fg-card">
                <div class="fg-card-header">
                    <div>
                        <h2 class="h6 fw-bold text-dark mb-0">Account Risk Profiles</h2>
                        <div class="small text-muted">Accounts are never permanently suspended without explicit administrative review</div>
                    </div>
                    <span class="fg-mono small text-muted">${userProfiles.size()} Accounts</span>
                </div>
                <div class="table-responsive">
                    <table class="table fg-table">
                        <thead>
                        <tr>
                            <th>User</th>
                            <th>Role</th>
                            <th>Risk Classification</th>
                            <th>Hist. Avg Risk</th>
                            <th>Suspicious / Blocked</th>
                            <th>Trusted Devices</th>
                            <th>Account Status</th>
                            <th class="text-end">Admin Controls</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="row" items="${userProfiles}">
                            <c:set var="u" value="${row.user}"/>
                            <tr>
                                <td>
                                    <div class="fw-bold text-dark"><c:out value="${u.username}"/> <span class="fg-mono text-muted small">(#${u.userId})</span></div>
                                    <div class="small text-muted"><c:out value="${u.email}"/></div>
                                </td>
                                <td><span class="fg-badge fg-badge-info">${u.role}</span></td>
                                <td>
                                    <span class="fg-badge ${u.riskClassification == 'CRITICAL' ? 'fg-badge-blocked' : (u.riskClassification == 'HIGH' || u.riskClassification == 'MEDIUM' ? 'fg-badge-review' : 'fg-badge-approved')}">
                                        ${u.riskClassification}
                                    </span>
                                </td>
                                <td class="fg-mono fw-semibold">${row.avgRisk} <span class="small text-muted">(${row.totalTx} tx)</span></td>
                                <td class="fg-mono">
                                    <span class="text-warning fw-bold">${row.suspiciousCount}</span> /
                                    <span class="text-danger fw-bold">${row.blockedCount}</span>
                                </td>
                                <td class="fg-mono">${row.trustedDeviceCount}</td>
                                <td>
                                    <span class="fg-badge ${u.accountStatus == 'ACTIVE' ? 'fg-badge-approved' : (u.accountStatus == 'FLAGGED' ? 'fg-badge-review' : 'fg-badge-blocked')}">
                                        ${u.accountStatus}
                                    </span>
                                </td>
                                <td class="text-end text-nowrap">
                                    <c:if test="${u.role != 'ADMIN'}">
                                        <form action="${pageContext.request.contextPath}/admin/users" method="POST" class="d-inline">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="userId" value="${u.userId}">
                                            <input type="hidden" name="riskClassification" value="HIGH">
                                            <input type="hidden" name="accountStatus" value="FLAGGED">
                                            <input type="hidden" name="reason" value="Flagged by administrator for enhanced review">
                                            <button type="submit" class="btn btn-sm btn-outline-warning">Flag Account</button>
                                        </form>
                                        <form action="${pageContext.request.contextPath}/admin/users" method="POST" class="d-inline">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="userId" value="${u.userId}">
                                            <input type="hidden" name="riskClassification" value="${u.riskClassification}">
                                            <input type="hidden" name="accountStatus" value="ACTIVE">
                                            <input type="hidden" name="reason" value="Cleared by administrator">
                                            <button type="submit" class="btn btn-sm btn-outline-success">Restore Active</button>
                                        </form>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </main>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
</body>
</html>
