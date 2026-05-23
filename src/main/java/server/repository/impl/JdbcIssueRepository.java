package server.repository.impl;

import server.db.DatabaseManager;
import server.model.*;
import server.repository.IssueRepository;
import server.util.AppLogger;
import common.enums.IssueStatus;
import common.enums.Priority;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * MySQL JDBC implementation of IssueRepository.
 */
public class JdbcIssueRepository implements IssueRepository {

    private final JdbcUserRepository userRepo;

    public JdbcIssueRepository(JdbcUserRepository userRepo) {
        this.userRepo = userRepo;
    }

    private Connection getConn() {
        return DatabaseManager.getInstance().getConnection();
    }

    @Override
    public Issue save(Issue issue) {
        if (issue.getId() == 0) {
            return insert(issue);
        } else {
            return update(issue);
        }
    }

    private Issue insert(Issue issue) {
        String sql = "INSERT INTO issues (title, description, status, priority, project_name, reporter_id, assignee_id, created_at, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, issue.getTitle());
            ps.setString(2, issue.getDescription());
            ps.setString(3, issue.getStatus().name());
            ps.setString(4, issue.getPriority().name());
            ps.setString(5, issue.getProjectName());
            ps.setObject(6, issue.getReporter() != null ? issue.getReporter().getId() : null);
            ps.setObject(7, issue.getAssignee() != null ? issue.getAssignee().getId() : null);
            ps.setTimestamp(8, Timestamp.valueOf(LocalDateTime.now()));
            ps.setTimestamp(9, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) issue.setId(keys.getInt(1));
        } catch (SQLException e) {
            AppLogger.error("Failed to insert issue: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return issue;
    }

    private Issue update(Issue issue) {
        String sql = "UPDATE issues SET title=?, description=?, status=?, priority=?, project_name=?, reporter_id=?, assignee_id=?, updated_at=? WHERE id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, issue.getTitle());
            ps.setString(2, issue.getDescription());
            ps.setString(3, issue.getStatus().name());
            ps.setString(4, issue.getPriority().name());
            ps.setString(5, issue.getProjectName());
            ps.setObject(6, issue.getReporter() != null ? issue.getReporter().getId() : null);
            ps.setObject(7, issue.getAssignee() != null ? issue.getAssignee().getId() : null);
            ps.setTimestamp(8, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(9, issue.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to update issue: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return issue;
    }

    @Override
    public Optional<Issue> findById(Integer id) {
        String sql = "SELECT * FROM issues WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findById issue error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Issue> findAll() {
        String sql = "SELECT * FROM issues ORDER BY updated_at DESC";
        List<Issue> issues = new ArrayList<>();
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) issues.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findAll issues error: " + e.getMessage());
        }
        return issues;
    }

    @Override
    public void delete(Integer id) {
        String sql = "DELETE FROM issues WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("delete issue error: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean exists(Integer id) {
        String sql = "SELECT COUNT(*) FROM issues WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            AppLogger.error("exists issue error: " + e.getMessage());
        }
        return false;
    }

    @Override
    public int count() {
        String sql = "SELECT COUNT(*) FROM issues";
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            AppLogger.error("count issues error: " + e.getMessage());
        }
        return 0;
    }

    @Override
    public List<Issue> findByStatus(IssueStatus status) {
        return findByField("status", status.name());
    }

    @Override
    public List<Issue> findByPriority(Priority priority) {
        return findByField("priority", priority.name());
    }

    @Override
    public List<Issue> findByProject(String projectName) {
        return findByField("project_name", projectName);
    }

    @Override
    public List<Issue> findByAssignee(String username) {
        String sql = "SELECT i.* FROM issues i JOIN users u ON i.assignee_id = u.id WHERE u.username = ?";
        return findByJoin(sql, username);
    }

    @Override
    public List<Issue> findByReporter(String username) {
        String sql = "SELECT i.* FROM issues i JOIN users u ON i.reporter_id = u.id WHERE u.username = ?";
        return findByJoin(sql, username);
    }

    @Override
    public List<Issue> search(String keyword) {
        String sql = "SELECT * FROM issues WHERE title LIKE ? OR description LIKE ? OR project_name LIKE ?";
        List<Issue> issues = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            String kw = "%" + keyword + "%";
            ps.setString(1, kw);
            ps.setString(2, kw);
            ps.setString(3, kw);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) issues.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("search issues error: " + e.getMessage());
        }
        return issues;
    }

    private List<Issue> findByField(String field, String value) {
        String sql = "SELECT * FROM issues WHERE " + field + " = ?";
        List<Issue> issues = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, value);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) issues.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByField error: " + e.getMessage());
        }
        return issues;
    }

    private List<Issue> findByJoin(String sql, String value) {
        List<Issue> issues = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, value);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) issues.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByJoin error: " + e.getMessage());
        }
        return issues;
    }

    private Issue mapRow(ResultSet rs) throws SQLException {
        Issue issue = new Issue();
        issue.setId(rs.getInt("id"));
        issue.setTitle(rs.getString("title"));
        issue.setDescription(rs.getString("description"));
        issue.setStatus(IssueStatus.valueOf(rs.getString("status")));
        issue.setPriority(Priority.valueOf(rs.getString("priority")));
        issue.setProjectName(rs.getString("project_name"));
        issue.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        issue.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());

        // Load reporter
        int reporterId = rs.getInt("reporter_id");
        if (!rs.wasNull()) {
            userRepo.findById(reporterId).ifPresent(issue::setReporter);
        }

        // Load assignee
        int assigneeId = rs.getInt("assignee_id");
        if (!rs.wasNull()) {
            userRepo.findById(assigneeId).ifPresent(issue::setAssignee);
        }

        return issue;
    }
}
