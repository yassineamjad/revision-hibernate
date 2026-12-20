package ma.projet.dao;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import ma.projet.util.HibernateUtil;

public class CrudService<T> implements IDao<T> {
    private final EntityManager manager;
    private final Class<T> model;

    public CrudService(EntityManager manager, Class<T> model) {
        this.manager = manager;
        this.model = model;
    }

    public T create(T data) { manager.persist(data); return data; }
    public Optional<T> get(long id) { return Optional.ofNullable(manager.find(model,id)); }
    public T update(T data) { return manager.merge(data); }
    public boolean delete(long id) { var row = get(id); row.ifPresent(manager::remove); return row.isPresent(); }

    public List<T> page(int page, int size) {
        if (page < 0 || size < 1) throw new IllegalArgumentException("Pagination invalide.");
        var cb = manager.getCriteriaBuilder();
        var query = cb.createQuery(model);
        var root = query.from(model);
        query.select(root).orderBy(cb.asc(root.get("id")));
        return HibernateUtil.session(manager).createQuery(query).setFirstResult(Math.multiplyExact(page,size))
                .setMaxResults(size).getResultList();
    }
}
