package server.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents an authenticated session (in-memory only, not persisted).
 */
public class Session {
    private final String token;
    private final User user;
    private final LocalDateTime createdAt;
    private LocalDateTime lastActivity;

    public Session(User user) {
        this.token = UUID.randomUUID().toString();
        this.user = user;
        this.createdAt = LocalDateTime.now();
        this.lastActivity = LocalDateTime.now();
    }

    public void updateActivity() {
        this.lastActivity = LocalDateTime.now();
    }

    public boolean isExpired() {
        return lastActivity.plusMinutes(60).isBefore(LocalDateTime.now());
    }

    public String getToken() { return token; }
    public User getUser() { return user; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastActivity() { return lastActivity; }
}
