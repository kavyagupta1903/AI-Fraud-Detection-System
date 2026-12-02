package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.SecurityNotification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO managing user Security Notification Centre entries.
 */
public class SecurityNotificationDAO implements GenericDAO<SecurityNotification, Long> {

    private final DBConnectionPool pool;

    public SecurityNotificationDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public SecurityNotificationDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public SecurityNotification save(SecurityNotification n) throws DatabaseException {
        Connection conn = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            saveWithConnection(conn, n);
            conn.commit();
            return n;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed saving security notification", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public void saveWithConnection(Connection conn, SecurityNotification n) throws SQLException {
        String sql = "INSERT INTO security_notifications (user_id, transaction_id, notification_type, title, message, severity, is_read, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, n.getUserId());
            ps.setString(2, n.getTransactionId());
            ps.setString(3, n.getNotificationType());
            ps.setString(4, n.getTitle());
            ps.setString(5, n.getMessage());
            ps.setString(6, n.getSeverity());
            ps.setBoolean(7, n.isRead());
            ps.setTimestamp(8, n.getCreatedAt());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) n.setNotificationId(rs.getLong(1));
            }
        }
    }

    public List<SecurityNotification> findByUserId(Long userId) throws DatabaseException {
        String sql = "SELECT * FROM security_notifications WHERE user_id = ? ORDER BY created_at DESC LIMIT 100";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<SecurityNotification> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying notifications", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public boolean markAsRead(Long notificationId, Long userId) throws DatabaseException {
        String sql = "UPDATE security_notifications SET is_read = TRUE WHERE notification_id = ? AND user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed marking notification read", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public int countUnread(Long userId) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM security_notifications WHERE user_id = ? AND is_read = FALSE";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed counting unread notifications", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public Optional<SecurityNotification> findById(Long id) throws DatabaseException {
        String sql = "SELECT * FROM security_notifications WHERE notification_id = ?";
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
            throw new DatabaseException("Failed finding notification", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public List<SecurityNotification> findAll() throws DatabaseException {
        String sql = "SELECT * FROM security_notifications ORDER BY created_at DESC LIMIT 200";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<SecurityNotification> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed listing notifications", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(SecurityNotification n) throws DatabaseException {
        return markAsRead(n.getNotificationId(), n.getUserId());
    }

    @Override
    public boolean delete(Long id) throws DatabaseException {
        String sql = "DELETE FROM security_notifications WHERE notification_id = ?";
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
            throw new DatabaseException("Failed deleting notification", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    private SecurityNotification mapRow(ResultSet rs) throws SQLException {
        SecurityNotification n = new SecurityNotification();
        n.setNotificationId(rs.getLong("notification_id"));
        n.setUserId(rs.getLong("user_id"));
        n.setTransactionId(rs.getString("transaction_id"));
        n.setNotificationType(rs.getString("notification_type"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setSeverity(rs.getString("severity"));
        n.setRead(rs.getBoolean("is_read"));
        n.setCreatedAt(rs.getTimestamp("created_at"));
        return n;
    }
}
