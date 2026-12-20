package ma.projet.util;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;

public final class HibernateUtil {
    private HibernateUtil() {}

    public static Session session(EntityManager manager) {
        return manager.unwrap(Session.class);
    }
}
