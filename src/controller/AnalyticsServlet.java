package controller;

import exception.DatabaseException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.AdminMonitoringService;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Map;

/**
 * Controller powering SQL-backed Fraud Intelligence Analytics & Geographical Risk Heatmap.
 */
@WebServlet(name = "AnalyticsServlet", urlPatterns = {"/admin/analytics"})
public class AnalyticsServlet extends HttpServlet {

    private final AdminMonitoringService adminService = new AdminMonitoringService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login?msg=admin_required");
            return;
        }

        String startDate = req.getParameter("startDate");
        String endDate = req.getParameter("endDate");
        Timestamp startTs = parseStartDate(startDate);
        Timestamp endTs = parseEndDate(endDate);

        try {
            Map<String, Object> analytics = adminService.getAnalyticsSnapshot(startTs, endTs);
            req.setAttribute("analytics", analytics);
            req.setAttribute("metrics", adminService.getSystemMetricsSnapshot());
            req.setAttribute("startDate", startDate);
            req.setAttribute("endDate", endDate);
            req.getRequestDispatcher("/admin-analytics.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Failed loading analytics data: " + e.getMessage());
            req.getRequestDispatcher("/admin-analytics.jsp").forward(req, resp);
        }
    }

    private Timestamp parseStartDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        try { return Timestamp.valueOf(LocalDate.parse(dateStr.trim()).atStartOfDay()); } catch (Exception e) { return null; }
    }

    private Timestamp parseEndDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        try { return Timestamp.valueOf(LocalDate.parse(dateStr.trim()).atTime(23, 59, 59)); } catch (Exception e) { return null; }
    }
}
