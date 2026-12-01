package rpg.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Implementasi {@link Repository} berbasis memori menggunakan {@link LinkedHashMap}
 * agar urutan penyisipan tetap terjaga dan pencarian berdasarkan kunci berjalan O(1).
 *
 * @param <T>  tipe entitas
 * @param <ID> tipe kunci entitas
 */
public class InMemoryRepository<T, ID> implements Repository<T, ID> {
    private final Map<ID, T> storage = new LinkedHashMap<>();
    private final Function<T, ID> idExtractor;

    public InMemoryRepository(Function<T, ID> idExtractor) {
        if (idExtractor == null) {
            throw new IllegalArgumentException("idExtractor tidak boleh null");
        }
        this.idExtractor = idExtractor;
    }

    @Override
    public void save(T entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitas tidak boleh null");
        }
        ID id = idExtractor.apply(entity);
        storage.put(id, entity);
    }

    @Override
    public Optional<T> findById(ID id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public int count() {
        return storage.size();
    }

    @Override
    public void clear() {
        storage.clear();
    }
}
