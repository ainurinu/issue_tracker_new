package server.repository.impl;

import server.model.User;
import server.repository.UserRepository;
import common.enums.Role;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class FileUserRepository extends AbstractFileRepository<User>
        implements UserRepository {

    public FileUserRepository(String dataDir) {
        super(dataDir + "/users.ser");
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return store.values().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return store.values().stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }

    @Override
    public List<User> findByRole(Role role) {
        return store.values().stream()
                .filter(u -> u.getRole() == role)
                .collect(Collectors.toList());
    }

    @Override
    public boolean usernameExists(String username) {
        return store.values().stream()
                .anyMatch(u -> u.getUsername().equalsIgnoreCase(username));
    }
}
