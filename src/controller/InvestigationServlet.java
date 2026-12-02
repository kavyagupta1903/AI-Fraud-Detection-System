package controller;

import exception.DatabaseException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.InvestigationCase;
import service.InvestigationService;
import util.SecurityUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Admin Fraud Investigation Workspace (/admin/investigation).
 */
@WebServlet(name = "InvestigationServlet", urlPatterns = {"/admin/investigation"})
public class InvestigationServlet extends HttpServlet {

    private final InvestigationService investigationService = new InvestigationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login?msg=admin_required");
            return;
        }

        String txId = req.getParameter("txId");
        try {
            List<InvestigationCase> cases = investigationService.getAllCases();
            req.setAttribute("cases", cases);

            if ((txId == null || txId.isBlank()) && !cases.isEmpty()) {
                txId = cases.get(0).getTransactionId();
            }

            if (txId != null && !txId.isBlank()) {
                Map<String, Object> dossier = investigationService.loadInvestigationDossier(txId.trim());
                req.setAttribute("dossier", dossier);
                req.setAttribute("selectedTxId", txId.trim());
            }
            req.getRequestDispatcher("/admin-investigation.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Failed loading investigation workspace: " + e.getMessage());
            req.getRequestDispatcher("/admin-investigation.jsp").forward(req, resp);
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
        String txId = req.getParameter("transactionId");
        String action = req.getParameter("caseAction");
        String noteText = req.getParameter("noteText");

        try {
            if (txId != null && !txId.isBlank()) {
                investigationService.performCaseAction(txId.trim(), action != null ? action : "add_note", noteText, adminUser);
                session.setAttribute("flashSuccess", "Investigation case updated for " + txId + ".");
            }
        } catch (DatabaseException e) {
            session.setAttribute("flashError", "Investigation update failed: " + e.getMessage());
        }

        String redirectTarget = req.getContextPath() + "/admin/investigation";
        if (txId != null && !txId.isBlank()) {
            redirectTarget += "?txId=" + java.net.URLEncoder.encode(txId.trim(), java.nio.charset.StandardCharsets.UTF_8);
        }
        resp.sendRedirect(redirectTarget);
    }
}
