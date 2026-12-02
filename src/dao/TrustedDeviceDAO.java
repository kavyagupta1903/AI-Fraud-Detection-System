package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.TrustedDevice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO managing known & revoked trusted user devices.
 */
public class TrustedDeviceDAO implements GenericDAO<TrustedDevice, Long> {

    private final DBConnectionPool pool;

    public TrustedDeviceDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public TrustedDeviceDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public TrustedDevice save(TrustedDevice device) throws DatabaseException {
        Connection conn = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            saveOrTouchWithConnection(conn, device);
            conn.commit();
            return device;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed saving trusted device", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public void saveOrTouchWithConnection(Connection conn, TrustedDevice d) throws SQLException {
        String sql = "MERGE INTO trusted_devices (user_id, device_fingerprint, browser_info, ip_address, is_trusted, last_seen, revoked_at) " +
                     "KEY(user_id, device_fingerprint) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, NULL)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, d.getUserId());
            ps.setString(2, d.getDeviceFingerprint());
            ps.setString(3, d.getBrowserInfo());
            ps.setString(4, d.getIpAddress());
            ps.setBoolean(5, d.isTrusted());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<TrustedDevice> findById(Long deviceId) throws DatabaseException {
        String sql = "SELECT * FROM trusted_devices WHERE device_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, deviceId);
            rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
            return Optional.empty();
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying device by id", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public Optional<TrustedDevice> findByUserAndFingerprint(Long userId, String fingerprint) throws DatabaseException {
        String sql = "SELECT * FROM trusted_devices WHERE user_id = ? AND device_fingerprint = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setString(2, fingerprint);
            rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
            return Optional.empty();
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed checking trusted device", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public List<TrustedDevice> findByUserId(Long userId) throws DatabaseException {
        String sql = "SELECT * FROM trusted_devices WHERE user_id = ? ORDER BY last_seen DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<TrustedDevice> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying user devices", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public int countTrustedByUserId(Long userId) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM trusted_devices WHERE user_id = ? AND is_trusted = TRUE";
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
            throw new DatabaseException("Failed counting trusted devices", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    public boolean revokeDevice(Long deviceId, Long userId) throws DatabaseException {
        String sql = "UPDATE trusted_devices SET is_trusted = FALSE, revoked_at = CURRENT_TIMESTAMP " +
                     "WHERE device_id = ? AND user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setLong(1, deviceId);
            ps.setLong(2, userId);
            int updated = ps.executeUpdate();
            conn.commit();
            return updated > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed revoking device", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    @Override
    public List<TrustedDevice> findAll() throws DatabaseException {
        String sql = "SELECT * FROM trusted_devices ORDER BY last_seen DESC LIMIT 200";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<TrustedDevice> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying all devices", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(TrustedDevice device) throws DatabaseException {
        String sql = "UPDATE trusted_devices SET is_trusted = ?, browser_info = ?, ip_address = ?, last_seen = CURRENT_TIMESTAMP WHERE device_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setBoolean(1, device.isTrusted());
            ps.setString(2, device.getBrowserInfo());
            ps.setString(3, device.getIpAddress());
            ps.setLong(4, device.getDeviceId());
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed updating device", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    @Override
    public boolean delete(Long deviceId) throws DatabaseException {
        String sql = "DELETE FROM trusted_devices WHERE device_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setLong(1, deviceId);
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed deleting device", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    private TrustedDevice mapRow(ResultSet rs) throws SQLException {
        TrustedDevice d = new TrustedDevice();
        d.setDeviceId(rs.getLong("device_id"));
        d.setUserId(rs.getLong("user_id"));
        d.setDeviceFingerprint(rs.getString("device_fingerprint"));
        d.setBrowserInfo(rs.getString("browser_info"));
        d.setIpAddress(rs.getString("ip_address"));
        d.setTrusted(rs.getBoolean("is_trusted"));
        d.setFirstSeen(rs.getTimestamp("first_seen"));
        d.setLastSeen(rs.getTimestamp("last_seen"));
        d.setRevokedAt(rs.getTimestamp("revoked_at"));
        return d;
    }
}
