package controller;

import exception.DatabaseException;
import exception.ThresholdOutOfBoundsException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Transaction;
import service.AdminMonitoringService;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Controller providing enterprise administration dashboard, dynamic threshold/weight tuning,
 * and fraud investigation actions.
 */
@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/admin/dashboard", "/admin/actions"})
public class AdminDashboardServlet extends HttpServlet {

    private final AdminMonitoringService adminService = new AdminMonitoringService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login?msg=admin_required");
            return;
        }

        try {
            String statusFilter = req.getParameter("status");
            if (statusFilter == null || statusFilter.isBlank()) {
                statusFilter = "ALL";
            }

            Map<String, Object> metrics = adminService.getSystemMetricsSnapshot();
            List<Transaction> transactions = adminService.getTransactionsFiltered(statusFilter);
            List<model.AuditLog> auditLogs = adminService.getRecentAuditLogs(50);

            req.setAttribute("metrics", metrics);
            req.setAttribute("transactions", transactions);
            req.setAttribute("auditLogs", auditLogs);
            req.setAttribute("currentFilter", statusFilter);

            req.getRequestDispatcher("/admin-dashboard.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Error loading admin dashboard: " + e.getMessage());
            req.getRequestDispatcher("/admin-dashboard.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!util.SecurityUtil.validateRequestCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF security token.");
            return;
        }

        String adminUser = (String) session.getAttribute("username");
        String action = req.getParameter("action");

        try {
            if ("update_thresholds".equals(action)) {
                double flag = Double.parseDouble(req.getParameter("flagThreshold"));
                double block = Double.parseDouble(req.getParameter("blockThreshold"));
                String monStr = req.getParameter("monitorThreshold");
                if (monStr != null && !monStr.isBlank()) {
                    double mon = Double.parseDouble(monStr);
                    adminService.updateAllThresholds(mon, flag, block, adminUser);
                } else {
                    adminService.updateRiskThresholds(flag, block, adminUser);
                }
                session.setAttribute("flashSuccess", "Risk thresholds updated successfully.");

            } else if ("update_velocity".equals(action)) {
                int v1m = Integer.parseInt(req.getParameter("velocity1mMax"));
                int v5m = Integer.parseInt(req.getParameter("velocity5mMax"));
                int v1h = Integer.parseInt(req.getParameter("velocity1hMax"));
                adminService.updateVelocityThresholds(v1m, v5m, v1h, adminUser);
                session.setAttribute("flashSuccess", "Velocity window limits updated successfully.");

            } else if ("update_weights".equals(action)) {
                double wAmount = Double.parseDouble(req.getParameter("weightAmount"));
                double wLoc = Double.parseDouble(req.getParameter("weightLocation"));
                double wDev = Double.parseDouble(req.getParameter("weightDevice"));
                double wVel = Double.parseDouble(req.getParameter("weightVelocity"));
                adminService.updateAlgorithmWeights(wAmount, wLoc, wDev, wVel, adminUser);
                session.setAttribute("flashSuccess", "Algorithm feature weights updated successfully.");

            } else if ("switch_engine".equals(action)) {
                String engineName = req.getParameter("engineName");
                adminService.setActiveEngine(engineName, adminUser);
                session.setAttribute("flashSuccess", "Active detection engine switched to: " + engineName);

            } else if ("approve".equals(action)) {
                String txId = req.getParameter("transactionId");
                boolean done = adminService.reviewApproveTransaction(txId, adminUser);
                if (done) {
                    session.setAttribute("flashSuccess", "Transaction " + txId + " approved. False-positive metric updated.");
                }

            } else if ("block".equals(action)) {
                String txId = req.getParameter("transactionId");
                String reason = req.getParameter("reason");
                boolean done = adminService.reviewBlockTransaction(txId, adminUser, reason);
                if (done) {
                    session.setAttribute("flashSuccess", "Transaction " + txId + " marked as BLOCKED.");
                }

            } else if ("investigate".equals(action)) {
                String txId = req.getParameter("transactionId");
                boolean done = adminService.reviewInvestigateTransaction(txId, adminUser);
                if (done) {
                    session.setAttribute("flashSuccess", "Transaction " + txId + " flagged for active investigation.");
                }
            } else if ("recalculate".equals(action)) {
                // Triggers cache and engine re-tuning
                config.AppConfig.getInstance().refreshFromDatabase();
                session.setAttribute("flashSuccess", "Algorithm parameters & baseline cache recalculated.");
            } else if ("simulate_traffic".equals(action)) {
                int count = 50;
                String countStr = req.getParameter("count");
                if (countStr != null && !countStr.isBlank()) {
                    try { count = Integer.parseInt(countStr); } catch (NumberFormatException ignored) {}
                }
                service.TrafficSimulationService simService = new service.TrafficSimulationService();
                service.TrafficSimulationService.SimulationSummary summary = simService.generateAndProcessTraffic(count);
                session.setAttribute("flashSuccess", String.format(
                        "⚡ Injected & Evaluated %d transactions across 5 attack vectors in %dms! (Approved: %d | Review: %d | Blocked: %d | Volume: $%,.2f)",
                        summary.totalGenerated, summary.executionTimeMs, summary.approvedCount, summary.reviewCount, summary.blockedCount, summary.totalVolumeUSD));
            }

        } catch (ThresholdOutOfBoundsException tobe) {
            session.setAttribute("flashError", "Threshold Validation Error: " + tobe.getMessage());
        } catch (NumberFormatException nfe) {
            session.setAttribute("flashError", "Numeric format error in configuration inputs.");
        } catch (Exception e) {
            session.setAttribute("flashError", "Action failed: " + e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/dashboard");
    }
}
