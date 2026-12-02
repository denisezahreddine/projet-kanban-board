package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.ChargePersonne;
import fr.codingfactory.kanban.model.Commentaire;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** @DataJpaTest : une base H2 en mémoire, et chaque test est annulé à la fin. */
@DataJpaTest
class TacheRepositoryTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 1, 15);

    @Autowired
    private TacheRepository taches;
    @Autowired
    private ProjetRepository projets;
    @Autowired
    private CommentaireRepository commentaires;
    @Autowired
    private ChangementStatutRepository changements;
    @Autowired
    private TestEntityManager em;

    private Utilisateur alice;
    private Utilisateur bob;
    private Projet projet;
    private Tache maquette;
    private Tache base;
    private Tache readme;

    @BeforeEach
    void creerDonnees() {
        alice = em.persist(new Utilisateur("Alice", "alice@kanban.fr"));
        bob = em.persist(new Utilisateur("Bob", "bob@kanban.fr"));
        projet = em.persist(new Projet("KanbanBoard"));

        maquette = new Tache("Maquetter l'écran", "Figma", Priorite.HAUTE, JOUR.minusDays(2));
        maquette.ajouterEtiquette("ux");
        maquette.ajouterEtiquette("front");
        maquette.assigner(alice);
        maquette.setProjet(projet);

        base = new Tache("Créer la base", null, Priorite.CRITIQUE, JOUR.minusDays(5));
        base.ajouterEtiquette("back");
        base.assigner(alice);
        base.changerStatut(Statut.EN_COURS);

        // Ni assignée, ni étiquetée, ni échéance
        readme = new Tache("Écrire le README", null, Priorite.BASSE, null);

        em.persist(maquette);
        em.persist(base);
        em.persist(readme);
        viderLeCache();
    }

    /** Oblige les requêtes suivantes à relire la base. */
    private void viderLeCache() {
        em.flush();
        em.clear();
    }

    @Test
    void rechercherSansCritereRenvoieToutSansDoublon() {
        List<Tache> resultat = taches.rechercher(null, null, null, null, null);

        assertEquals(3, resultat.size());
        assertEquals(Set.of(maquette, base, readme), Set.copyOf(resultat));
    }

    @Test
    void rechercherParStatut() {
        assertEquals(List.of(base), taches.rechercher(Statut.EN_COURS, null, null, null, null));
    }

    @Test
    void rechercherParPriorite() {
        assertEquals(List.of(readme), taches.rechercher(null, Priorite.BASSE, null, null, null));
    }

    @Test
    void rechercherParPersonne() {
        assertEquals(Set.of(maquette, base),
                Set.copyOf(taches.rechercher(null, null, alice.getId(), null, null)));
        assertTrue(taches.rechercher(null, null, bob.getId(), null, null).isEmpty());
    }

    @Test
    void rechercherParMotIgnoreLaCasse() {
        assertEquals(List.of(maquette), taches.rechercher(null, null, null, "ÉCRAN", null));
    }

    @Test
    void rechercherParEtiquetteGardeToutesLesEtiquettes() {
        List<Tache> resultat = taches.rechercher(null, null, null, null, "ux");

        assertEquals(List.of(maquette), resultat);
        assertEquals(Set.of("ux", "front"), resultat.get(0).getEtiquettes());
    }

    @Test
    void rechercherCombineLesCriteres() {
        assertEquals(List.of(base),
                taches.rechercher(Statut.EN_COURS, Priorite.CRITIQUE, alice.getId(), "BASE", "back"));
        assertTrue(taches.rechercher(Statut.A_FAIRE, Priorite.CRITIQUE, null, null, null).isEmpty());
    }

    @Test
    void requetesDerivees() {
        assertEquals(List.of(base), taches.findByStatut(Statut.EN_COURS));
        assertEquals(2, taches.findByAssigneId(alice.getId()).size());
        assertEquals(List.of(readme), taches.findByTitreContainingIgnoreCase("readme"));
        assertEquals(List.of(maquette), taches.findByProjetId(projet.getId()));
        assertEquals(2, taches.countByStatut(Statut.A_FAIRE));
        assertEquals(1, taches.countByAssigneIdAndStatut(alice.getId(), Statut.EN_COURS));
    }

    @Test
    void chargeParPersonneIgnoreLesTachesTermineesEtGardeLesPersonnesLibres() {
        taches.findById(base.getId()).orElseThrow().changerStatut(Statut.TERMINEE);
        viderLeCache();

        assertEquals(List.of(new ChargePersonne("Alice", 1), new ChargePersonne("Bob", 0)),
                taches.chargeParPersonne());
    }

    @Test
    void enRetardTrieParEcheanceSansLesTachesTerminees() {
        assertEquals(List.of(base, maquette), taches.enRetard(JOUR));

        taches.findById(base.getId()).orElseThrow().changerStatut(Statut.TERMINEE);
        viderLeCache();

        assertEquals(List.of(maquette), taches.enRetard(JOUR));
    }

    @Test
    void supprimerUnProjetSupprimeSesTachesEtToutCeQuiEnDepend() {
        em.persist(new Commentaire(maquette, alice, "À relire"));
        em.persist(new ChangementStatut(maquette, Statut.A_FAIRE, Statut.EN_COURS));
        viderLeCache();

        projets.deleteById(projet.getId());
        viderLeCache();

        assertEquals(Set.of(base, readme), Set.copyOf(taches.findAll()));
        assertEquals(0, commentaires.count());
        assertEquals(0, changements.count());
    }
}
