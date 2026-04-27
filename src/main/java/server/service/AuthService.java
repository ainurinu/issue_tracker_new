package server.service;

import common.enums.Role;
import java.util.Optional;
import server.model.Session;
import server.model.User;

/**
 * Authentication and session management contract.
 */
public interface AuthService {
    Session login(String username, String password) throws ServiceException;
    User register(String username, String password, String email, String fullName, Role role)
            throws ServiceException;
    void logout(String sessionToken);
    Optional<Session> getSession(String token);
    User validateSession(String token) throws ServiceException;
    void changeUserRole(String targetUsername, Role newRole, User actor) throws ServiceException;
    void deleteUser(String targetUsername, User actor) throws ServiceException;
}