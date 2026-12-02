package controller;

import exception.DatabaseException;
import exception.ThresholdOutOfBoundsException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.RuleManagementService;
import util.SecurityUtil;

import java.io.IOException;

/**
 * Controller allowing Administrators to create, edit, enable/disable, and audit fraud rules.
 */
@WebServlet(name = "RuleManagementServlet", urlPatterns = {"/admin/rules"})
public class RuleManagementServlet extends HttpServlet {

    private final RuleManagementService ruleService = new RuleManagementService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login?msg=admin_required");
            return;
        }

        try {
            req.setAttribute("rules", ruleService.getAllRules());
            req.getRequestDispatcher("/admin-rules.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Failed loading fraud detection rules: " + e.getMessage());
            req.getRequestDispatcher("/admin-rules.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!SecurityUtil.validateRequestCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF security token.");
            return;
        }

        String adminUser = (String) session.getAttribute("username");
        String action = req.getParameter("action");

        try {
            if ("create".equals(action)) {
                String code = req.getParameter("ruleCode");
                String name = req.getParameter("ruleName");
                String desc = req.getParameter("description");
                String type = req.getParameter("ruleType");
                double threshold = Double.parseDouble(req.getParameter("thresholdValue"));
                double weight = Double.parseDouble(req.getParameter("riskWeight"));
                int priority = Integer.parseInt(req.getParameter("priority"));
                boolean enabled = "true".equalsIgnoreCase(req.getParameter("enabled"));

                ruleService.createRule(code, name, desc, type, threshold, weight, priority, enabled, adminUser);
                session.setAttribute("flashSuccess", "Created fraud rule " + code.toUpperCase() + ".");

            } else if ("update".equals(action)) {
                Long id = Long.parseLong(req.getParameter("ruleId"));
                String name = req.getParameter("ruleName");
                String desc = req.getParameter("description");
                String type = req.getParameter("ruleType");
                double threshold = Double.parseDouble(req.getParameter("thresholdValue"));
                double weight = Double.parseDouble(req.getParameter("riskWeight"));
                int priority = Integer.parseInt(req.getParameter("priority"));
                boolean enabled = "true".equalsIgnoreCase(req.getParameter("enabled"));

                ruleService.updateRule(id, name, desc, type, threshold, weight, priority, enabled, adminUser);
                session.setAttribute("flashSuccess", "Updated rule #" + id + ".");

            } else if ("toggle".equals(action)) {
                Long id = Long.parseLong(req.getParameter("ruleId"));
                boolean enabled = "true".equalsIgnoreCase(req.getParameter("enabled"));
                ruleService.toggleRule(id, enabled, adminUser);
                session.setAttribute("flashSuccess", "Rule #" + id + (enabled ? " enabled." : " disabled."));
            }
        } catch (ThresholdOutOfBoundsException | IllegalArgumentException e) {
            session.setAttribute("flashError", "Validation Error: " + e.getMessage());
        } catch (DatabaseException e) {
            session.setAttribute("flashError", "Database Error: " + e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/rules");
    }
}
