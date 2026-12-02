<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Fraud Rule Management | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app">

<c:set var="activeNav" value="rules"/>
<div class="fg-shell">
    <%@ include file="/WEB-INF/fragments/admin-sidebar.jspf" %>

    <div class="fg-main-wrap">
        <header class="fg-topbar">
            <div class="d-flex align-items-center gap-3">
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-none d-lg-inline-flex" id="fgSidebarToggle"><i class="bi bi-layout-sidebar-inset"></i></button>
                <button type="button" class="fg-btn fg-btn-soft fg-btn-sm d-lg-none" id="fgMobileMenuBtn"><i class="bi bi-list fs-5"></i></button>
                <div>
                    <h1 class="h6 fw-bold text-dark mb-0">Fraud Detection Rule Management</h1>
                    <div class="small text-muted">Create, prioritize, configure thresholds, and audit deterministic rules</div>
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

            <div class="row g-4">
                <!-- Create New Rule Card -->
                <div class="col-lg-4">
                    <div class="fg-card">
                        <div class="fg-card-header"><h2 class="h6 fw-bold mb-0">Create Detection Rule</h2></div>
                        <div class="fg-card-body">
                            <form action="${pageContext.request.contextPath}/admin/rules" method="POST" class="fg-loading-form">
                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                <input type="hidden" name="action" value="create">
                                <div class="mb-2">
                                    <label class="fg-label">Rule Code</label>
                                    <input type="text" name="ruleCode" class="form-control fg-input fg-mono form-control-sm" placeholder="RULE_CUSTOM_LIMIT" required>
                                </div>
                                <div class="mb-2">
                                    <label class="fg-label">Rule Name</label>
                                    <input type="text" name="ruleName" class="form-control fg-input form-control-sm" placeholder="Large Wire Threshold" required>
                                </div>
                                <div class="mb-2">
                                    <label class="fg-label">Rule Type</label>
                                    <select name="ruleType" class="form-select fg-select form-select-sm">
                                        <option value="AMOUNT">AMOUNT</option>
                                        <option value="LOCATION">LOCATION</option>
                                        <option value="VELOCITY">VELOCITY</option>
                                        <option value="DEVICE">DEVICE</option>
                                        <option value="PATTERN">PATTERN</option>
                                    </select>
                                </div>
                                <div class="row g-2 mb-2">
                                    <div class="col-4">
                                        <label class="fg-label">Threshold</label>
                                        <input type="number" step="0.01" min="0" name="thresholdValue" class="form-control fg-input fg-mono form-control-sm" value="7500" required>
                                    </div>
                                    <div class="col-4">
                                        <label class="fg-label">Weight (0-1)</label>
                                        <input type="number" step="0.05" min="0" max="1" name="riskWeight" class="form-control fg-input fg-mono form-control-sm" value="0.35" required>
                                    </div>
                                    <div class="col-4">
                                        <label class="fg-label">Priority</label>
                                        <input type="number" min="1" max="100" name="priority" class="form-control fg-input fg-mono form-control-sm" value="5" required>
                                    </div>
                                </div>
                                <div class="mb-3">
                                    <label class="fg-label">Description</label>
                                    <textarea name="description" rows="2" class="form-control fg-input form-control-sm" required></textarea>
                                </div>
                                <div class="form-check form-switch mb-3">
                                    <input class="form-check-input" type="checkbox" name="enabled" value="true" checked id="newRuleEnabled">
                                    <label class="form-check-label small" for="newRuleEnabled">Enabled immediately</label>
                                </div>
                                <button type="submit" class="fg-btn fg-btn-primary fg-btn-sm w-100" data-loading-text="Saving Rule...">
                                    <i class="bi bi-plus-circle"></i> Create Fraud Rule
                                </button>
                            </form>
                        </div>
                    </div>
                </div>

                <!-- Active Rules Table with Inline Edit & Toggle -->
                <div class="col-lg-8">
                    <div class="fg-card">
                        <div class="fg-card-header">
                            <h2 class="h6 fw-bold mb-0">Configured Detection Rules</h2>
                            <span class="fg-mono small text-muted">${rules.size()} rules in DB</span>
                        </div>
                        <div class="table-responsive">
                            <table class="table fg-table">
                                <thead>
                                <tr>
                                    <th>Priority</th>
                                    <th>Rule &amp; Description</th>
                                    <th>Type</th>
                                    <th>Threshold / Weight</th>
                                    <th>Triggers</th>
                                    <th>Status</th>
                                    <th class="text-end">Controls</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="r" items="${rules}">
                                    <tr>
                                        <td class="fg-mono fw-bold">#${r.priority}</td>
                                        <td>
                                            <div class="fw-bold text-dark"><c:out value="${r.ruleName}"/></div>
                                            <div class="fg-mono small text-primary"><c:out value="${r.ruleCode}"/></div>
                                            <div class="small text-muted"><c:out value="${r.description}"/></div>
                                        </td>
                                        <td><span class="fg-badge fg-badge-info">${r.ruleType}</span></td>
                                        <td class="fg-mono small">
                                            <div>Thr: <fmt:formatNumber value="${r.thresholdValue}" pattern="#,##0.##"/></div>
                                            <div>Wgt: <fmt:formatNumber value="${r.riskWeight}" pattern="0.00"/></div>
                                        </td>
                                        <td class="fg-mono fw-bold text-dark">${r.triggerCount}</td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${r.enabled}"><span class="fg-badge fg-badge-approved">Enabled</span></c:when>
                                                <c:otherwise><span class="fg-badge fg-badge-review">Disabled</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-end text-nowrap">
                                            <form action="${pageContext.request.contextPath}/admin/rules" method="POST" class="d-inline">
                                                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                                <input type="hidden" name="action" value="toggle">
                                                <input type="hidden" name="ruleId" value="${r.ruleId}">
                                                <input type="hidden" name="enabled" value="${not r.enabled}">
                                                <button type="submit" class="btn btn-sm ${r.enabled ? 'btn-outline-warning' : 'btn-outline-success'}">
                                                    ${r.enabled ? 'Disable' : 'Enable'}
                                                </button>
                                            </form>
                                            <button type="button" class="btn btn-sm btn-outline-primary btn-edit-rule"
                                                    data-id="${r.ruleId}"
                                                    data-name="${r.ruleName}"
                                                    data-desc="${r.description}"
                                                    data-type="${r.ruleType}"
                                                    data-threshold="${r.thresholdValue}"
                                                    data-weight="${r.riskWeight}"
                                                    data-priority="${r.priority}"
                                                    data-enabled="${r.enabled}">
                                                Edit
                                            </button>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>
        </main>
    </div>
