package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.CreditCardTransaction;
import model.Transaction;
import model.WireTransaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC Implementation of Transaction DAO supporting polymorphic persistence
 * for CreditCardTransaction and WireTransaction.
 */
public class TransactionDAO implements GenericDAO<Transaction, String> {

    private final DBConnectionPool connectionPool;

    public TransactionDAO() {
        this.connectionPool = DBConnectionPool.getInstance();
    }

    public TransactionDAO(DBConnectionPool connectionPool) {
        this.connectionPool = connectionPool;
    }

    @Override
    public Transaction save(Transaction tx) throws DatabaseException {
        Connection conn = null;
        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false); // Begin transaction

            saveWithConnection(conn, tx);

            conn.commit(); // Commit transaction
            return tx;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException re) { /* ignored */ }
            }
            throw new DatabaseException("Failed to persist transaction: " + tx.getTransactionId(), e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    /**
     * Persists transaction within an existing caller-managed JDBC transaction.
     */
    public void saveWithConnection(Connection conn, Transaction tx) throws SQLException {
        String sql = "MERGE INTO transactions (" +
                "transaction_id, user_id, amount, currency, transaction_type, location, ip_address, " +
                "device_fingerprint, browser_info, category, timestamp, risk_score, status, " +
                "card_number_last4, card_network, cvv_verified, billing_zip, " +
                "recipient_bank, recipient_account, swift_code, wire_purpose, " +
                "evaluation_notes, decision_engine) KEY(transaction_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tx.getTransactionId());
            ps.setLong(2, tx.getUserId());
            ps.setBigDecimal(3, tx.getAmount());
            ps.setString(4, tx.getCurrency());
            ps.setString(5, tx.getTransactionType().name());
            ps.setString(6, tx.getLocation());
            ps.setString(7, tx.getIpAddress());
            ps.setString(8, tx.getDeviceFingerprint());
            ps.setString(9, tx.getBrowserInfo());
            ps.setString(10, tx.getCategory());
            ps.setTimestamp(11, tx.getTimestamp());
            ps.setDouble(12, tx.getRiskScore());
            ps.setString(13, tx.getStatus().name());

            // Polymorphic field handling
            if (tx instanceof CreditCardTransaction) {
                CreditCardTransaction cc = (CreditCardTransaction) tx;
                ps.setString(14, cc.getCardNumberLast4());
                ps.setString(15, cc.getCardNetwork());
                ps.setBoolean(16, cc.isCvvVerified());
                ps.setString(17, cc.getBillingZip());

                ps.setNull(18, java.sql.Types.VARCHAR);
                ps.setNull(19, java.sql.Types.VARCHAR);
                ps.setNull(20, java.sql.Types.VARCHAR);
                ps.setNull(21, java.sql.Types.VARCHAR);
            } else if (tx instanceof WireTransaction) {
                WireTransaction wt = (WireTransaction) tx;
                ps.setNull(14, java.sql.Types.VARCHAR);
                ps.setNull(15, java.sql.Types.VARCHAR);
                ps.setNull(16, java.sql.Types.BOOLEAN);
                ps.setNull(17, java.sql.Types.VARCHAR);

                ps.setString(18, wt.getRecipientBank());
                ps.setString(19, wt.getRecipientAccount());
                ps.setString(20, wt.getSwiftCode());
                ps.setString(21, wt.getWirePurpose());
            } else {
                ps.setNull(14, java.sql.Types.VARCHAR);
                ps.setNull(15, java.sql.Types.VARCHAR);
                ps.setNull(16, java.sql.Types.BOOLEAN);
                ps.setNull(17, java.sql.Types.VARCHAR);
                ps.setNull(18, java.sql.Types.VARCHAR);
                ps.setNull(19, java.sql.Types.VARCHAR);
                ps.setNull(20, java.sql.Types.VARCHAR);
                ps.setNull(21, java.sql.Types.VARCHAR);
            }

            ps.setString(22, tx.getEvaluationNotes());
            ps.setString(23, tx.getDecisionEngine());

            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Transaction> findById(String transactionId) throws DatabaseException {
        String sql = "SELECT * FROM transactions WHERE transaction_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, transactionId);
            rs = ps.executeQuery();

            if (rs.next()) {
                return Optional.of(mapResultSetToTransaction(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query transaction by ID: " + transactionId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    @Override
    public List<Transaction> findAll() throws DatabaseException {
        return findRecentTransactions(500);
    }

    public List<Transaction> findRecentTransactions(int limit) throws DatabaseException {
        String sql = "SELECT * FROM transactions ORDER BY timestamp DESC LIMIT ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Transaction> list = new ArrayList<>();

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limit);
            rs = ps.executeQuery();

            while (rs.next()) {
                list.add(mapResultSetToTransaction(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query recent transactions", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    public List<Transaction> findByUserId(Long userId) throws DatabaseException {
        String sql = "SELECT * FROM transactions WHERE user_id = ? ORDER BY timestamp DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Transaction> list = new ArrayList<>();

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();

            while (rs.next()) {
                list.add(mapResultSetToTransaction(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query transactions for user: " + userId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    public List<Transaction> findByStatus(Transaction.Status status) throws DatabaseException {
        String sql = "SELECT * FROM transactions WHERE status = ? ORDER BY timestamp DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Transaction> list = new ArrayList<>();

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, status.name());
            rs = ps.executeQuery();

            while (rs.next()) {
                list.add(mapResultSetToTransaction(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query transactions by status: " + status, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * Counts how many transactions a user performed since a given timestamp (used in velocity checks).
     */
    public int countTransactionsByUserIdSince(Long userId, Timestamp since) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND timestamp >= ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setTimestamp(2, since);
            rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count user transaction velocity", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * Atomic status and risk update for review decisions.
     */
    public boolean updateStatusAndRisk(String transactionId, double riskScore,
                                       Transaction.Status status, String notes, String engine)
            throws DatabaseException {
        String sql = "UPDATE transactions SET risk_score = ?, status = ?, evaluation_notes = ?, decision_engine = ? " +
                     "WHERE transaction_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;

        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);

            ps = conn.prepareStatement(sql);
            ps.setDouble(1, riskScore);
            ps.setString(2, status.name());
            ps.setString(3, notes);
            ps.setString(4, engine);
            ps.setString(5, transactionId);

            int updated = ps.executeUpdate();
            conn.commit();
            return updated > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException re) { /* ignored */ }
            }
            throw new DatabaseException("Failed to update transaction status: " + transactionId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    @Override
    public boolean update(Transaction tx) throws DatabaseException {
        return updateStatusAndRisk(tx.getTransactionId(), tx.getRiskScore(), tx.getStatus(),
                tx.getEvaluationNotes(), tx.getDecisionEngine());
    }

    @Override
    public boolean delete(String transactionId) throws DatabaseException {
        String sql = "DELETE FROM transactions WHERE transaction_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;

        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);

            ps = conn.prepareStatement(sql);
            ps.setString(1, transactionId);

            int deleted = ps.executeUpdate();
            conn.commit();
            return deleted > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException re) { /* ignored */ }
            }
            throw new DatabaseException("Failed to delete transaction: " + transactionId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    /**
     * Polymorphic factory mapping ResultSet row to concrete Transaction subclass.
     */
    private Transaction mapResultSetToTransaction(ResultSet rs) throws SQLException {
        String typeStr = rs.getString("transaction_type");
        Transaction.TransactionType type = Transaction.TransactionType.valueOf(typeStr);

        Transaction tx;
        if (type == Transaction.TransactionType.CREDIT_CARD) {
            CreditCardTransaction cc = new CreditCardTransaction();
            cc.setCardNumberLast4(rs.getString("card_number_last4"));
            cc.setCardNetwork(rs.getString("card_network"));
            cc.setCvvVerified(rs.getBoolean("cvv_verified"));
            cc.setBillingZip(rs.getString("billing_zip"));
            tx = cc;
        } else {
            WireTransaction wt = new WireTransaction();
            wt.setRecipientBank(rs.getString("recipient_bank"));
            wt.setRecipientAccount(rs.getString("recipient_account"));
            wt.setSwiftCode(rs.getString("swift_code"));
            wt.setWirePurpose(rs.getString("wire_purpose"));
            tx = wt;
        }

        tx.setTransactionId(rs.getString("transaction_id"));
        tx.setUserId(rs.getLong("user_id"));
        tx.setAmount(rs.getBigDecimal("amount"));
        tx.setCurrency(rs.getString("currency"));
        tx.setTransactionType(type);
        tx.setLocation(rs.getString("location"));
        tx.setIpAddress(rs.getString("ip_address"));
        tx.setDeviceFingerprint(rs.getString("device_fingerprint"));
        try { tx.setBrowserInfo(rs.getString("browser_info")); } catch (SQLException ignored) {}
        tx.setCategory(rs.getString("category"));
        tx.setTimestamp(rs.getTimestamp("timestamp"));
        tx.setRiskScore(rs.getDouble("risk_score"));
        tx.setStatus(Transaction.Status.valueOf(rs.getString("status")));
        tx.setEvaluationNotes(rs.getString("evaluation_notes"));
        tx.setDecisionEngine(rs.getString("decision_engine"));

        return tx;
    }

    /**
     * Multi-criteria prepared-statement query supporting user isolation (when userId != null)
     * and search, status, type, amount range, and date range filtering.
     */
    public List<Transaction> findByFilters(Long userId, String txIdQuery, String status, String type,
                                           java.math.BigDecimal minAmount, java.math.BigDecimal maxAmount,
                                           Timestamp startTs, Timestamp endTs, int limit) throws DatabaseException {
        StringBuilder sql = new StringBuilder("SELECT * FROM transactions WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (userId != null) {
            sql.append(" AND user_id = ?");
            params.add(userId);
        }
        if (txIdQuery != null && !txIdQuery.isBlank()) {
            sql.append(" AND (UPPER(transaction_id) LIKE ? OR UPPER(location) LIKE ?)");
            String like = "%" + txIdQuery.trim().toUpperCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND status = ?");
            params.add(status.trim().toUpperCase());
        }
        if (type != null && !type.isBlank() && !"ALL".equalsIgnoreCase(type)) {
            sql.append(" AND transaction_type = ?");
            params.add(type.trim().toUpperCase());
        }
        if (minAmount != null) {
            sql.append(" AND amount >= ?");
            params.add(minAmount);
        }
        if (maxAmount != null) {
            sql.append(" AND amount <= ?");
            params.add(maxAmount);
        }
        if (startTs != null) {
            sql.append(" AND timestamp >= ?");
            params.add(startTs);
        }
        if (endTs != null) {
            sql.append(" AND timestamp <= ?");
            params.add(endTs);
        }

        sql.append(" ORDER BY timestamp DESC LIMIT ?");
        params.add(limit > 0 ? limit : 200);

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Transaction> list = new ArrayList<>();
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapResultSetToTransaction(rs));
            }
            return list;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed executing filtered transaction search", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * Counts blocked or review transactions for a user since a timestamp (repeated failed/blocked payment tracking).
     */
    public int countSuspiciousOrBlockedSince(Long userId, Timestamp since) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND status IN ('BLOCKED', 'REVIEW') AND timestamp >= ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setTimestamp(2, since);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed counting failed/suspicious attempts", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * Returns recent N transaction amounts for rapid escalation checks.
     */
    public double getRecentAverageAmount(Long userId, int limit) throws DatabaseException {
        String sql = "SELECT AVG(amount) FROM (SELECT amount FROM transactions WHERE user_id = ? ORDER BY timestamp DESC LIMIT ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            rs = ps.executeQuery();
            return rs.next() ? rs.getDouble(1) : 0.0;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed computing recent transaction amount average", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * Aggregates user risk statistics directly from persisted transactions.
     */
    public java.util.Map<String, Object> aggregateUserStats(Long userId) throws DatabaseException {
        String sql = "SELECT COUNT(*) AS total_tx, " +
                     "COALESCE(AVG(risk_score), 0.0) AS avg_risk, " +
                     "SUM(CASE WHEN status IN ('REVIEW', 'MONITOR') THEN 1 ELSE 0 END) AS suspicious_cnt, " +
                     "SUM(CASE WHEN status = 'BLOCKED' THEN 1 ELSE 0 END) AS blocked_cnt " +
                     "FROM transactions WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            if (rs.next()) {
                stats.put("totalTx", rs.getInt("total_tx"));
                stats.put("avgRisk", rs.getDouble("avg_risk"));
                stats.put("suspiciousCount", rs.getInt("suspicious_cnt"));
                stats.put("blockedCount", rs.getInt("blocked_cnt"));
            }
            return stats;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed aggregating user risk metrics", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * SQL-backed geographical concentration & risk summary within optional date range.
     */
    public List<java.util.Map<String, Object>> aggregateByRegion(Timestamp startTs, Timestamp endTs) throws DatabaseException {
        StringBuilder sql = new StringBuilder(
                "SELECT location, COUNT(*) AS tx_count, COALESCE(SUM(amount), 0) AS total_volume, " +
                "COALESCE(AVG(risk_score), 0) AS avg_risk, " +
                "SUM(CASE WHEN status IN ('REVIEW', 'BLOCKED') THEN 1 ELSE 0 END) AS flagged_count " +
                "FROM transactions WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (startTs != null) { sql.append(" AND timestamp >= ?"); params.add(startTs); }
        if (endTs != null) { sql.append(" AND timestamp <= ?"); params.add(endTs); }
        sql.append(" GROUP BY location ORDER BY flagged_count DESC, avg_risk DESC");

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<java.util.Map<String, Object>> rows = new ArrayList<>();
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) {
                java.util.Map<String, Object> row = new java.util.HashMap<>();
                row.put("location", rs.getString("location"));
                row.put("txCount", rs.getInt("tx_count"));
                row.put("totalVolume", rs.getDouble("total_volume"));
                row.put("avgRisk", rs.getDouble("avg_risk"));
                row.put("flaggedCount", rs.getInt("flagged_count"));
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed aggregating geo region analytics", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * SQL-backed transaction type risk summary within optional date range.
     */
    public List<java.util.Map<String, Object>> aggregateByType(Timestamp startTs, Timestamp endTs) throws DatabaseException {
        StringBuilder sql = new StringBuilder(
                "SELECT transaction_type, COUNT(*) AS tx_count, COALESCE(SUM(amount), 0) AS total_volume, " +
                "COALESCE(AVG(risk_score), 0) AS avg_risk, " +
                "SUM(CASE WHEN status IN ('REVIEW', 'BLOCKED') THEN 1 ELSE 0 END) AS flagged_count " +
                "FROM transactions WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (startTs != null) { sql.append(" AND timestamp >= ?"); params.add(startTs); }
        if (endTs != null) { sql.append(" AND timestamp <= ?"); params.add(endTs); }
        sql.append(" GROUP BY transaction_type");

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<java.util.Map<String, Object>> rows = new ArrayList<>();
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            rs = ps.executeQuery();
            while (rs.next()) {
                java.util.Map<String, Object> row = new java.util.HashMap<>();
                row.put("type", rs.getString("transaction_type"));
                row.put("txCount", rs.getInt("tx_count"));
                row.put("totalVolume", rs.getDouble("total_volume"));
                row.put("avgRisk", rs.getDouble("avg_risk"));
                row.put("flaggedCount", rs.getInt("flagged_count"));
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed aggregating type analytics", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * SQL-backed suspicious device summary.
     */
    public List<java.util.Map<String, Object>> aggregateSuspiciousDevices(int limit) throws DatabaseException {
        String sql = "SELECT COALESCE(device_fingerprint, 'UNKNOWN') AS device_fp, " +
                     "MAX(COALESCE(browser_info, 'Unknown')) AS browser_info, " +
                     "COUNT(*) AS tx_count, COALESCE(AVG(risk_score), 0) AS avg_risk, " +
                     "SUM(CASE WHEN status IN ('REVIEW', 'BLOCKED') THEN 1 ELSE 0 END) AS flagged_count " +
                     "FROM transactions GROUP BY COALESCE(device_fingerprint, 'UNKNOWN') " +
                     "ORDER BY flagged_count DESC, avg_risk DESC LIMIT ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<java.util.Map<String, Object>> rows = new ArrayList<>();
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limit);
            rs = ps.executeQuery();
            while (rs.next()) {
                java.util.Map<String, Object> row = new java.util.HashMap<>();
                row.put("deviceFingerprint", rs.getString("device_fp"));
                row.put("browserInfo", rs.getString("browser_info"));
                row.put("txCount", rs.getInt("tx_count"));
                row.put("avgRisk", rs.getDouble("avg_risk"));
                row.put("flaggedCount", rs.getInt("flagged_count"));
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed aggregating suspicious devices", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    /**
     * Returns distinct locations and frequency counts observed for a specific user.
     */
    public List<java.util.Map<String, Object>> findLocationHistoryByUserId(Long userId) throws DatabaseException {
        String sql = "SELECT location, COUNT(*) AS cnt, MAX(timestamp) AS last_seen " +
                     "FROM transactions WHERE user_id = ? GROUP BY location ORDER BY last_seen DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<java.util.Map<String, Object>> rows = new ArrayList<>();
        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) {
                java.util.Map<String, Object> row = new java.util.HashMap<>();
                row.put("location", rs.getString("location"));
                row.put("count", rs.getInt("cnt"));
                row.put("lastSeen", rs.getTimestamp("last_seen"));
                rows.add(row);
            }
            return rows;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed querying location history for user: " + userId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }
}
