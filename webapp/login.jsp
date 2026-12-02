<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign In | FRAUDGUARD AI</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/fraudguard.css?v=3">
</head>
<body class="fg-app fg-login-body">

<div class="fg-login-grid-overlay"></div>

<div class="container position-relative py-5">
    <div class="row align-items-center justify-content-between g-5">

        <!-- Left Editorial Hero Section -->
        <div class="col-lg-6 fg-fade-in">
            <div class="d-flex align-items-center gap-3 mb-4">
                <div class="fg-brand">
                    <span class="fg-brand-icon">
                        <i class="bi bi-shield-check"></i>
                    </span>
                    <span class="fg-brand-text text-white">
                        FRAUDGUARD <span class="text-info">AI</span>
                        <span class="fg-brand-sub text-light">Financial Intelligence</span>
                    </span>
                </div>
            </div>

            <div class="mb-4">
                <span class="fg-live-pill dark">
                    <span class="fg-pulse-dot"></span>
                    <span>All Detection Engines Operational &bull; Real-Time Scoring</span>
                </span>
            </div>

            <h1 class="fg-serif display-5 fw-semibold text-white mb-4" style="line-height: 1.1;">
                Intelligent Fraud Detection.<br>
                <span style="color: #60a5fa;">Real-Time Financial Protection.</span>
            </h1>

            <p class="lead fs-6 mb-4" style="color: #cbd5e1; max-width: 520px; line-height: 1.7;">
                Enterprise payment risk orchestration powered by polymorphic Java detection engines,
                Haversine impossible-travel telemetry, Luhn/BIN validation, and immutable pure-JDBC compliance auditing.
            </p>

            <div class="row g-4 pt-2" style="max-width: 520px;">
                <div class="col-4">
                    <div class="fg-hero-stat">
                        <div class="fg-mono fs-5 fw-semibold text-white">&lt; 5ms</div>
                        <div class="small" style="color: #94a3b8;">Scoring SLA</div>
                    </div>
                </div>
                <div class="col-4">
                    <div class="fg-hero-stat">
                        <div class="fg-mono fs-5 fw-semibold text-white">3 Engines</div>
                        <div class="small" style="color: #94a3b8;">Rule, ML &amp; Hybrid</div>
                    </div>
                </div>
                <div class="col-4">
                    <div class="fg-hero-stat">
                        <div class="fg-mono fs-5 fw-semibold text-white">FinCEN SAR</div>
                        <div class="small" style="color: #94a3b8;">Form 111 Ready</div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Right Authentication Card -->
        <div class="col-lg-5 col-xl-5 fg-fade-in">
            <div class="fg-login-card">
                <div class="d-flex justify-content-between align-items-start mb-4">
                    <div>
                        <span class="fg-overline text-primary d-block mb-1">Secure Access Portal</span>
                        <h2 class="h4 fw-bold text-dark mb-1">Sign in to your account</h2>
                        <p class="text-muted small mb-0">Enter your institutional credentials to continue.</p>
                    </div>
                    <span class="fg-badge fg-badge-info">
                        <i class="bi bi-lock-fill"></i> TLS
                    </span>
                </div>

                <!-- Server Validation / Status Feedback -->
                <c:if test="${not empty errorMessage}">
                    <div class="alert alert-danger d-flex align-items-center gap-2 py-2 px-3 small rounded-3 mb-3" role="alert">
                        <i class="bi bi-exclamation-octagon-fill flex-shrink-0"></i>
                        <span><c:out value="${errorMessage}"/></span>
                    </div>
                </c:if>
                <c:if test="${param.msg == 'logged_out'}">
                    <div class="alert alert-success d-flex align-items-center gap-2 py-2 px-3 small rounded-3 mb-3" role="alert">
                        <i class="bi bi-check-circle-fill flex-shrink-0"></i>
                        <span>You have been signed out securely.</span>
                    </div>
                </c:if>
                <c:if test="${param.msg == 'admin_required'}">
                    <div class="alert alert-warning d-flex align-items-center gap-2 py-2 px-3 small rounded-3 mb-3" role="alert">
                        <i class="bi bi-shield-exclamation flex-shrink-0"></i>
                        <span>Administrator clearance is required to access that console.</span>
                    </div>
                </c:if>

                <form id="loginForm" action="${pageContext.request.contextPath}/login" method="POST" class="fg-loading-form needs-validation" novalidate>
                    <div class="mb-3">
                        <label for="usernameInput" class="fg-label">Username</label>
                        <div class="input-group">
                            <span class="input-group-text bg-light border-end-0 text-muted">
                                <i class="bi bi-person"></i>
                            </span>
                            <input type="text"
                                   id="usernameInput"
                                   name="username"
                                   class="form-control fg-input border-start-0"
                                   placeholder="e.g. admin or john_doe"
                                   autocomplete="username"
                                   required
                                   autofocus>
                        </div>
                        <div class="invalid-feedback">Please enter your username.</div>
                    </div>

                    <div class="mb-3">
                        <label for="passwordInput" class="fg-label">Password</label>
                        <div class="input-group">
                            <span class="input-group-text bg-light border-end-0 text-muted">
                                <i class="bi bi-key"></i>
                            </span>
                            <input type="password"
                                   id="passwordInput"
                                   name="password"
                                   class="form-control fg-input border-start-0 border-end-0"
                                   placeholder="Enter your password"
                                   autocomplete="current-password"
                                   required>
                            <button type="button"
                                    id="togglePasswordBtn"
                                    class="btn btn-outline-secondary border-start-0 bg-white text-muted"
                                    style="border-color: var(--fg-border-strong);"
                                    aria-label="Show or hide password">
                                <i class="bi bi-eye" id="togglePasswordIcon"></i>
                            </button>
                        </div>
                        <div class="invalid-feedback">Please enter your password.</div>
                    </div>

                    <div class="d-flex justify-content-between align-items-center mb-4">
                        <div class="form-check mb-0">
                            <input class="form-check-input" type="checkbox" id="rememberMeCheck">
                            <label class="form-check-label small text-muted" for="rememberMeCheck">
                                Remember username on this device
                            </label>
                        </div>
                        <span class="small text-muted fg-mono">v2.0</span>
                    </div>

                    <button type="submit"
                            class="fg-btn fg-btn-primary w-100 py-2"
                            data-loading-text="Verifying Credentials...">
                        <span>Sign In to Workspace</span>
                        <i class="bi bi-arrow-right"></i>
                    </button>
                </form>

                <!-- 1-Click Sandbox Demo Credentials -->
                <div class="mt-4 pt-3 border-top">
                    <div class="d-flex align-items-center justify-content-between mb-2">
                        <span class="fg-overline text-muted">Quick Demo Access</span>
                        <span class="small text-muted">Role-separated portals</span>
                    </div>
                    <div class="row g-2">
                        <div class="col-6">
                            <form action="${pageContext.request.contextPath}/login" method="POST" class="fg-loading-form">
                                <input type="hidden" name="quickLogin" value="admin">
                                <button type="submit"
                                        class="fg-btn fg-btn-navy fg-btn-sm w-100"
                                        data-loading-text="Loading...">
                                    <i class="bi bi-shield-lock"></i>
                                    <span>Admin Demo</span>
                                </button>
                            </form>
                        </div>
                        <div class="col-6">
                            <form action="${pageContext.request.contextPath}/login" method="POST" class="fg-loading-form">
                                <input type="hidden" name="quickLogin" value="user">
                                <button type="submit"
                                        class="fg-btn fg-btn-soft fg-btn-sm w-100"
                                        data-loading-text="Loading...">
                                    <i class="bi bi-person-badge"></i>
                                    <span>User Demo</span>
                                </button>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>

    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/fraudguard.js"></script>
