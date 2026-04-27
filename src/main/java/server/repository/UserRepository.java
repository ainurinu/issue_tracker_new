package server.repository;

import server.model.User;
import common.enums.Role;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends Repository<User, Integer> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    List<User> findByRole(Role role);
    boolean usernameExists(String username);
}
