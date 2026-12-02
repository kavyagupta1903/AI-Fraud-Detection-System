package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.LoginAttempt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO tracking user authentication attempts and recent security logs.
 */
public class LoginAttemptDAO implements GenericDAO<LoginAttempt, Long> {

    private final DBConnectionPool pool;

    public LoginAttemptDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public LoginAttemptDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public LoginAttempt save(LoginAttempt attempt) throws DatabaseException {
        String sql = "INSERT INTO login_attempts (username, ip_address, user_agent, success, failure_reason, attempted_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, attempt.getUsername());
            ps.setString(2, attempt.getIpAddress());
            ps.setString(3, attempt.getUserAgent());
            ps.setBoolean(4, attempt.isSuccess());
            ps.setString(5, attempt.getFailureReason());
            ps.setTimestamp(6, attempt.getAttemptedAt());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) attempt.setAttemptId(rs.getLong(1));
            conn.commit();
            return attempt;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed logging authentication attempt", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public List<LoginAttempt> findByUsername(String username, int limit) throws DatabaseException {
        String sql = "SELECT * FROM login_attempts WHERE username = ? ORDER BY attempted_at DESC LIMIT ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<LoginAttempt> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setInt(2, limit);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying login history", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public int countRecentFailures(String username, Timestamp since) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM login_attempts WHERE username = ? AND success = FALSE AND attempted_at >= ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setTimestamp(2, since);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed counting failed login attempts", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public Optional<LoginAttempt> findById(Long id) throws DatabaseException {
        String sql = "SELECT * FROM login_attempts WHERE attempt_id = ?";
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
            throw new DatabaseException("Failed querying attempt", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public List<LoginAttempt> findAll() throws DatabaseException {
        String sql = "SELECT * FROM login_attempts ORDER BY attempted_at DESC LIMIT 200";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<LoginAttempt> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying login attempts", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(LoginAttempt entity) {
        throw new UnsupportedOperationException("Login attempt records are append-only.");
    }

    @Override
    public boolean delete(Long id) {
        throw new UnsupportedOperationException("Login attempt records are append-only.");
    }

    private LoginAttempt mapRow(ResultSet rs) throws SQLException {
        LoginAttempt a = new LoginAttempt();
        a.setAttemptId(rs.getLong("attempt_id"));
        a.setUsername(rs.getString("username"));
        a.setIpAddress(rs.getString("ip_address"));
        a.setUserAgent(rs.getString("user_agent"));
        a.setSuccess(rs.getBoolean("success"));
        a.setFailureReason(rs.getString("failure_reason"));
        a.setAttemptedAt(rs.getTimestamp("attempted_at"));
        return a;
    }
}
