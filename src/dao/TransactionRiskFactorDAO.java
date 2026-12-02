package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.TransactionRiskFactor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO managing structured per-transaction risk factors and explanations.
 */
public class TransactionRiskFactorDAO implements GenericDAO<TransactionRiskFactor, Long> {

    private final DBConnectionPool pool;

    public TransactionRiskFactorDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public TransactionRiskFactorDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public TransactionRiskFactor save(TransactionRiskFactor factor) throws DatabaseException {
        Connection conn = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            saveWithConnection(conn, factor);
            conn.commit();
            return factor;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed saving risk factor", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public void saveWithConnection(Connection conn, TransactionRiskFactor f) throws SQLException {
        String sql = "INSERT INTO transaction_risk_factors (transaction_id, factor_code, factor_category, score_contribution, user_explanation) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, f.getTransactionId());
            ps.setString(2, f.getFactorCode());
            ps.setString(3, f.getFactorCategory());
            ps.setDouble(4, f.getScoreContribution());
            ps.setString(5, f.getUserExplanation());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) f.setFactorId(rs.getLong(1));
            }
        }
    }

    public void saveBatchWithConnection(Connection conn, String transactionId, List<TransactionRiskFactor> factors) throws SQLException {
        if (factors == null || factors.isEmpty()) return;
        String del = "DELETE FROM transaction_risk_factors WHERE transaction_id = ?";
        try (PreparedStatement dps = conn.prepareStatement(del)) {
            dps.setString(1, transactionId);
            dps.executeUpdate();
        }
        for (TransactionRiskFactor f : factors) {
            f.setTransactionId(transactionId);
            saveWithConnection(conn, f);
        }
    }

    public List<TransactionRiskFactor> findByTransactionId(String transactionId) throws DatabaseException {
        String sql = "SELECT * FROM transaction_risk_factors WHERE transaction_id = ? ORDER BY score_contribution DESC, factor_id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<TransactionRiskFactor> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, transactionId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying risk factors for tx: " + transactionId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public Optional<TransactionRiskFactor> findById(Long id) throws DatabaseException {
        String sql = "SELECT * FROM transaction_risk_factors WHERE factor_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            rs = ps.executeQuery();
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying factor", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public List<TransactionRiskFactor> findAll() throws DatabaseException {
        String sql = "SELECT * FROM transaction_risk_factors ORDER BY factor_id DESC LIMIT 200";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<TransactionRiskFactor> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying risk factors", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(TransactionRiskFactor entity) {
        throw new UnsupportedOperationException("Transaction risk factors are immutable snapshots.");
    }

    @Override
    public boolean delete(Long id) {
        throw new UnsupportedOperationException("Transaction risk factors cannot be deleted individually.");
    }

    private TransactionRiskFactor mapRow(ResultSet rs) throws SQLException {
        TransactionRiskFactor f = new TransactionRiskFactor();
        f.setFactorId(rs.getLong("factor_id"));
        f.setTransactionId(rs.getString("transaction_id"));
        f.setFactorCode(rs.getString("factor_code"));
        f.setFactorCategory(rs.getString("factor_category"));
        f.setScoreContribution(rs.getDouble("score_contribution"));
        f.setUserExplanation(rs.getString("user_explanation"));
        f.setCreatedAt(rs.getTimestamp("created_at"));
        return f;
    }
}
