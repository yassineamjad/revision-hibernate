package ma.projet.classes;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import ma.projet.dao.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class ProjectQueries {
    @Entity(name="EmployeProjet")
    public static class Employe {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        String nom;
        protected Employe() {}
        Employe(String nom) { this.nom=nom; }
    }

    @Entity(name="Projet")
    public static class Projet {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        String nom;
        LocalDate debut;
        @ManyToOne Employe responsable;
        protected Projet() {}
        Projet(String nom,LocalDate debut,Employe responsable){this.nom=nom; this.debut=debut; this.responsable=responsable;}
    }

    @Entity(name="Tache")
    @NamedQuery(name="Tache.coutSuperieur",query="from Tache t where t.prix > :prix order by t.nom")
    public static class Tache {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        String nom;
        BigDecimal prix;
        @ManyToOne Projet projet;
        protected Tache() {}
        Tache(String nom,BigDecimal prix,Projet projet){this.nom=nom; this.prix=prix; this.projet=projet;}
    }

    @Entity(name="EmployeTache")
    public static class EmployeTache {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        @ManyToOne Employe employe;
        @ManyToOne Tache tache;
        LocalDate debutReel;
        LocalDate finReelle;
        protected EmployeTache(){}
        EmployeTache(Employe e,Tache t,LocalDate dureeDebut,LocalDate dureeFin){
            employe=e;tache=t;debutReel=dureeDebut;finReelle=dureeFin;
        }
    }

    public record Terminee(String nom,LocalDate debut,LocalDate fin) {}
    private final EntityManager em;
    ProjectQueries(EntityManager em){this.em=em;}

    @Transactional
    public List<Long> seedSample() {
        var manager=new CrudService<>(em,Employe.class).create(new Employe("Youssef"));
        var project=new CrudService<>(em,Projet.class).create(new Projet("Gestion de stock",LocalDate.of(2025,1,14),manager));
        var tasks=new CrudService<>(em,Tache.class);
        var analysis=tasks.create(new Tache("Analyse",new BigDecimal("1250"),project));
        tasks.create(new Tache("Déploiement",new BigDecimal("750"),project));
        new CrudService<>(em,EmployeTache.class).create(new EmployeTache(manager,analysis,LocalDate.of(2025,2,10),LocalDate.of(2025,2,20)));
        return List.of(manager.id,project.id);
    }

    public List<String> byWorker(long id) {
        return em.createQuery("select r.tache.nom from EmployeTache r where r.employe.id=:id and r.finReelle is not null order by r.tache.nom",String.class)
                .setParameter("id",id).getResultList();
    }

    public List<String> managedBy(long id) {
        return em.createQuery("select p.nom from Projet p where p.responsable.id=:id order by p.nom",String.class)
                .setParameter("id",id).getResultList();
    }

    public List<String> planned(long id) {
        return em.createQuery("select t.nom from Tache t where t.projet.id=:id order by t.nom",String.class)
                .setParameter("id",id).getResultList();
    }

    public List<Terminee> completed(long id) {
        return em.createQuery("from EmployeTache e join fetch e.tache t where t.projet.id=:id and e.finReelle is not null order by e.debutReel",EmployeTache.class)
                .setParameter("id",id).getResultList().stream().map(this::view).toList();
    }

    public List<String> above(BigDecimal amount) {
        return em.createNamedQuery("Tache.coutSuperieur",Tache.class).setParameter("prix",amount).getResultList()
                .stream().map(t->t.nom).toList();
    }

    public List<Terminee> completedBetween(LocalDate from,LocalDate to) {
        return em.createQuery("from EmployeTache e join fetch e.tache where e.debutReel>=:from and e.finReelle<=:to order by e.debutReel",EmployeTache.class)
                .setParameter("from",from).setParameter("to",to).getResultList().stream().map(this::view).toList();
    }

    private Terminee view(EmployeTache rep){return new Terminee(rep.tache.nom,rep.debutReel,rep.finReelle);}
}
