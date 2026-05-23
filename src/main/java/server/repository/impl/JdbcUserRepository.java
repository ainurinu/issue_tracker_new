package server.repository.impl;

import server.db.DatabaseManager;
import server.model.*;
import server.repository.UserRepository;
import server.util.AppLogger;
import common.enums.Role;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * MySQL JDBC implementation of UserRepository.
 * Replaces FileUserRepository — stores users in MySQL database.
 */
public class JdbcUserRepository implements UserRepository {

    private Connection getConn() {
        return DatabaseManager.getInstance().getConnection();
    }

    @Override
    public User save(User user) {
        if (user.getId() == 0) {
            return insert(user);
        } else {
            return update(user);
        }
    }

    private User insert(User user) {
        String sql = "INSERT INTO users (username, password_hash, email, full_name, role, active, created_at, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getFullName());
            ps.setString(5, user.getRole().name());
            ps.setBoolean(6, user.isActive());
            ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            ps.setTimestamp(8, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                user.setId(keys.getInt(1));
            }
            AppLogger.info("Inserted user: " + user.getUsername());
        } catch (SQLException e) {
            AppLogger.error("Failed to insert user: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return user;
    }

    private User update(User user) {
        String sql = "UPDATE users SET username=?, password_hash=?, email=?, full_name=?, role=?, active=?, updated_at=? WHERE id=?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getFullName());
            ps.setString(5, user.getRole().name());
            ps.setBoolean(6, user.isActive());
            ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(8, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("Failed to update user: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return user;
    }

    @Override
    public Optional<User> findById(Integer id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findById error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByUsername error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<User> findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByEmail error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public List<User> findByRole(Role role) {
        String sql = "SELECT * FROM users WHERE role = ?";
        List<User> users = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, role.name());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) users.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findByRole error: " + e.getMessage());
        }
        return users;
    }

    @Override
    public boolean usernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            AppLogger.error("usernameExists error: " + e.getMessage());
        }
        return false;
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT * FROM users";
        List<User> users = new ArrayList<>();
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) users.add(mapRow(rs));
        } catch (SQLException e) {
            AppLogger.error("findAll users error: " + e.getMessage());
        }
        return users;
    }

    @Override
    public void delete(Integer id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            AppLogger.error("delete user error: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean exists(Integer id) {
        String sql = "SELECT COUNT(*) FROM users WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            AppLogger.error("exists error: " + e.getMessage());
        }
        return false;
    }

    @Override
    public int count() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Statement st = getConn().createStatement()) {
            ResultSet rs = st.executeQuery(sql);
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            AppLogger.error("count error: " + e.getMessage());
        }
        return 0;
    }

    /** Maps a ResultSet row to a User subclass based on role */
    private User mapRow(ResultSet rs) throws SQLException {
        int id           = rs.getInt("id");
        String username  = rs.getString("username");
        String passHash  = rs.getString("password_hash");
        String email     = rs.getString("email");
        String fullName  = rs.getString("full_name");
        Role role        = Role.valueOf(rs.getString("role"));
        boolean active   = rs.getBoolean("active");
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        LocalDateTime updatedAt = rs.getTimestamp("updated_at").toLocalDateTime();

        User user;
        switch (role) {
            case ADMIN:   user = new Admin(id, username, passHash, email, fullName);   break;
            case MANAGER: user = new Manager(id, username, passHash, email, fullName); break;
            default:      user = new RegularUser(id, username, passHash, email, fullName);
        }
        user.setActive(active);
        user.setCreatedAt(createdAt);
        user.setUpdatedAt(updatedAt);
        return user;
    }
}
