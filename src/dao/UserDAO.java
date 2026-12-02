package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.User;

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
 * Pure JDBC implementation of User DAO.
 * Uses PreparedStatements exclusively to eliminate SQL injection vulnerabilities.
 */
public class UserDAO implements GenericDAO<User, Long> {

    private static final String USER_COLUMNS =
            "user_id, username, password_hash, role, email, account_status, risk_classification, " +
            "failed_login_attempts, locked_until, last_login_at, last_login_ip, created_at";

    private final DBConnectionPool connectionPool;

    public UserDAO() {
        this.connectionPool = DBConnectionPool.getInstance();
    }

    public UserDAO(DBConnectionPool connectionPool) {
        this.connectionPool = connectionPool;
    }

    @Override
    public User save(User user) throws DatabaseException {
        String sql = "INSERT INTO users (username, password_hash, role, email, account_status, risk_classification, " +
                     "failed_login_attempts, locked_until, last_login_at, last_login_ip, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);

            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getRole().name());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getAccountStatus());
            ps.setString(6, user.getRiskClassification());
            ps.setInt(7, user.getFailedLoginAttempts());
            ps.setTimestamp(8, user.getLockedUntil());
            ps.setTimestamp(9, user.getLastLoginAt());
            ps.setString(10, user.getLastLoginIp());
            ps.setTimestamp(11, user.getCreatedAt());

            int affectedRows = ps.executeUpdate();
            if (affectedRows == 0) {
                conn.rollback();
                throw new DatabaseException("Creating user failed, no rows affected.");
            }

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                user.setUserId(rs.getLong(1));
            }
            conn.commit();
            return user;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new DatabaseException("Failed to persist user: " + user.getUsername(), e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    @Override
    public Optional<User> findById(Long userId) throws DatabaseException {
        String sql = "SELECT " + USER_COLUMNS + " FROM users WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();

            if (rs.next()) {
                return Optional.of(mapResultSetToUser(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed to query user by ID: " + userId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    public Optional<User> findByUsername(String username) throws DatabaseException {
        String sql = "SELECT " + USER_COLUMNS + " FROM users WHERE username = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();

            if (rs.next()) {
                return Optional.of(mapResultSetToUser(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed to query user by username: " + username, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    @Override
    public List<User> findAll() throws DatabaseException {
        String sql = "SELECT " + USER_COLUMNS + " FROM users ORDER BY user_id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<User> users = new ArrayList<>();

        try {
            conn = connectionPool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();

            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
            return users;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            throw new DatabaseException("Failed to query all users", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) connectionPool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(User user) throws DatabaseException {
        String sql = "UPDATE users SET username = ?, password_hash = ?, role = ?, email = ?, " +
                     "account_status = ?, risk_classification = ? WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;

        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);

            ps = conn.prepareStatement(sql);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getRole().name());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getAccountStatus());
            ps.setString(6, user.getRiskClassification());
            ps.setLong(7, user.getUserId());

            int updated = ps.executeUpdate();
            conn.commit();
            return updated > 0;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new DatabaseException("Failed to update user: " + user.getUserId(), e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    public boolean updatePasswordHash(Long userId, String newPasswordHash) throws DatabaseException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setString(1, newPasswordHash);
            ps.setLong(2, userId);
            int updated = ps.executeUpdate();
            conn.commit();
            return updated > 0;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed updating password hash for user: " + userId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    public void updateLoginSecurityState(Long userId, int failedAttempts, Timestamp lockedUntil,
                                         Timestamp lastLoginAt, String lastLoginIp, String accountStatus)
            throws DatabaseException {
        String sql = "UPDATE users SET failed_login_attempts = ?, locked_until = ?, " +
                     "last_login_at = COALESCE(?, last_login_at), last_login_ip = COALESCE(?, last_login_ip), " +
                     "account_status = COALESCE(?, account_status) WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setInt(1, failedAttempts);
            ps.setTimestamp(2, lockedUntil);
            ps.setTimestamp(3, lastLoginAt);
            ps.setString(4, lastLoginIp);
            ps.setString(5, accountStatus);
            ps.setLong(6, userId);
            ps.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed updating login security state for user: " + userId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    public boolean updateAccountRiskAndStatus(Long userId, String accountStatus, String riskClassification)
            throws DatabaseException {
        String sql = "UPDATE users SET account_status = ?, risk_classification = ?, " +
                     "locked_until = CASE WHEN ? = 'ACTIVE' THEN NULL ELSE locked_until END, " +
                     "failed_login_attempts = CASE WHEN ? = 'ACTIVE' THEN 0 ELSE failed_login_attempts END " +
                     "WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setString(1, accountStatus);
            ps.setString(2, riskClassification);
            ps.setString(3, accountStatus);
            ps.setString(4, accountStatus);
            ps.setLong(5, userId);
            int updated = ps.executeUpdate();
            conn.commit();
            return updated > 0;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed updating account status/risk for user: " + userId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    @Override
    public boolean delete(Long userId) throws DatabaseException {
        String sql = "DELETE FROM users WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;

        try {
            conn = connectionPool.getConnection();
            conn.setAutoCommit(false);

            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);

            int deleted = ps.executeUpdate();
            conn.commit();
            return deleted > 0;
        } catch (SQLException e) {
            connectionPool.recordFailedOperation();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new DatabaseException("Failed to delete user: " + userId, e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                connectionPool.releaseConnection(conn);
            }
        }
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getLong("user_id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(User.Role.valueOf(rs.getString("role")));
        user.setEmail(rs.getString("email"));
        user.setAccountStatus(rs.getString("account_status"));
        user.setRiskClassification(rs.getString("risk_classification"));
        user.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));
        user.setLockedUntil(rs.getTimestamp("locked_until"));
        user.setLastLoginAt(rs.getTimestamp("last_login_at"));
        user.setLastLoginIp(rs.getString("last_login_ip"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        return user;
    }
}
