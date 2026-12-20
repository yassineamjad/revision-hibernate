package ma.projet.dao;

import java.util.List;
import java.util.Optional;

public interface IDao<T> {
    T create(T entity);
    Optional<T> get(long id);
    List<T> page(int page, int size);
    T update(T entity);
    boolean delete(long id);
}
