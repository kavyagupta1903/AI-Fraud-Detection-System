package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.UserBehaviorProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO managing persistent per-user behavioral profiles.
 */
public class BehaviorProfileDAO implements GenericDAO<UserBehaviorProfile, Long> {

    private final DBConnectionPool pool;

    public BehaviorProfileDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public BehaviorProfileDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public UserBehaviorProfile save(UserBehaviorProfile profile) throws DatabaseException {
        Connection conn = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            saveWithConnection(conn, profile);
            conn.commit();
            return profile;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed saving behavioral profile for user: " + profile.getUserId(), e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public void saveWithConnection(Connection conn, UserBehaviorProfile p) throws SQLException {
        String sql = "MERGE INTO user_behavior_profiles (" +
                     "user_id, tx_count, avg_amount, m2_amount, std_dev_amount, max_amount, " +
                     "common_locations, common_devices, preferred_tx_type, common_hours, " +
                     "last_location, last_tx_timestamp, updated_at) KEY(user_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, p.getUserId());
            ps.setInt(2, p.getTxCount());
            ps.setDouble(3, p.getAvgAmount());
            ps.setDouble(4, p.getM2Amount());
            ps.setDouble(5, p.getStdDevAmount());
            ps.setDouble(6, p.getMaxAmount());
            ps.setString(7, p.getCommonLocations());
            ps.setString(8, p.getCommonDevices());
            ps.setString(9, p.getPreferredTxType());
            ps.setString(10, p.getCommonHours());
            ps.setString(11, p.getLastLocation());
            ps.setTimestamp(12, p.getLastTxTimestamp());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<UserBehaviorProfile> findById(Long userId) throws DatabaseException {
        String sql = "SELECT * FROM user_behavior_profiles WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed fetching behavioral profile for user: " + userId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public List<UserBehaviorProfile> findAll() throws DatabaseException {
        String sql = "SELECT * FROM user_behavior_profiles ORDER BY user_id ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<UserBehaviorProfile> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed listing behavioral profiles", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(UserBehaviorProfile profile) throws DatabaseException {
        save(profile);
        return true;
    }

    @Override
    public boolean delete(Long userId) throws DatabaseException {
        String sql = "DELETE FROM user_behavior_profiles WHERE user_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed deleting behavioral profile", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    private UserBehaviorProfile mapRow(ResultSet rs) throws SQLException {
        UserBehaviorProfile p = new UserBehaviorProfile();
        p.setUserId(rs.getLong("user_id"));
        p.setTxCount(rs.getInt("tx_count"));
        p.setAvgAmount(rs.getDouble("avg_amount"));
        p.setM2Amount(rs.getDouble("m2_amount"));
        p.setStdDevAmount(rs.getDouble("std_dev_amount"));
        p.setMaxAmount(rs.getDouble("max_amount"));
        p.setCommonLocations(rs.getString("common_locations"));
        p.setCommonDevices(rs.getString("common_devices"));
        p.setPreferredTxType(rs.getString("preferred_tx_type"));
        p.setCommonHours(rs.getString("common_hours"));
        p.setLastLocation(rs.getString("last_location"));
        p.setLastTxTimestamp(rs.getTimestamp("last_tx_timestamp"));
        p.setUpdatedAt(rs.getTimestamp("updated_at"));
        return p;
    }
}
