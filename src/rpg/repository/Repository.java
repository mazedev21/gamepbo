package rpg.repository;

import java.util.List;
import java.util.Optional;

/**
 * Interface generik {@code Repository<T, ID>} untuk penyimpanan entitas
 * berbasis kunci unik tanpa duplikasi kelas penyimpanan (Pengujian v4).
 *
 * @param <T>  tipe entitas yang disimpan
 * @param <ID> tipe pengenal unik (kunci)
 */
public interface Repository<T, ID> {
    void save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    int count();

    void clear();
}
