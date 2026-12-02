package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.ProjetService;
import fr.codingfactory.kanban.service.Statistiques;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * Les étapes qui modifient la base ne sont jouées que sur une base vide :
 * aux lancements suivants, on retrouve les données enregistrées.
 */
@Component
public class DemoKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ProjetService projetService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      ProjetService projetService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.projetService = projetService;
    }

    @Override
    public void run(String... args) {
        // US-1 : les données survivent à l'arrêt
        System.out.println();
        System.out.println("=== Au démarrage : " + tacheService.compter() + " tâche(s) enregistrée(s) ===");

        if (utilisateurService.compter() == 0) {
            creerDonneesDeDemo();
            montrerSuppressions();
        }

        montrerTaches();
        montrerRefus();
        montrerRecherches();
        montrerProjets();
        montrerStatistiques();
        System.out.println();
    }

    /** US-2, US-3, US-5 : créer, modifier, assigner, faire avancer, ranger dans un projet. */
    private void creerDonneesDeDemo() {
        System.out.println("Base vide : création des données de démonstration");
        Utilisateur alice = utilisateurService.creer("Alice", "alice@kanban.fr");
        Utilisateur bob = utilisateurService.creer("Bob", "bob@kanban.fr");

        LocalDate j = LocalDate.now();
        Tache t1 = tacheService.creer("Maquetter l'écran d'accueil", "Figma",
                Priorite.HAUTE, j.plusDays(2), "ux");
        Tache t2 = tacheService.creer("Créer la base de données", null,
                Priorite.CRITIQUE, j.plusDays(1), "back", "jpa");
        Tache t3 = tacheService.creer("Écrire la doc", null, Priorite.MOYENNE, null, "doc");

        tacheService.modifier(t3.getId(), "Écrire le README", "Lancement et schéma des tables",
                Priorite.BASSE, null);
        tacheService.assigner(t1.getId(), alice.getId());
        tacheService.assigner(t2.getId(), bob.getId());
        tacheService.changerStatut(t2.getId(), Statut.EN_COURS);

        Projet projet = projetService.creer("KanbanBoard");
        projetService.ajouterTache(projet.getId(), t1.getId());
        projetService.ajouterTache(projet.getId(), t2.getId());
    }

    /** US-2 et US-5 : supprimer une tâche, puis un projet avec ses tâches. */
    private void montrerSuppressions() {
        titre("Suppressions");
        Tache aSupprimer = tacheService.creer("Tâche à supprimer", null, Priorite.BASSE, null);
        Projet jetable = projetService.creer("Projet jetable");
        Tache duProjet = tacheService.creer("Tâche du projet jetable", null, Priorite.BASSE, null, "test");
        projetService.ajouterTache(jetable.getId(), duProjet.getId());

        System.out.println("Avant                           : " + tacheService.compter() + " tâche(s)");
        tacheService.supprimer(aSupprimer.getId());
        System.out.println("Après suppression d'une tâche   : " + tacheService.compter() + " tâche(s)");
        projetService.supprimer(jetable.getId());
        System.out.println("Après suppression d'un projet   : " + tacheService.compter() + " tâche(s)");
    }

    private void montrerTaches() {
        afficher("Utilisateurs", utilisateurService.lister());
        afficher("Toutes les tâches", tacheService.lister());
        for (Statut statut : Statut.values()) {
            afficher("Colonne " + statut.getLibelle() + " (" + tacheService.compter(statut) + ")",
                    tacheService.parStatut(statut));
        }
    }

    /** Les règles métier refusent ces opérations, la base n'est pas modifiée. */
    private void montrerRefus() {
        Long inconnu = -1L;
        titre("Refus métier");
        tacheService.parStatut(Statut.A_FAIRE).stream().findFirst()
                .ifPresent(t -> tenter(() -> tacheService.changerStatut(t.getId(), Statut.TERMINEE)));
        tenter(() -> tacheService.supprimer(inconnu));
        tenter(() -> tacheService.assigneesA(inconnu));
        tenter(() -> projetService.taches(inconnu));
        tenter(() -> utilisateurService.creer("Alice bis", "ALICE@kanban.fr"));
        tenter(() -> utilisateurService.creer("", "sans.nom@kanban.fr"));
        tenter(() -> utilisateurService.creer("Charlie", "email-invalide"));
    }

    /** US-4 : requêtes dérivées et recherche multicritère en JPQL. */
    private void montrerRecherches() {
        afficher("Titre contenant « ÉCRAN »", tacheService.parTitre("ÉCRAN"));
        afficher("Recherche : priorité CRITIQUE et mot « BASE »",
                tacheService.rechercher(null, Priorite.CRITIQUE, null, "BASE", null));
        afficher("Recherche : étiquette « UX »",
                tacheService.rechercher(null, null, null, null, "UX"));
        afficher("Recherche : sans critère",
                tacheService.rechercher(null, null, null, "", ""));

        Utilisateur premier = utilisateurService.lister().get(0);
        afficher("Recherche : A_FAIRE et assignée à " + premier.getNom(),
                tacheService.rechercher(Statut.A_FAIRE, null, premier.getId(), null, null));
        afficher("Tâches assignées à " + premier.getNom() + " (utilisateur " + premier.getId() + ")",
                tacheService.assigneesA(premier.getId()));
    }

    /** US-5 : les tâches de chaque projet. */
    private void montrerProjets() {
        for (Projet projet : projetService.lister()) {
            afficher(projet.toString(), projetService.taches(projet.getId()));
        }
    }

    private void montrerStatistiques() {
        titre("Statistiques");
        Statistiques stats = tacheService.statistiques();
        System.out.println("Par statut      : " + stats.nombreParStatutComplet());
        System.out.println("Avancement      : " + Math.round(stats.tauxAvancement()) + " %");
        System.out.println(stats.resumeParUtilisateur());
    }

    private static void titre(String texte) {
        System.out.println("\n--- " + texte + " ---");
    }

    private static void afficher(String titre, List<?> elements) {
        titre(titre);
        elements.forEach(System.out::println);
    }

    private static void tenter(Runnable action) {
        try {
            action.run();
        } catch (KanbanException | IllegalArgumentException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }
}
