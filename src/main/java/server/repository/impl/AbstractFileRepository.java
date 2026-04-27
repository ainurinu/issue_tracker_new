package server.repository.impl;

import server.model.BaseEntity;
import server.repository.Repository;
import server.util.AppLogger;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Abstract base for file-persisted repositories.
 * Uses Java Serialization (.ser files) + ConcurrentHashMap for thread safety.
 * Demonstrates: generics, file I/O, serialization, thread-safe collections.
 */
public abstract class AbstractFileRepository<T extends BaseEntity>
        implements Repository<T, Integer> {

    protected final Map<Integer, T> store = new ConcurrentHashMap<>();
    protected final AtomicInteger idSequence = new AtomicInteger(1);
    protected final String filePath;

    protected AbstractFileRepository(String filePath) {
        this.filePath = filePath;
        load();
    }

    @Override
    public synchronized T save(T entity) {
        if (entity.getId() == 0) {
            entity.setId(idSequence.getAndIncrement());
        } else {
            // update sequence if needed
            if (entity.getId() >= idSequence.get()) {
                idSequence.set(entity.getId() + 1);
            }
        }
        entity.touch();
        store.put(entity.getId(), entity);
        persist();
        return entity;
    }

    @Override
    public Optional<T> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized void delete(Integer id) {
        store.remove(id);
        persist();
    }

    @Override
    public boolean exists(Integer id) {
        return store.containsKey(id);
    }

    @Override
    public int count() {
        return store.size();
    }

    @SuppressWarnings("unchecked")
    protected void load() {
        File file = new File(filePath);
        if (!file.exists()) return;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Map<Integer, T> loaded = (Map<Integer, T>) ois.readObject();
            store.putAll(loaded);
            int maxId = store.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
            idSequence.set(maxId + 1);
            AppLogger.info("Loaded " + store.size() + " records from " + filePath);
        } catch (Exception e) {
            AppLogger.warn("Could not load data from " + filePath + ": " + e.getMessage());
        }
    }

    protected synchronized void persist() {
        File file = new File(filePath);
        file.getParentFile().mkdirs();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(new HashMap<>(store));
        } catch (IOException e) {
            AppLogger.error("Failed to persist data to " + filePath + ": " + e.getMessage());
        }
    }
}