<script>
    (function () {
        const usernameEl = document.getElementById("usernameInput");
        const passwordEl = document.getElementById("passwordInput");
        const rememberEl = document.getElementById("rememberMeCheck");
        const toggleBtn = document.getElementById("togglePasswordBtn");
        const toggleIcon = document.getElementById("togglePasswordIcon");
        const loginForm = document.getElementById("loginForm");

        // Restore remembered username safely
        const savedUser = localStorage.getItem("fg_remembered_user");
        if (savedUser) {
            usernameEl.value = savedUser;
            rememberEl.checked = true;
        }

        // Toggle password visibility
        toggleBtn.addEventListener("click", function () {
            const isHidden = passwordEl.type === "password";
            passwordEl.type = isHidden ? "text" : "password";
            toggleIcon.className = isHidden ? "bi bi-eye-slash" : "bi bi-eye";
        });

        // Client validation & remember-me persistence
        loginForm.addEventListener("submit", function (event) {
            if (!loginForm.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
                loginForm.classList.add("was-validated");
                const btn = loginForm.querySelector('button[type="submit"]');
                if (btn && btn.dataset.originalHtml) {
                    btn.disabled = false;
                    btn.innerHTML = btn.dataset.originalHtml;
                }
                return;
            }
            if (rememberEl.checked && usernameEl.value.trim()) {
                localStorage.setItem("fg_remembered_user", usernameEl.value.trim());
            } else {
                localStorage.removeItem("fg_remembered_user");
            }
        });
    })();
</script>
</body>
</html>
