package ma.projet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import ma.projet.beans.CivilQueries;
import ma.projet.classes.Commerce;
import ma.projet.classes.ProjectQueries;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class EvaluationTest {
    @Autowired Commerce commerce;
    @Autowired ProjectQueries projects;
    @Autowired CivilQueries civil;

    @Test
    void verifiesInventoryAndCommercialRevision() {
        List<Long> ids = commerce.seedSample();
        assertEquals(List.of("ES12","ZR85"),commerce.byCategory(ids.getFirst()));
        assertEquals(List.of("ES12","ZR85"),commerce.orderedBetween(LocalDate.of(2025,1,1),LocalDate.of(2025,1,31)));
        assertEquals(7,commerce.lines(ids.get(2)).getFirst().quantite());
        assertEquals(List.of("ES12"),commerce.above(new BigDecimal("100")));
        assertEquals(0,commerce.sales(YearMonth.of(2025,1)).get("Informatique").compareTo(new BigDecimal("2240")));
        assertEquals(1,commerce.people(1,1).size());
    }

    @Test
    void verifiesProjectReports() {
        List<Long> ids=projects.seedSample();
        assertEquals(List.of("Analyse"),projects.byWorker(ids.getFirst()));
        assertEquals(List.of("Gestion de stock"),projects.managedBy(ids.getFirst()));
        assertEquals(List.of("Analyse","Déploiement"),projects.planned(ids.get(1)));
        assertEquals(LocalDate.of(2025,2,20),projects.completed(ids.get(1)).getFirst().fin());
        assertEquals(List.of("Analyse"),projects.above(new BigDecimal("1000")));
        assertEquals(1,projects.completedBetween(LocalDate.of(2025,2,1),LocalDate.of(2025,2,28)).size());
    }

    @Test
    void verifiesCivilStatusReports() {
        List<Long> ids=civil.seedSample();
        var start=LocalDate.of(1980,1,1);
        var end=LocalDate.of(2025,1,1);
        assertEquals(10,civil.femmes().size());
        assertEquals("Karima",civil.doyenne());
        assertEquals(4,civil.wives(ids.getFirst(),start,end).size());
        assertEquals(4,civil.children(ids.get(1),start,end));
        assertEquals(List.of("Karima"),civil.marriedTwice());
        assertEquals(1,civil.countFourWives(start,end));
        assertEquals(1,civil.details(ids.getFirst()).stream().filter(link->link.fin()!=null).count());
    }
}
