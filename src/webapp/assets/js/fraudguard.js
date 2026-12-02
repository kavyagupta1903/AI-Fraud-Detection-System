/* ==========================================================================
   FRAUDGUARD AI — Shared UI Interactions & Utilities
   ========================================================================== */

(function () {
    "use strict";

    window.FraudGuardUI = {
        /**
         * Displays an accessible Bootstrap 5 toast notification.
         */
        toast: function (message, variant) {
            let stack = document.getElementById("fgToastStack");
            if (!stack) {
                stack = document.createElement("div");
                stack.id = "fgToastStack";
                stack.className = "fg-toast-stack";
                document.body.appendChild(stack);
            }

            const palette = {
                success: { bg: "#064e3b", icon: "bi-check-circle-fill text-success" },
                warning: { bg: "#78350f", icon: "bi-exclamation-triangle-fill text-warning" },
                danger: { bg: "#7f1d1d", icon: "bi-shield-x text-danger" },
                info: { bg: "#0f172a", icon: "bi-info-circle-fill text-info" }
            };
            const theme = palette[variant] || palette.info;

            const el = document.createElement("div");
            el.className = "toast show border-0 shadow-lg text-white";
            el.style.backgroundColor = theme.bg;
            el.setAttribute("role", "alert");
            el.innerHTML =
                '<div class="d-flex align-items-center justify-content-between p-3 gap-2">' +
                    '<div class="d-flex align-items-center gap-2 small fw-medium">' +
                        '<i class="bi ' + theme.icon + ' fs-6"></i>' +
                        '<span></span>' +
                    '</div>' +
                    '<button type="button" class="btn-close btn-close-white btn-sm" aria-label="Close"></button>' +
                '</div>';
            el.querySelector("span").textContent = message;
            el.querySelector("button").addEventListener("click", function () {
                el.remove();
            });
            stack.appendChild(el);

            setTimeout(function () {
                if (el && el.parentNode) {
                    el.style.opacity = "0";
                    el.style.transition = "opacity 0.25s ease";
                    setTimeout(function () { el.remove(); }, 260);
                }
            }, 4200);
        },

        /**
         * Attaches loading indicator state on form submit buttons without breaking POST forms.
         */
        bindSubmitLoading: function (formSelector) {
            document.querySelectorAll(formSelector).forEach(function (form) {
                form.addEventListener("submit", function () {
                    const btn = form.querySelector('button[type="submit"][data-loading-text]');
                    if (btn && !btn.disabled) {
                        const loadingText = btn.getAttribute("data-loading-text");
                        btn.dataset.originalHtml = btn.innerHTML;
                        btn.disabled = true;
                        btn.innerHTML =
                            '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>' +
                            loadingText;
                    }
                });
            });
        },

        /**
         * Initializes collapsible sidebar for desktop & offcanvas drawer for mobile.
         */
        initSidebar: function () {
            const toggleBtn = document.getElementById("fgSidebarToggle");
            const mobileBtn = document.getElementById("fgMobileMenuBtn");
            const closeBtn = document.getElementById("fgSidebarCloseBtn");
            const backdrop = document.getElementById("fgSidebarBackdrop");

            if (localStorage.getItem("fg_sidebar_collapsed") === "true" && window.innerWidth >= 992) {
                document.body.classList.add("fg-sidebar-collapsed");
            }

            if (toggleBtn) {
                toggleBtn.addEventListener("click", function () {
                    document.body.classList.toggle("fg-sidebar-collapsed");
                    localStorage.setItem(
                        "fg_sidebar_collapsed",
                        document.body.classList.contains("fg-sidebar-collapsed")
                    );
                });
            }

            if (mobileBtn) {
                mobileBtn.addEventListener("click", function () {
                    document.body.classList.toggle("fg-sidebar-open");
                });
            }

            if (backdrop) {
                backdrop.addEventListener("click", function () {
                    document.body.classList.remove("fg-sidebar-open");
                });
            }

            if (closeBtn) {
                closeBtn.addEventListener("click", function () {
                    document.body.classList.remove("fg-sidebar-open");
                });
            }

            document.querySelectorAll(".fg-sidebar-link[href^='#']").forEach(function (link) {
                link.addEventListener("click", function () {
                    document.querySelectorAll(".fg-sidebar-link").forEach(function (l) {
                        l.classList.remove("active");
                    });
                    link.classList.add("active");
                    if (window.innerWidth < 992) {
                        document.body.classList.remove("fg-sidebar-open");
                    }
                });
            });
        }
    };

    document.addEventListener("DOMContentLoaded", function () {
        window.FraudGuardUI.initSidebar();
        window.FraudGuardUI.bindSubmitLoading("form.fg-loading-form");
    });
})();
