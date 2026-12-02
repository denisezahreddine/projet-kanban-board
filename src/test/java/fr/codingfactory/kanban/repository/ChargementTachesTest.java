package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Bonus : compte les requêtes SQL envoyées pour lister les tâches. */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class ChargementTachesTest {

    private static final int NOMBRE_TACHES = 10;

    @Autowired
    private TacheRepository taches;
    @Autowired
    private TestEntityManager em;
    @Autowired
    private EntityManagerFactory emf;

    @Test
    void listerToutesLesTachesEnvoieUneSeuleRequete() {
        for (int i = 1; i <= NOMBRE_TACHES; i++) {
            Tache t = new Tache("Tâche " + i, null, Priorite.MOYENNE, null);
            t.assigner(em.persist(new Utilisateur("Personne " + i, "p" + i + "@kanban.fr")));
            t.setProjet(em.persist(new Projet("Projet " + i)));
            t.ajouterEtiquette("a");
            t.ajouterEtiquette("b");
            em.persist(t);
        }
        em.flush();
        em.clear();
        Statistics statistiques = emf.unwrap(SessionFactory.class).getStatistics();
        statistiques.clear();

        List<Tache> resultat = taches.findAll();

        assertEquals(NOMBRE_TACHES, resultat.size());
        assertEquals(2, resultat.get(0).getEtiquettes().size());
        assertEquals(1, statistiques.getPrepareStatementCount());
    }
}
