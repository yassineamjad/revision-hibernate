package ma.projet.classes;

import jakarta.persistence.*;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import ma.projet.dao.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class Commerce {
    @Entity(name="Categorie")
    public static class Categorie {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        @Column(nullable=false, unique=true) String nom;
        @OneToMany(mappedBy="categorie") List<Produit> produits = new ArrayList<>();
        protected Categorie() {}
        public Categorie(String nom) { this.nom=nom; }
        public Long id() { return id; }
    }

    @Entity(name="Produit")
    @NamedQuery(name="Produit.prixSuperieur",query="from Produit p where p.prix > :prix order by p.ref")
    public static class Produit {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        @Column(nullable=false,unique=true) String ref;
        @Column(nullable=false) String libelle;
        @Column(nullable=false,precision=13,scale=2) BigDecimal prix;
        @Column(nullable=false) LocalDate dateCreation;
        @ManyToOne(optional=false) Categorie categorie;
        protected Produit() {}
        public Produit(String ref,String libelle,BigDecimal prix,Categorie categorie) {
            this.ref=ref; this.libelle=libelle; this.prix=prix; this.categorie=categorie; dateCreation=LocalDate.now();
        }
        public Long id() { return id; }
    }

    @Entity(name="PersonneCommerciale") @Inheritance(strategy=InheritanceType.JOINED)
    public static abstract class User {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        @Column(nullable=false) String nom;
        protected User() {}
        protected User(String nom) { this.nom=nom; }
    }

    @Entity(name="ClientCommercial")
    public static class Client extends User {
        LocalDate dateInscription;
        protected Client() {}
        Client(String nom,LocalDate date) { super(nom); dateInscription=date; }
    }

    @Entity(name="Fournisseur")
    public static class Fournisseur extends User {
        String adresse;
        protected Fournisseur() {}
        Fournisseur(String nom,String adresse) { super(nom); this.adresse=adresse; }
    }

    @Entity(name="Commande")
    public static class Commande {
        @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
        @Column(nullable=false) LocalDate dateCommande;
        @OneToMany(mappedBy="commande",cascade=CascadeType.ALL,orphanRemoval=true)
        List<LigneCommande> lignes = new ArrayList<>();
        protected Commande() {}
        public Commande(LocalDate date) { dateCommande=date; }
        public Long id() { return id; }
    }

    @Embeddable
    public static class CommandeProduitPK implements Serializable {
        Long commandeId;
        Long produitId;
        protected CommandeProduitPK() {}
        CommandeProduitPK(Long commande,Long produit) { commandeId=commande; produitId=produit; }
        @Override public boolean equals(Object other) {
            return other instanceof CommandeProduitPK that && Objects.equals(commandeId,that.commandeId)
                    && Objects.equals(produitId,that.produitId);
        }
        @Override public int hashCode() { return Objects.hash(commandeId,produitId); }
    }

    @Entity(name="LigneCommande")
    public static class LigneCommande {
        @EmbeddedId CommandeProduitPK id;
        @MapsId("commandeId") @ManyToOne(optional=false) Commande commande;
        @MapsId("produitId") @ManyToOne(optional=false) Produit produit;
        @Column(nullable=false) int quantite;
        @Column(nullable=false,precision=13,scale=2) BigDecimal prixUnitaire;
        protected LigneCommande() {}
        LigneCommande(Commande commande,Produit produit,int quantite) {
            if (quantite < 1) throw new IllegalArgumentException("Quantité positive attendue.");
            id=new CommandeProduitPK(commande.id,produit.id);
            this.commande=commande; this.produit=produit; this.quantite=quantite; prixUnitaire=produit.prix;
        }
    }

    public record Ligne(String reference, BigDecimal prix, int quantite) {}
    private final EntityManager em;
    Commerce(EntityManager em) { this.em=em; }

    @Transactional
    public List<Long> seedSample() {
        var category = new CrudService<>(em,Categorie.class).create(new Categorie("Informatique"));
        var products = new CrudService<>(em,Produit.class);
        var laptop=products.create(new Produit("ES12","Portable",new BigDecimal("120.00"),category));
        var adapter=products.create(new Produit("ZR85","Adaptateur",new BigDecimal("100.00"),category));
        new CrudService<>(em,Client.class).create(new Client("Salma",LocalDate.of(2025,1,1)));
        new CrudService<>(em,Fournisseur.class).create(new Fournisseur("Bureau Informatique","Rabat"));
        var order=new CrudService<>(em,Commande.class).create(new Commande(LocalDate.of(2025,1,14)));
        em.persist(new LigneCommande(order,laptop,7));
        em.persist(new LigneCommande(order,adapter,14));
        return List.of(category.id,laptop.id,order.id);
    }

    public List<String> byCategory(long id) {
        return em.createQuery("select p.ref from Produit p where p.categorie.id=:id order by p.ref",String.class)
                .setParameter("id",id).getResultList();
    }

    public List<String> orderedBetween(LocalDate from,LocalDate to) {
        return em.createQuery("""
                select distinct l.produit.ref from LigneCommande l
                where l.commande.dateCommande between :from and :to order by l.produit.ref
                """,String.class).setParameter("from",from).setParameter("to",to).getResultList();
    }

    public List<Ligne> lines(long order) {
        return em.createQuery("""
                select l from LigneCommande l join fetch l.produit p
                where l.commande.id=:id order by p.ref
                """,LigneCommande.class).setParameter("id",order).getResultList().stream()
                .map(l -> new Ligne(l.produit.ref,l.prixUnitaire,l.quantite)).toList();
    }

    public List<String> above(BigDecimal threshold) {
        return em.createNamedQuery("Produit.prixSuperieur",Produit.class).setParameter("prix",threshold)
                .getResultList().stream().map(row->row.ref).toList();
    }

    public Map<String,BigDecimal> sales(YearMonth month) {
        var cb=em.getCriteriaBuilder();
        var query=cb.createTupleQuery();
        var line=query.from(LigneCommande.class);
        Join<LigneCommande,Produit> product=line.join("produit");
        Join<Produit,Categorie> category=product.join("categorie");
        Join<LigneCommande,Commande> order=line.join("commande");
        Expression<BigDecimal> lineTotal=cb.prod(line.<BigDecimal>get("prixUnitaire"),cb.toBigDecimal(line.get("quantite")));
        query.multiselect(category.get("nom"),cb.sum(lineTotal))
                .where(cb.between(order.get("dateCommande"),month.atDay(1),month.atEndOfMonth()))
                .groupBy(category.get("nom")).orderBy(cb.asc(category.get("nom")));
        Map<String,BigDecimal> totals=new LinkedHashMap<>();
        em.createQuery(query).getResultList().forEach(row->totals.put(row.get(0,String.class),row.get(1,BigDecimal.class)));
        return totals;
    }

    public List<String> people(int page,int size) {
        return new CrudService<>(em,User.class).page(page,size).stream().map(person->person.nom).toList();
    }
}
