package controller;

import dao.SecurityNotificationDAO;
import exception.DatabaseException;
import exception.FraudDetectionException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.CreditCardTransaction;
import model.FraudAlert;
import model.Transaction;
import model.WireTransaction;
import service.TransactionService;
import util.SecurityUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller handling user payments, server-side search & filtering, user-scoped CSV exports,
 * and historical ledger view.
 */
@WebServlet(name = "TransactionServlet", urlPatterns = {"/transactions", "/transactions/new", "/transactions/export", "/user/dashboard"})
public class TransactionServlet extends HttpServlet {

    private final TransactionService transactionService = new TransactionService();
    private final SecurityNotificationDAO notificationDAO = new SecurityNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String path = req.getServletPath();
        Long userId = (Long) session.getAttribute("userId");

        try {
            if ("/transactions/new".equals(path)) {
                req.getRequestDispatcher("/new-transaction.jsp").forward(req, resp);
                return;
            }

            // Server-side search parameters scoped strictly to logged-in userId
            String q = req.getParameter("q");
            String status = req.getParameter("status");
            String type = req.getParameter("type");
            BigDecimal minAmt = parseDecimal(req.getParameter("minAmount"));
            BigDecimal maxAmt = parseDecimal(req.getParameter("maxAmount"));
            Timestamp startTs = parseStartDate(req.getParameter("startDate"));
            Timestamp endTs = parseEndDate(req.getParameter("endDate"));

            boolean hasFilters = (q != null && !q.isBlank()) || (status != null && !status.isBlank() && !"ALL".equals(status))
                    || (type != null && !type.isBlank() && !"ALL".equals(type))
                    || minAmt != null || maxAmt != null || startTs != null || endTs != null;

            List<Transaction> transactions = hasFilters
                    ? transactionService.searchTransactions(userId, q, status, type, minAmt, maxAmt, startTs, endTs)
                    : transactionService.getUserTransactions(userId);

            if ("/transactions/export".equals(path)) {
                exportUserCsv(resp, transactions);
                return;
            }

            List<FraudAlert> alerts = transactionService.getUserAlerts(userId);
            int unreadNotifs = notificationDAO.countUnread(userId);

            req.setAttribute("transactions", transactions);
            req.setAttribute("alerts", alerts);
            req.setAttribute("unreadNotifs", unreadNotifs);
            req.getRequestDispatcher("/user-dashboard.jsp").forward(req, resp);
        } catch (DatabaseException e) {
            req.setAttribute("errorMessage", "Failed to retrieve ledger data: " + e.getMessage());
            req.getRequestDispatcher("/user-dashboard.jsp").forward(req, resp);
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
        String paymentType = req.getParameter("paymentType");
        String amountStr = req.getParameter("amount");
        String currency = req.getParameter("currency");
        String location = req.getParameter("location");
        String deviceFp = req.getParameter("deviceFingerprint");
        String category = req.getParameter("category");
        boolean isAsync = "true".equalsIgnoreCase(req.getParameter("asyncEvaluation"));

        String ipAddress = req.getParameter("ipAddress");
        if (ipAddress == null || ipAddress.isBlank()) {
            ipAddress = req.getRemoteAddr();
        }
        String browserInfo = req.getHeader("User-Agent");
        if (browserInfo != null && browserInfo.length() > 120) {
            browserInfo = browserInfo.substring(0, 120);
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr.trim());
            Transaction tx;

            if ("WIRE_TRANSFER".equalsIgnoreCase(paymentType)) {
                String recipientBank = req.getParameter("recipientBank");
                String recipientAccount = req.getParameter("recipientAccount");
                String swiftCode = req.getParameter("swiftCode");
                String wirePurpose = req.getParameter("wirePurpose");

                tx = new WireTransaction(null, userId, amount, currency, location, ipAddress,
                        deviceFp, category, recipientBank, recipientAccount, swiftCode, wirePurpose);
            } else {
                String cardNumber = req.getParameter("cardNumber");
                String cardLast4 = "0000";
                if (cardNumber != null && cardNumber.replaceAll("\\s+", "").length() >= 4) {
                    String clean = cardNumber.replaceAll("\\s+", "");
                    cardLast4 = clean.substring(clean.length() - 4);
                } else if (req.getParameter("cardNumberLast4") != null) {
                    cardLast4 = req.getParameter("cardNumberLast4").trim();
                }

                String cardNetwork = req.getParameter("cardNetwork");
                boolean cvvVerified = "true".equalsIgnoreCase(req.getParameter("cvvVerified"));
                String billingZip = req.getParameter("billingZip");

                tx = new CreditCardTransaction(null, userId, amount, currency, location, ipAddress,
                        deviceFp, category, cardLast4, cardNetwork, cvvVerified, billingZip);
            }
            tx.setBrowserInfo(browserInfo);

            if (isAsync) {
                boolean enqueued = transactionService.submitTransactionAsync(tx);
                if (enqueued) {
                    req.setAttribute("successMessage", "Transaction " + tx.getTransactionId() +
                            " successfully enqueued for asynchronous worker evaluation.");
                } else {
                    req.setAttribute("errorMessage", "Evaluation pipeline queue is currently at capacity. Please retry shortly.");
                }
                req.setAttribute("evaluatedTx", tx);
            } else {
                Transaction evaluated = transactionService.processTransactionSync(tx);
                req.setAttribute("evaluatedTx", evaluated);

                if (evaluated.getStatus() == Transaction.Status.APPROVED) {
                    req.setAttribute("successMessage", "Payment Approved! Risk Score: " +
                            String.format("%.2f", evaluated.getRiskScore()));
                } else if (evaluated.getStatus() == Transaction.Status.MONITOR) {
                    req.setAttribute("successMessage", "Payment Approved (Routine Monitoring Applied). Risk Score: " +
                            String.format("%.2f", evaluated.getRiskScore()));
                } else if (evaluated.getStatus() == Transaction.Status.REVIEW) {
                    req.setAttribute("warningMessage", "Payment Under Review: Unusual pattern detected. (Risk Score: " +
                            String.format("%.2f", evaluated.getRiskScore()) + ")");
                } else {
                    req.setAttribute("errorMessage", "Payment BLOCKED due to critical fraud risk! (Risk Score: " +
                            String.format("%.2f", evaluated.getRiskScore()) + ")");
                }
            }

            req.getRequestDispatcher("/new-transaction.jsp").forward(req, resp);

        } catch (NumberFormatException nfe) {
            req.setAttribute("errorMessage", "Invalid payment amount format.");
            req.getRequestDispatcher("/new-transaction.jsp").forward(req, resp);
        } catch (FraudDetectionException | DatabaseException ex) {
            req.setAttribute("errorMessage", "Transaction processing error: " + ex.getMessage());
            req.getRequestDispatcher("/new-transaction.jsp").forward(req, resp);
        }
    }

    private void exportUserCsv(HttpServletResponse resp, List<Transaction> txs) throws IOException {
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"my_transactions.csv\"");
        PrintWriter out = resp.getWriter();
        out.println("Transaction ID,Type,Amount,Currency,Location,Risk Score,Status,Timestamp,Details");
        for (Transaction tx : txs) {
            out.printf("%s,%s,%s,%s,%s,%.2f,%s,%s,%s%n",
                    csv(tx.getTransactionId()), csv(tx.getTransactionType().name()), tx.getAmount(),
                    csv(tx.getCurrency()), csv(tx.getLocation()), tx.getRiskScore(),
                    csv(tx.getStatus().name()), tx.getTimestamp(), csv(tx.getTransactionDetails()));
        }
        out.flush();
    }

    private String csv(String v) {
        if (v == null) return "";
        String escaped = v.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private BigDecimal parseDecimal(String val) {
        if (val == null || val.isBlank()) return null;
        try { return new BigDecimal(val.trim()); } catch (NumberFormatException e) { return null; }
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