</div>

<!-- Edit Rule Modal -->
<div class="modal fade" id="editRuleModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
            <form action="${pageContext.request.contextPath}/admin/rules" method="POST">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <input type="hidden" name="action" value="update">
                <input type="hidden" name="ruleId" id="erId">
                <div class="modal-header"><h5 class="modal-title fw-bold">Edit Fraud Rule</h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>
                <div class="modal-body">
                    <div class="mb-2"><label class="fg-label">Rule Name</label><input type="text" name="ruleName" id="erName" class="form-control fg-input" required></div>
                    <div class="mb-2"><label class="fg-label">Type</label>
                        <select name="ruleType" id="erType" class="form-select fg-select">
                            <option value="AMOUNT">AMOUNT</option><option value="LOCATION">LOCATION</option><option value="VELOCITY">VELOCITY</option><option value="DEVICE">DEVICE</option><option value="PATTERN">PATTERN</option>
                        </select>
                    </div>
                    <div class="row g-2 mb-2">
                        <div class="col-4"><label class="fg-label">Threshold</label><input type="number" step="0.01" min="0" name="thresholdValue" id="erThr" class="form-control fg-input fg-mono" required></div>
                        <div class="col-4"><label class="fg-label">Weight</label><input type="number" step="0.05" min="0" max="1" name="riskWeight" id="erWgt" class="form-control fg-input fg-mono" required></div>
                        <div class="col-4"><label class="fg-label">Priority</label><input type="number" min="1" max="100" name="priority" id="erPri" class="form-control fg-input fg-mono" required></div>
                    </div>
                    <div class="mb-2"><label class="fg-label">Description</label><textarea name="description" id="erDesc" rows="2" class="form-control fg-input" required></textarea></div>
                    <div class="form-check form-switch"><input class="form-check-input" type="checkbox" name="enabled" value="true" id="erEnabled"><label class="form-check-label small" for="erEnabled">Rule Enabled</label></div>
                </div>
                <div class="modal-footer"><button type="submit" class="fg-btn fg-btn-primary fg-btn-sm">Save Changes</button></div>
            </form>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
<script>
    const editModal = new bootstrap.Modal(document.getElementById("editRuleModal"));
    document.querySelectorAll(".btn-edit-rule").forEach(btn => {
        btn.addEventListener("click", () => {
            document.getElementById("erId").value = btn.dataset.id;
            document.getElementById("erName").value = btn.dataset.name;
            document.getElementById("erDesc").value = btn.dataset.desc;
            document.getElementById("erType").value = btn.dataset.type;
            document.getElementById("erThr").value = btn.dataset.threshold;
            document.getElementById("erWgt").value = btn.dataset.weight;
            document.getElementById("erPri").value = btn.dataset.priority;
            document.getElementById("erEnabled").checked = btn.dataset.enabled === "true";
            editModal.show();
        });
    });
</script>
</body>
</html>
