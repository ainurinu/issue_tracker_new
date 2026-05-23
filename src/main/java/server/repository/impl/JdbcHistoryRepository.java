package server.repository.impl;

import server.db.DatabaseManager;
import server.model.HistoryEntry;
import server.repository.HistoryRepository;
import server.util.AppLogger;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class JdbcHistoryRepository implements HistoryRepository {

    private final JdbcUserRepository userRepo;

    public JdbcHistoryRepository(JdbcUserRepository userRepo) {
        this.userRepo = userRepo;
    }

    private Connection getConn() {
        return DatabaseManager.getInstance().getConnection();
    }

    @Override
    public HistoryEntry save(HistoryEntry entry) {
        String sql = "INSERT INTO history_entries (issue_id, changed_by_id, field_changed, old_value, new_value, created_at, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entry.getIssueId());
            ps.setObject(2, entry.getChangedBy() != null ? entry.getChangedBy().getId() : null);
            ps.setString(3, entry.getFieldChanged());
            ps.setString(4, entry.getOldValue());
            ps.setString(5, entry.getNewValue());
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) entry.setId(keys.getInt(1));
        } catch (SQLException e) {
            AppLogger.error("insert history error: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return entry;
    }

    @Override
    public List<HistoryEntry> findByIssueId(int issueId) {
        String sql = "SELECT * FROM history_entries WHERE issue_id = ? ORDER BY created_at ASC";
        List<HistoryEntry> entries = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, issueId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) entries.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByIssueId history error: " + e.getMessage());
        }
        return entries;
    }

    @Override
    public Optional<HistoryEntry> findById(Integer id) {
        String sql = "SELECT * FROM history_entries WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findById history error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<HistoryEntry> findAll() {
        List<HistoryEntry> entries = new ArrayList<>();
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery("SELECT * FROM history_entries ORDER BY created_at DESC");
            while (rs.next()) entries.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findAll history error: " + e.getMessage());
        }
        return entries;
    }

    @Override
    public void delete(Integer id) {
        try (PreparedStatement ps = getConn().prepareStatement("DELETE FROM history_entries WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("delete history error: " + e.getMessage());
        }
    }

    @Override
    public boolean exists(Integer id) {
        try (PreparedStatement ps = getConn().prepareStatement("SELECT COUNT(*) FROM history_entries WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            AppLogger.error("exists history error: " + e.getMessage());
        }
        return false;
    }

    @Override
    public int count() {
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM history_entries");
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            AppLogger.error("count history error: " + e.getMessage());
        }
        return 0;
    }

    private HistoryEntry mapRow(ResultSet rs) throws SQLException {
        HistoryEntry entry = new HistoryEntry();
        entry.setId(rs.getInt("id"));
        entry.setIssueId(rs.getInt("issue_id"));
        entry.setFieldChanged(rs.getString("field_changed"));
        entry.setOldValue(rs.getString("old_value"));
        entry.setNewValue(rs.getString("new_value"));
        entry.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());

        int changedById = rs.getInt("changed_by_id");
        if (!rs.wasNull()) {
            userRepo.findById(changedById).ifPresent(entry::setChangedBy);
        }
        return entry;
    }
}
