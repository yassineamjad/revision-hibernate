package ma.projet.beans;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import ma.projet.dao.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class CivilQueries {
    @Entity(name="Homme")
    public static class Homme {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        String nom;
        protected Homme(){}
        Homme(String nom){this.nom=nom;}
    }

    @Entity(name="Femme")
    @NamedQuery(name="Femme.plusieursMariages",query="select f.nom from Mariage m join m.femme f group by f.id,f.nom having count(m)>=2 order by f.nom")
    public static class Femme {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        String nom;
        LocalDate naissance;
        protected Femme(){}
        Femme(String nom,LocalDate naissance){this.nom=nom;this.naissance=naissance;}
    }

    @Entity(name="Mariage")
    @Table(name="mariages")
    @NamedNativeQuery(name="Mariage.enfantsPourFemme",query="""
            select coalesce(sum(enfants),0) from mariages
            where femme_id=:femme and debut between :du and :au
            """)
    public static class Mariage {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        @ManyToOne @JoinColumn(name="homme_id") Homme homme;
        @ManyToOne @JoinColumn(name="femme_id") Femme femme;
        LocalDate debut;
        LocalDate fin;
        int enfants;
        protected Mariage(){}
        Mariage(Homme homme,Femme femme,LocalDate debut,LocalDate fin,int enfants) {
            this.homme=homme;this.femme=femme;this.debut=debut;this.fin=fin;this.enfants=enfants;
        }
    }

    public record Lien(String femme,LocalDate debut,LocalDate fin,int enfants) {}
    private final EntityManager em;
    CivilQueries(EntityManager em){this.em=em;}

    @Transactional
    public List<Long> seedSample() {
        var femmes=new CrudService<>(em,Femme.class);
        var hommes=new CrudService<>(em,Homme.class);
        var mariages=new CrudService<>(em,Mariage.class);
        var groupeF=new ArrayList<Femme>();
        var groupeH=new ArrayList<Homme>();
        var names=List.of("Karima","Salima","Amal","Wafa","Hind","Leïla","Inès","Sara","Imane","Rania");
        for(int i=0;i<10;i++) groupeF.add(femmes.create(new Femme(names.get(i),LocalDate.of(1960+i,1,1))));
        for(String nom:List.of("Said","Karim","Youssef","Amine","Adil")) groupeH.add(hommes.create(new Homme(nom)));
        var said=groupeH.getFirst();
        mariages.create(new Mariage(said,groupeF.get(0),LocalDate.of(1989,9,3),LocalDate.of(1990,9,3),0));
        mariages.create(new Mariage(said,groupeF.get(1),LocalDate.of(1990,9,3),null,4));
        mariages.create(new Mariage(said,groupeF.get(2),LocalDate.of(1995,9,3),null,2));
        mariages.create(new Mariage(said,groupeF.get(3),LocalDate.of(2000,11,4),null,3));
        mariages.create(new Mariage(groupeH.get(1),groupeF.get(0),LocalDate.of(1997,2,1),null,1));
        return List.of(said.id,groupeF.get(1).id);
    }

    public List<String> femmes() {
        return em.createQuery("select f.nom from Femme f order by f.nom",String.class).getResultList();
    }

    public String doyenne() {
        return em.createQuery("select f.nom from Femme f order by f.naissance,f.id",String.class).setMaxResults(1)
                .getResultList().stream().findFirst().orElse("");
    }

    public List<String> wives(long id,LocalDate from,LocalDate to) {
        return em.createQuery("""
                select distinct f.nom from Mariage m join m.femme f where m.homme.id=:id
                and m.debut<=:au and (m.fin is null or m.fin>=:du) order by f.nom
                """,String.class).setParameter("id",id).setParameter("du",from).setParameter("au",to).getResultList();
    }

    public long children(long id,LocalDate from,LocalDate to) {
        return ((Number)em.createNamedQuery("Mariage.enfantsPourFemme").setParameter("femme",id)
                .setParameter("du",from).setParameter("au",to).getSingleResult()).longValue();
    }

    public List<String> marriedTwice() {
        return em.createNamedQuery("Femme.plusieursMariages",String.class).getResultList();
    }

    public int countFourWives(LocalDate from,LocalDate to) {
        var cb=em.getCriteriaBuilder();
        var criteria=cb.createQuery(Long.class);
        var marriage=criteria.from(Mariage.class);
        var id=marriage.get("homme").<Long>get("id");
        criteria.select(id).where(cb.between(marriage.<LocalDate>get("debut"),from,to))
                .groupBy(id).having(cb.equal(cb.countDistinct(marriage.get("femme").get("id")),4L));
        return em.createQuery(criteria).getResultList().size();
    }

    public List<Lien> details(long id) {
        return em.createQuery("from Mariage m join fetch m.femme where m.homme.id=:id order by m.debut",Mariage.class)
                .setParameter("id",id).getResultList().stream().map(m->new Lien(m.femme.nom,m.debut,m.fin,m.enfants)).toList();
    }
}
