package dao;

import config.DBConnectionPool;
import exception.DatabaseException;
import model.InvestigationCase;
import model.InvestigationNote;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure JDBC DAO managing Fraud Investigation Cases and Analyst Investigation Notes.
 */
public class InvestigationCaseDAO implements GenericDAO<InvestigationCase, Long> {

    private final DBConnectionPool pool;

    public InvestigationCaseDAO() {
        this.pool = DBConnectionPool.getInstance();
    }

    public InvestigationCaseDAO(DBConnectionPool pool) {
        this.pool = pool;
    }

    @Override
    public InvestigationCase save(InvestigationCase invCase) throws DatabaseException {
        Connection conn = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            saveOrUpdateWithConnection(conn, invCase);
            conn.commit();
            return invCase;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed saving investigation case", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public void saveOrUpdateWithConnection(Connection conn, InvestigationCase c) throws SQLException {
        String sql = "MERGE INTO investigation_cases (transaction_id, user_id, assigned_admin, case_status, priority, resolution_summary, updated_at) " +
                     "KEY(transaction_id) VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getTransactionId());
            ps.setLong(2, c.getUserId());
            ps.setString(3, c.getAssignedAdmin());
            ps.setString(4, c.getCaseStatus().name());
            ps.setString(5, c.getPriority());
            ps.setString(6, c.getResolutionSummary());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) c.setCaseId(rs.getLong(1));
            }
        }
    }

    public Optional<InvestigationCase> findByTransactionId(String transactionId) throws DatabaseException {
        String sql = "SELECT * FROM investigation_cases WHERE transaction_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, transactionId);
            rs = ps.executeQuery();
            return rs.next() ? Optional.of(mapCase(rs)) : Optional.empty();
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying case for tx: " + transactionId, e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public Optional<InvestigationCase> findById(Long caseId) throws DatabaseException {
        String sql = "SELECT * FROM investigation_cases WHERE case_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, caseId);
            rs = ps.executeQuery();
            return rs.next() ? Optional.of(mapCase(rs)) : Optional.empty();
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying case by id", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public List<InvestigationCase> findAll() throws DatabaseException {
        String sql = "SELECT * FROM investigation_cases ORDER BY updated_at DESC LIMIT 200";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<InvestigationCase> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) list.add(mapCase(rs));
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed querying investigation cases", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean update(InvestigationCase c) throws DatabaseException {
        String sql = "UPDATE investigation_cases SET assigned_admin = ?, case_status = ?, priority = ?, resolution_summary = ?, updated_at = CURRENT_TIMESTAMP WHERE case_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setString(1, c.getAssignedAdmin());
            ps.setString(2, c.getCaseStatus().name());
            ps.setString(3, c.getPriority());
            ps.setString(4, c.getResolutionSummary());
            ps.setLong(5, c.getCaseId());
            int rows = ps.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed updating investigation case", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public InvestigationNote addNote(InvestigationNote note) throws DatabaseException {
        String sql = "INSERT INTO investigation_notes (case_id, author, note_text, created_at) VALUES (?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, note.getCaseId());
            ps.setString(2, note.getAuthor());
            ps.setString(3, note.getNoteText());
            ps.setTimestamp(4, note.getCreatedAt());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) note.setNoteId(rs.getLong(1));
            conn.commit();
            return note;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed adding investigation note", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    public List<InvestigationNote> findNotesByCaseId(Long caseId) throws DatabaseException {
        String sql = "SELECT * FROM investigation_notes WHERE case_id = ? ORDER BY created_at DESC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<InvestigationNote> list = new ArrayList<>();
        try {
            conn = pool.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, caseId);
            rs = ps.executeQuery();
            while (rs.next()) {
                InvestigationNote n = new InvestigationNote();
                n.setNoteId(rs.getLong("note_id"));
                n.setCaseId(rs.getLong("case_id"));
                n.setAuthor(rs.getString("author"));
                n.setNoteText(rs.getString("note_text"));
                n.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(n);
            }
            return list;
        } catch (SQLException e) {
            pool.recordFailedOperation();
            throw new DatabaseException("Failed fetching case notes", e);
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) pool.releaseConnection(conn);
        }
    }

    @Override
    public boolean delete(Long id) throws DatabaseException {
        String sql = "DELETE FROM investigation_cases WHERE case_id = ?";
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
            throw new DatabaseException("Failed deleting case", e);
        } finally {
            if (ps != null) try { ps.close(); } catch (SQLException ignored) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    private InvestigationCase mapCase(ResultSet rs) throws SQLException {
        InvestigationCase c = new InvestigationCase();
        c.setCaseId(rs.getLong("case_id"));
        c.setTransactionId(rs.getString("transaction_id"));
        c.setUserId(rs.getLong("user_id"));
        c.setAssignedAdmin(rs.getString("assigned_admin"));
        c.setCaseStatus(InvestigationCase.CaseStatus.valueOf(rs.getString("case_status")));
        c.setPriority(rs.getString("priority"));
        c.setResolutionSummary(rs.getString("resolution_summary"));
        c.setCreatedAt(rs.getTimestamp("created_at"));
        c.setUpdatedAt(rs.getTimestamp("updated_at"));
        return c;
    }
}
