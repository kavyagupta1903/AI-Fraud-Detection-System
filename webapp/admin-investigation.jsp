<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Fraud Investigation Workspace | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<c:set var="activeNav" value="investigation"/>
<div class="fg-shell">
    <%@ include file="/WEB-INF/fragments/admin-sidebar.jspf" %>

    <div class="fg-main-wrap">
        <header class="fg-topbar">
            <div class="d-flex align-items-center gap-3">
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-none d-lg-inline-flex" id="fgSidebarToggle"><i class="bi bi-layout-sidebar-inset"></i></button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-lg-none" id="fgMobileMenuBtn"><i class="bi bi-list fs-5"></i></button>
                <div>
                    <h1 class="h6 fw-bold text-dark mb-0">Fraud Investigation Workspace</h1>
                    <div class="small text-muted">Forensic case triage, behavioral evidence, notes &amp; audit actions</div>
                </div>
            </div>
            <a href="${pageContext.request.contextPath}/admin/dashboard" class="fg-btn fg-btn-soft fg-btn-sm">
                <i class="bi bi-arrow-left"></i> Overview
            </a>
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

            <div class="row g-4">
                <!-- Left Case Queue -->
                <div class="col-lg-4 col-xl-3">
                    <div class="fg-card">
                        <div class="fg-card-header">
                            <h2 class="h6 fw-bold text-dark mb-0">Investigation Cases</h2>
                            <span class="fg-mono small text-muted">${cases.size()}</span>
                        </div>
                        <div class="list-group list-group-flush" style="max-height: 75vh; overflow-y: auto;">
                            <c:forEach var="c" items="${cases}">
                                <a href="${pageContext.request.contextPath}/admin/investigation?txId=${c.transactionId}"
                                   class="list-group-item list-group-item-action py-3 ${c.transactionId == selectedTxId ? 'active' : ''}">
                                    <div class="d-flex justify-content-between align-items-center mb-1">
                                        <span class="fg-mono small fw-bold"><c:out value="${c.transactionId}"/></span>
                                        <span class="badge ${c.priority == 'CRITICAL' ? 'bg-danger' : 'bg-warning text-dark'}">${c.priority}</span>
                                    </div>
                                    <div class="small opacity-75">Case #${c.caseId} &bull; ${c.caseStatus}</div>
                                </a>
                            </c:forEach>
                            <c:if test="${empty cases}">
                                <div class="p-4 text-center small text-muted">No open investigation cases.</div>
                            </c:if>
                        </div>
                    </div>
                </div>

                <!-- Right Forensic Dossier -->
                <div class="col-lg-8 col-xl-9">
                    <c:choose>
                        <c:when test="${not empty dossier.transaction}">
                            <c:set var="tx" value="${dossier.transaction}"/>
                            <c:set var="inv" value="${dossier.investigationCase}"/>
                            <c:set var="subj" value="${dossier.subjectUser}"/>
                            <c:set var="prof" value="${dossier.behaviorProfile}"/>

                            <!-- Header Summary Card -->
                            <div class="fg-card mb-4">
                                <div class="fg-card-header">
                                    <div>
                                        <span class="fg-overline text-primary">Case #${inv.caseId} &bull; Status: ${inv.caseStatus}</span>
                                        <h2 class="h5 fw-bold fg-mono text-dark mb-0"><c:out value="${tx.transactionId}"/></h2>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2">
                                        <a href="${pageContext.request.contextPath}/export/sar?transactionId=${tx.transactionId}" target="_blank" class="fg-btn fg-btn-outline fg-btn-sm">
                                            <i class="bi bi-file-earmark-text"></i> FinCEN SAR
                                        </a>
                                        <span class="fg-badge ${tx.status == 'APPROVED' ? 'fg-badge-approved' : (tx.status == 'BLOCKED' ? 'fg-badge-blocked' : 'fg-badge-review')}">
                                            ${tx.status} (Score: <fmt:formatNumber value="${tx.riskScore}" pattern="0.00"/>)
                                        </span>
                                    </div>
                                </div>
                                <div class="fg-card-body">
                                    <div class="row g-3 small mb-3">
                                        <div class="col-md-3"><strong>Amount:</strong><div class="fg-mono fs-5 fw-bold text-dark">$<fmt:formatNumber value="${tx.amount}" pattern="#,##0.00"/> ${tx.currency}</div></div>
                                        <div class="col-md-3"><strong>Rail &amp; Engine:</strong><div>${tx.transactionType} (${tx.decisionEngine})</div></div>
                                        <div class="col-md-3"><strong>Location &amp; IP:</strong><div><c:out value="${tx.location}"/> (<span class="fg-mono"><c:out value="${tx.ipAddress}"/></span>)</div></div>
                                        <div class="col-md-3"><strong>Subject User:</strong><div><c:out value="${subj.username}"/> (#${subj.userId}) &bull; ${subj.riskClassification} RISK</div></div>
                                    </div>

                                    <!-- Detection Reasons & Risk Factors -->
                                    <div class="p-3 rounded-3 bg-light border mb-3">
                                        <div class="fg-overline text-muted mb-2">Detection Reasons &amp; Risk Breakdown</div>
                                        <div class="small fw-medium text-dark mb-2"><c:out value="${tx.evaluationNotes}"/></div>
                                        <c:if test="${not empty dossier.riskFactors}">
                                            <div class="d-flex flex-wrap gap-2">
                                                <c:forEach var="rf" items="${dossier.riskFactors}">
                                                    <span class="fg-badge fg-badge-review">
                                                        ${rf.factorCode} (+<fmt:formatNumber value="${rf.scoreContribution}" pattern="0.00"/>): <c:out value="${rf.userExplanation}"/>
                                                    </span>
                                                </c:forEach>
                                            </div>
                                        </c:if>
                                    </div>

                                    <!-- Analyst Decision & Notes Form -->
                                    <form action="${pageContext.request.contextPath}/admin/investigation" method="POST" class="border-top pt-3">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                        <input type="hidden" name="transactionId" value="${tx.transactionId}">
                                        <div class="mb-3">
                                            <label class="fg-label">Analyst Investigation Note</label>
                                            <textarea name="noteText" rows="2" class="form-control fg-input" placeholder="Record verification findings, customer outreach, or compliance rationale..."></textarea>
                                        </div>
                                        <div class="d-flex flex-wrap gap-2">
                                            <button type="submit" name="caseAction" value="approve" class="btn btn-sm btn-success fw-semibold">
                                                <i class="bi bi-check-lg"></i> Approve Transaction
                                            </button>
                                            <button type="submit" name="caseAction" value="false_positive" class="btn btn-sm btn-info text-white fw-semibold">
                                                <i class="bi bi-arrow-counterclockwise"></i> Mark False Positive
                                            </button>
                                            <button type="submit" name="caseAction" value="escalate" class="btn btn-sm btn-warning fw-semibold">
                                                <i class="bi bi-arrow-up-circle"></i> Escalate Investigation
                                            </button>
                                            <button type="submit" name="caseAction" value="block" class="btn btn-sm btn-danger fw-semibold">
                                                <i class="bi bi-slash-circle"></i> Confirm Block
                                            </button>
                                            <button type="submit" name="caseAction" value="resolve_alerts" class="fg-btn fg-btn-outline fg-btn-sm">
                                                <i class="bi bi-bell-slash"></i> Resolve Alert
                                            </button>
                                            <button type="submit" name="caseAction" value="add_note" class="fg-btn fg-btn-soft fg-btn-sm ms-auto">
                                                <i class="bi bi-chat-left-text"></i> Save Note Only
                                            </button>
                                        </div>
                                    </form>
                                </div>
                            </div>

                            <!-- Evidence Tabs: Behavioral Profile, Device History, Location History, Historical Tx, Notes -->
                            <div class="row g-4">
                                <div class="col-md-6">
                                    <div class="fg-card h-100">
                                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Behavioral Baseline &amp; Devices</h3></div>
                                        <div class="fg-card-body small">
                                            <c:if test="${not empty prof}">
                                                <div class="mb-2"><strong>Mean / Max Spend:</strong> <span class="fg-mono">$<fmt:formatNumber value="${prof.avgAmount}" pattern="#,##0.00"/> / $<fmt:formatNumber value="${prof.maxAmount}" pattern="#,##0.00"/></span> (${prof.txCount} tx)</div>
                                                <div class="mb-2"><strong>Known Locations:</strong> <c:out value="${prof.commonLocations}"/></div>
                                                <div class="mb-3"><strong>Preferred Rail:</strong> ${prof.preferredTxType}</div>
                                            </c:if>
                                            <div class="fw-bold text-muted mb-1">Registered Devices:</div>
                                            <ul class="list-unstyled mb-0">
                                                <c:forEach var="d" items="${dossier.userDevices}">
                                                    <li class="py-1 border-bottom d-flex justify-content-between">
                                                        <span class="fg-mono"><c:out value="${d.deviceFingerprint}"/></span>
                                                        <span class="fg-badge ${d.trusted ? 'fg-badge-approved' : 'fg-badge-blocked'}">${d.trusted ? 'Trusted' : 'Untrusted'}</span>
                                                    </li>
                                                </c:forEach>
                                            </ul>
                                        </div>
                                    </div>
                                </div>

                                <div class="col-md-6">
                                    <div class="fg-card h-100">
                                        <div class="fg-card-header"><h3 class="h6 fw-bold mb-0">Case Notes &amp; Location History</h3></div>
                                        <div class="fg-card-body small">
                                            <div class="fw-bold text-muted mb-1">Analyst Notes:</div>
                                            <c:forEach var="n" items="${dossier.caseNotes}">
                                                <div class="p-2 mb-2 rounded bg-light border">
                                                    <div class="fw-semibold text-dark"><c:out value="${n.author}"/> <span class="fg-mono text-muted fw-normal">(${n.createdAt})</span></div>
                                                    <div><c:out value="${n.noteText}"/></div>
                                                </div>
                                            </c:forEach>
                                            <c:if test="${empty dossier.caseNotes}"><div class="text-muted mb-3">No analyst notes yet.</div></c:if>

                                            <div class="fw-bold text-muted mt-3 mb-1">Location History:</div>
                                            <ul class="list-unstyled mb-0">
                                                <c:forEach var="loc" items="${dossier.locationHistory}">
                                                    <li class="d-flex justify-content-between py-1 border-bottom">
                                                        <span><c:out value="${loc.location}"/></span>
                                                        <span class="fg-mono text-muted">${loc.count} tx</span>
                                                    </li>
                                                </c:forEach>
                                            </ul>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="fg-card p-5 text-center text-muted">
                                Select a transaction or open investigation case from the queue to inspect forensic evidence.
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </main>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
</body>
</html>
