package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.FraudRule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO managing admin-configurable fraud detection rules.
 */
public class FraudRuleDAO implements GenericDAO<FraudRule, Long> {

    private final DBConnectionPool pool;

    public FraudRuleDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public FraudRuleDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public FraudRule save(FraudRule rule) throws DatabaseException {
        String sql = "INSERT INTO fraud_detection_rules (rule_code, rule_name, description, rule_type, " +
                     "threshold_value, risk_weight, priority, is_enabled, trigger_count, updated_by, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, rule.getRuleCode());
            ps.setString(2, rule.getRuleName());
            ps.setString(3, rule.getDescription());
            ps.setString(4, rule.getRuleType().name());
            ps.setDouble(5, rule.getThresholdValue());
            ps.setDouble(6, rule.getRiskWeight());
            ps.setInt(7, rule.getPriority());
            ps.setBoolean(8, rule.isEnabled());
            ps.setInt(9, rule.getTriggerCount());
            ps.setString(10, rule.getUpdatedBy() != null ? rule.getUpdatedBy() : "ADMIN");
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) rule.setRuleId(rs.getLong(1));
            conn.commit();
            return rule;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed to create fraud rule: " + rule.getRuleCode(), e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    @Override
    public Optional<FraudRule> findById(Long id) throws DatabaseException {
        String sql = "SELECT * FROM fraud_detection_rules WHERE rule_id = ?";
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
            throw new DatabaseException("Failed querying rule: " + id, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public List<FraudRule> findAll() throws DatabaseException {
        String sql = "SELECT * FROM fraud_detection_rules ORDER BY priority ASC, rule_id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<FraudRule> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying fraud rules", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public List<FraudRule> findEnabledRules() throws DatabaseException {
        String sql = "SELECT * FROM fraud_detection_rules WHERE is_enabled = TRUE ORDER BY priority ASC, rule_id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<FraudRule> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying enabled rules", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(FraudRule rule) throws DatabaseException {
        String sql = "UPDATE fraud_detection_rules SET rule_name = ?, description = ?, rule_type = ?, " +
                     "threshold_value = ?, risk_weight = ?, priority = ?, is_enabled = ?, updated_by = ?, " +
                     "updated_at = CURRENT_TIMESTAMP WHERE rule_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setString(1, rule.getRuleName());
            ps.setString(2, rule.getDescription());
            ps.setString(3, rule.getRuleType().name());
            ps.setDouble(4, rule.getThresholdValue());
            ps.setDouble(5, rule.getRiskWeight());
            ps.setInt(6, rule.getPriority());
            ps.setBoolean(7, rule.isEnabled());
            ps.setString(8, rule.getUpdatedBy() != null ? rule.getUpdatedBy() : "ADMIN");
            ps.setLong(9, rule.getRuleId());
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed updating rule: " + rule.getRuleId(), e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public boolean toggleRule(Long ruleId, boolean enabled, String updatedBy) throws DatabaseException {
        String sql = "UPDATE fraud_detection_rules SET is_enabled = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE rule_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setBoolean(1, enabled);
            ps.setString(2, updatedBy);
            ps.setLong(3, ruleId);
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed toggling rule: " + ruleId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public void incrementTriggerCount(String ruleCode) {
        if (ruleCode == null || ruleCode.isBlank()) return;
        String sql = "UPDATE fraud_detection_rules SET trigger_count = trigger_count + 1 WHERE rule_code = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, ruleCode);
            ps.executeUpdate();
        } catch (Exception ignored) {
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean delete(Long id) throws DatabaseException {
        String sql = "DELETE FROM fraud_detection_rules WHERE rule_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed deleting rule", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    private FraudRule mapRow(ResultSet rs) throws SQLException {
        FraudRule r = new FraudRule();
        r.setRuleId(rs.getLong("rule_id"));
        r.setRuleCode(rs.getString("rule_code"));
        r.setRuleName(rs.getString("rule_name"));
        r.setDescription(rs.getString("description"));
        r.setRuleType(FraudRule.RuleType.valueOf(rs.getString("rule_type")));
        r.setThresholdValue(rs.getDouble("threshold_value"));
        r.setRiskWeight(rs.getDouble("risk_weight"));
        r.setPriority(rs.getInt("priority"));
        r.setEnabled(rs.getBoolean("is_enabled"));
        r.setTriggerCount(rs.getInt("trigger_count"));
        r.setUpdatedBy(rs.getString("updated_by"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        return r;
    }
}
