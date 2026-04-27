package server.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD repository interface.
 * Demonstrates interface abstraction — any storage backend can implement this.
 */
public interface Repository<T, ID> {
    T save(T entity);
    Optional<T> findById(ID id);
    List<T> findAll();
    void delete(ID id);
    boolean exists(ID id);
    int count();
}
