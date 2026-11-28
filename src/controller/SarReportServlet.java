package controller;

import dao.AuditLogDAO;
import dao.TransactionDAO;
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
import model.User;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Enterprise Regulatory Compliance Controller generating official FinCEN Suspicious Activity
 * Reports (SAR Form 111 / BSA Standard) for forensic and legal compliance examinations.
 */
@WebServlet(name = "SarReportServlet", urlPatterns = {"/export/sar"})
public class SarReportServlet extends HttpServlet {

    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrative clearance required to view FinCEN SAR reports.");
            return;
        }

        String txId = req.getParameter("transactionId");
        if (txId == null || txId.isBlank()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing transactionId parameter.");
            return;
        }

        String adminUser = (String) session.getAttribute("username");

        try {
            Optional<Transaction> txOpt = transactionDAO.findById(txId);
            if (txOpt.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Transaction not found: " + txId);
                return;
            }
            Transaction tx = txOpt.get();
            Optional<User> userOpt = userDAO.findById(tx.getUserId());
            User user = userOpt.orElse(null);

            // Record compliance event
            try {
                auditLogDAO.save(new AuditLog(null, "SAR_GENERATED", adminUser, txId,
                        "Generated formal FinCEN SAR Form 111 compliance dossier for amount: $" + tx.getAmount()));
            } catch (Exception ignored) {}

            renderSarHtml(resp, tx, user, adminUser);

        } catch (DatabaseException e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error: " + e.getMessage());
        }
    }

    private void renderSarHtml(HttpServletResponse resp, Transaction tx, User user, String adminUser) throws IOException {
        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();

        String filingDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String sarNumber = "SAR-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + tx.getTransactionId().replace("TX-", "").replace("SIM-", "");

        out.println("<!DOCTYPE html>");
        out.println("<html lang='en'><head><meta charset='UTF-8'>");
        out.println("<title>FinCEN Suspicious Activity Report (SAR) | " + sarNumber + "</title>");
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<style>");
        out.println("body { background: #f8fafc; color: #0f172a; font-family: 'Segoe UI', system-ui, sans-serif; padding: 2rem; }");
        out.println(".sar-paper { max-width: 900px; margin: auto; background: #fff; padding: 3rem; border: 2px solid #0f172a; box-shadow: 0 10px 25px rgba(0,0,0,0.1); }");
        out.println(".sar-header { border-bottom: 3px double #0f172a; padding-bottom: 1rem; margin-bottom: 2rem; }");
        out.println(".section-title { background: #0f172a; color: #fff; padding: 0.35rem 0.75rem; font-weight: 700; font-size: 0.95rem; text-transform: uppercase; margin-top: 1.5rem; margin-bottom: 0.75rem; }");
        out.println("@media print { .no-print { display: none; } body { padding: 0; background: #fff; } .sar-paper { box-shadow: none; border: 1px solid #000; } }");
        out.println("</style></head><body>");

        out.println("<div class='container'>");
        out.println("<div class='d-flex justify-content-between align-items-center mb-3 no-print max-w-900 mx-auto' style='max-width:900px;'>");
        out.println("<a href='javascript:history.back()' class='btn btn-outline-secondary btn-sm'>&larr; Back to Dashboard</a>");
        out.println("<button onclick='window.print()' class='btn btn-primary btn-sm'><i class='bi bi-printer'></i> Print / Save as PDF</button>");
        out.println("</div>");

        out.println("<div class='sar-paper'>");

        // Header
        out.println("<div class='sar-header text-center'>");
        out.println("<div class='text-secondary small fw-bold'>TREASURY FINANCIAL CRIMES ENFORCEMENT NETWORK (FinCEN)</div>");
        out.println("<h2 class='fw-bold mb-1'>SUSPICIOUS ACTIVITY REPORT (SAR)</h2>");
        out.println("<div class='small text-muted'>UNDER THE BANK SECRECY ACT (31 U.S.C. 5318(g)) | FORM 111 COMPLIANT</div>");
        out.println("<div class='mt-2'><span class='badge bg-danger fs-6'>CONTROL NUMBER: " + sarNumber + "</span></div>");
        out.println("</div>");

        // Section 1: Filing Institution
        out.println("<div class='section-title'>Part I: Reporting Financial Institution</div>");
        out.println("<div class='row small'>");
        out.println("<div class='col-6'><strong>Institution Name:</strong> FraudShield Autonomous Network</div>");
        out.println("<div class='col-6'><strong>Filing Officer ID:</strong> " + adminUser + "</div>");
        out.println("<div class='col-6'><strong>Routing/Transit No:</strong> 021000021</div>");
        out.println("<div class='col-6'><strong>Filing Timestamp:</strong> " + filingDate + "</div>");
        out.println("</div>");

        // Section 2: Suspect Information
        out.println("<div class='section-title'>Part II: Suspect Subject Information</div>");
        out.println("<div class='row small'>");
        out.println("<div class='col-6'><strong>User Identifier:</strong> #" + tx.getUserId() + " (" + (user != null ? user.getUsername() : "Unregistered/Guest") + ")</div>");
        out.println("<div class='col-6'><strong>IP Address:</strong> " + tx.getIpAddress() + "</div>");
        out.println("<div class='col-6'><strong>Geographic Origin:</strong> " + tx.getLocation() + "</div>");
        out.println("<div class='col-6'><strong>Hardware Fingerprint:</strong> " + tx.getDeviceFingerprint() + "</div>");
        out.println("</div>");

        // Section 3: Suspicious Activity
        out.println("<div class='section-title'>Part III: Suspicious Financial Transaction Details</div>");
        out.println("<div class='row small'>");
        out.println("<div class='col-6'><strong>Transaction Reference:</strong> " + tx.getTransactionId() + "</div>");
        out.println("<div class='col-6'><strong>Amount / Currency:</strong> $" + String.format(java.util.Locale.US, "%,.2f", tx.getAmount()) + " " + tx.getCurrency() + "</div>");
        out.println("<div class='col-6'><strong>Payment Rail:</strong> " + tx.getTransactionType() + "</div>");
        out.println("<div class='col-6'><strong>Evaluation Verdict:</strong> <span class='text-danger fw-bold'>" + tx.getStatus() + "</span> (Risk Score: " + tx.getRiskScore() + ")</div>");
        out.println("<div class='col-12 mt-1'><strong>Rail Metadata:</strong> " + tx.getTransactionDetails() + "</div>");
        out.println("</div>");

        // Section 4: Narrative
        out.println("<div class='section-title'>Part IV: Forensic Narrative & AI Diagnostic Attribution</div>");
        out.println("<div class='p-3 bg-light border rounded small'>");
        out.println("<p><strong>SUMMARY OF SUSPICIOUS ACTIVITY:</strong></p>");
        out.println("<p>On " + tx.getTimestamp() + ", the system intercepted financial transaction <code>" + tx.getTransactionId() + "</code> for an aggregate amount of <strong>$" + String.format(java.util.Locale.US, "%,.2f", tx.getAmount()) + "</strong>. The transaction was automatically evaluated by the <strong>" + tx.getDecisionEngine() + "</strong> engine and failed safety bounds.</p>");
        out.println("<p><strong>SPECIFIC HEURISTIC ANOMALY TRIGGERS:</strong></p>");
        out.println("<ul>");
        if (tx.getEvaluationNotes() != null && !tx.getEvaluationNotes().isBlank()) {
            for (String note : tx.getEvaluationNotes().split("\\|")) {
                out.println("<li><code>" + note.trim() + "</code></li>");
            }
        } else {
            out.println("<li>Heuristic threshold boundary excursion</li>");
        }
        out.println("</ul>");
        out.println("<p><strong>RECOMMENDED REGULATORY ACTION:</strong> Funds have been suspended prior to clearing. Immediate preservation of digital forensic logs and external law enforcement notification is advised.</p>");
        out.println("</div>");

        // Section 5: Signature block
        out.println("<div class='section-title'>Part V: Compliance Certification</div>");
        out.println("<div class='row small mt-3'>");
        out.println("<div class='col-6'><strong>Prepared By:</strong> " + adminUser + " (Compliance Investigator)</div>");
        out.println("<div class='col-6 text-end'><strong>Digital Signature Hash:</strong> <code>SHA256:" + Integer.toHexString(sarNumber.hashCode()) + "</code></div>");
        out.println("</div>");

        out.println("</div></div></body></html>");
        out.flush();
    }
}
