package controller;

import config.DBConnectionPool;
import dao.AuditLogDAO;
import dao.BehaviorProfileDAO;
import dao.LoginAttemptDAO;
import dao.SecurityNotificationDAO;
import dao.TrustedDeviceDAO;
import dao.UserDAO;
import exception.DatabaseException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.AuditLog;
import model.Transaction;
import service.TransactionService;
import util.SecurityUtil;

import java.io.IOException;
import java.util.List;

/**
 * Member Transaction Security Centre (/user/security).
 * Displays login activity, trusted devices (with revocation), suspicious transactions,
 * behavioral baseline summary, and the Security Notification Centre.
 */
@WebServlet(name = "UserSecurityServlet", urlPatterns = {"/user/security"})
public class UserSecurityServlet extends HttpServlet {

    private final DBConnectionPool pool = DBConnectionPool.getInstance();
    private final UserDAO userDAO = new UserDAO(pool);
    private final LoginAttemptDAO loginAttemptDAO = new LoginAttemptDAO(pool);
    private final TrustedDeviceDAO deviceDAO = new TrustedDeviceDAO(pool);
    private final SecurityNotificationDAO notificationDAO = new SecurityNotificationDAO(pool);
    private final BehaviorProfileDAO profileDAO = new BehaviorProfileDAO(pool);
    private final AuditLogDAO auditLogDAO = new AuditLogDAO(pool);
    private final TransactionService transactionService = new TransactionService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Long userId = (Long) session.getAttribute("userId");
        String username = (String) session.getAttribute("username");

        try {
            userDAO.findById(userId).ifPresent(u -> req.setAttribute("accountUser", u));
            profileDAO.findById(userId).ifPresent(p -> req.setAttribute("behaviorProfile", p));
            req.setAttribute("loginAttempts", loginAttemptDAO.findByUsername(username, 20));
            req.setAttribute("devices", deviceDAO.findByUserId(userId));
            req.setAttribute("notifications", notificationDAO.findByUserId(userId));
            req.setAttribute("unreadCount", notificationDAO.countUnread(userId));

            List<Transaction> suspicious = transactionService.getUserTransactions(userId).stream()
                    .filter(t -> t.getStatus() != Transaction.Status.APPROVED)
                    .toList();
            req.setAttribute("suspiciousTransactions", suspicious);

            req.getRequestDispatcher("/user-security.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Failed loading security centre: " + e.getMessage());
            req.getRequestDispatcher("/user-security.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!SecurityUtil.validateRequestCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF security token.");
            return;
        }

        Long userId = (Long) session.getAttribute("userId");
        String username = (String) session.getAttribute("username");
        String action = req.getParameter("action");

        try {
            if ("revoke_device".equals(action)) {
                Long deviceId = Long.parseLong(req.getParameter("deviceId"));
                if (deviceDAO.revokeDevice(deviceId, userId)) {
                    auditLogDAO.save(new AuditLog(null, "DEVICE_REVOKED", username, "DEVICE-" + deviceId,
                            "User revoked trusted device access"));
                    session.setAttribute("flashSuccess", "Device trust revoked successfully.");
                }
            } else if ("read_notification".equals(action)) {
                Long notifId = Long.parseLong(req.getParameter("notificationId"));
                notificationDAO.markAsRead(notifId, userId);
                session.setAttribute("flashSuccess", "Notification marked as read.");
            }
        } catch (Exception e) {
            session.setAttribute("flashError", "Action failed: " + e.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/user/security");
    }
}
