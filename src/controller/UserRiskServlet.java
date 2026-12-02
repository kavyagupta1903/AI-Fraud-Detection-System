package controller;

import exception.DatabaseException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.UserRiskService;
import util.SecurityUtil;

import java.io.IOException;

/**
 * Controller for Admin User Risk Profile Management (/admin/users).
 */
@WebServlet(name = "UserRiskServlet", urlPatterns = {"/admin/users"})
public class UserRiskServlet extends HttpServlet {

    private final UserRiskService userRiskService = new UserRiskService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login?msg=admin_required");
            return;
        }

        try {
            req.setAttribute("userProfiles", userRiskService.getAllUserRiskProfiles());
            req.getRequestDispatcher("/admin-users.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Failed loading user risk profiles: " + e.getMessage());
            req.getRequestDispatcher("/admin-users.jsp").forward(req, resp);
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
        try {
            Long userId = Long.parseLong(req.getParameter("userId"));
            String status = req.getParameter("accountStatus");
            String risk = req.getParameter("riskClassification");
            String reason = req.getParameter("reason");

            boolean updated = userRiskService.updateUserAccountSecurity(userId, status, risk, adminUser, reason);
            if (updated) {
                session.setAttribute("flashSuccess", "Updated account risk profile for User #" + userId + " (" + status + ").");
            }
        } catch (Exception e) {
            session.setAttribute("flashError", "Failed updating user risk profile: " + e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/admin/users");
    }
}
