package server.service.impl;

import server.model.*;
import server.repository.UserRepository;
import server.service.AuthService;
import server.service.ServiceException;
import server.util.AppLogger;
import server.util.PasswordUtil;
import common.enums.Role;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Auth service with in-memory session store (HashMap) + thread-safe access.
 * Demonstrates: ConcurrentHashMap, role-based user factory, session management.
 */
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    // In-memory session store: token -> Session (Collections: HashMap)
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
        createDefaultAdminIfNeeded();
    }

    private void createDefaultAdminIfNeeded() {
        if (userRepository.count() == 0) {
            try {
                register("admin", "admin123", "admin@issuetracker.com", "System Admin", Role.ADMIN);
                AppLogger.info("Default admin created: admin/admin123");
            } catch (ServiceException e) {
                AppLogger.error("Could not create default admin: " + e.getMessage());
            }
        }
    }

    @Override
    public Session login(String username, String password) throws ServiceException {
        if (username == null || username.isBlank()) throw new ServiceException("Username required");
        if (password == null || password.isBlank()) throw new ServiceException("Password required");

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ServiceException("Invalid username or password"));

        if (!user.isActive()) throw new ServiceException("Account is disabled");

        if (!PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new ServiceException("Invalid username or password");
        }

        // Remove existing session for this user
        sessions.entrySet().removeIf(e -> e.getValue().getUser().getUsername().equals(username));

        Session session = new Session(user);
        sessions.put(session.getToken(), session);
        AppLogger.info("User logged in: " + username + " | token: " + session.getToken().substring(0, 8) + "...");
        return session;
    }

    @Override
    public User register(String username, String password, String email,
                         String fullName, Role role) throws ServiceException {
        // Validation
        if (username == null || username.isBlank()) throw new ServiceException("Username required");
        if (username.length() < 3) throw new ServiceException("Username must be at least 3 characters");
        if (password == null || password.length() < 6) throw new ServiceException("Password must be at least 6 characters");
        if (email == null || !email.contains("@")) throw new ServiceException("Invalid email");

        if (userRepository.usernameExists(username)) {
            throw new ServiceException("Username '" + username + "' is already taken");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ServiceException("Email already registered");
        }

        String hash = PasswordUtil.hash(password);
        User user = createUserByRole(0, username, hash, email, fullName, role);
        userRepository.save(user);
        AppLogger.info("Registered new user: " + username + " [" + role + "]");
        return user;
    }

    /** Factory method — polymorphic user creation based on role */
    private User createUserByRole(int id, String username, String hash,
                                  String email, String fullName, Role role) {
        switch (role) {
            case ADMIN:     return new Admin(id, username, hash, email, fullName);
            case DEVELOPER: return new Developer(id, username, hash, email, fullName);
            case TESTER:    return new Tester(id, username, hash, email, fullName);
            default: throw new IllegalArgumentException("Unknown role: " + role);
        }
    }

    @Override
    public void logout(String sessionToken) {
        Session removed = sessions.remove(sessionToken);
        if (removed != null) {
            AppLogger.info("User logged out: " + removed.getUser().getUsername());
        }
    }

    @Override
    public Optional<Session> getSession(String token) {
        Session session = sessions.get(token);
        if (session != null && !session.isExpired()) {
            session.updateActivity();
            return Optional.of(session);
        }
        if (session != null) {
            sessions.remove(token); // cleanup expired
        }
        return Optional.empty();
    }

    @Override
    public User validateSession(String token) throws ServiceException {
        return getSession(token)
                .map(Session::getUser)
                .orElseThrow(() -> new ServiceException("Session expired or invalid. Please log in again."));
    }
}
