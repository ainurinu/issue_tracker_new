package server.repository.impl;

import server.db.DatabaseManager;
import server.model.Comment;
import server.repository.CommentRepository;
import server.util.AppLogger;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class JdbcCommentRepository implements CommentRepository {

    private final JdbcUserRepository userRepo;

    public JdbcCommentRepository(JdbcUserRepository userRepo) {
        this.userRepo = userRepo;
    }

    private Connection getConn() {
        return DatabaseManager.getInstance().getConnection();
    }

    @Override
    public Comment save(Comment comment) {
        if (comment.getId() == 0) {
            String sql = "INSERT INTO comments (issue_id, author_id, text, created_at, updated_at) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, comment.getIssueId());
                ps.setObject(2, comment.getAuthor() != null ? comment.getAuthor().getId() : null);
                ps.setString(3, comment.getText());
                ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) comment.setId(keys.getInt(1));
            } catch (SQLException e) {
                AppLogger.error("insert comment error: " + e.getMessage());
                throw new RuntimeException(e);
            }
        }
        return comment;
    }

    @Override
    public List<Comment> findByIssueId(int issueId) {
        String sql = "SELECT * FROM comments WHERE issue_id = ? ORDER BY created_at ASC";
        List<Comment> comments = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, issueId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) comments.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByIssueId comments error: " + e.getMessage());
        }
        return comments;
    }

    @Override
    public Optional<Comment> findById(Integer id) {
        String sql = "SELECT * FROM comments WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findById comment error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<Comment> findAll() {
        List<Comment> comments = new ArrayList<>();
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery("SELECT * FROM comments");
            while (rs.next()) comments.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findAll comments error: " + e.getMessage());
        }
        return comments;
    }

    @Override
    public void delete(Integer id) {
        try (PreparedStatement ps = getConn().prepareStatement("DELETE FROM comments WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("delete comment error: " + e.getMessage());
        }
    }

    @Override
    public boolean exists(Integer id) {
        try (PreparedStatement ps = getConn().prepareStatement("SELECT COUNT(*) FROM comments WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            AppLogger.error("exists comment error: " + e.getMessage());
        }
        return false;
    }

    @Override
    public int count() {
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM comments");
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            AppLogger.error("count comments error: " + e.getMessage());
        }
        return 0;
    }

    private Comment mapRow(ResultSet rs) throws SQLException {
        Comment comment = new Comment();
        comment.setId(rs.getInt("id"));
        comment.setIssueId(rs.getInt("issue_id"));
        comment.setText(rs.getString("text"));
        comment.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());

        int authorId = rs.getInt("author_id");
        if (!rs.wasNull()) {
            userRepo.findById(authorId).ifPresent(comment::setAuthor);
        }
        return comment;
    }
}
