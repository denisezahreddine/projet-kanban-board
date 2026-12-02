package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.Commentaire;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.CommentaireService;
import fr.codingfactory.kanban.service.ProjetService;
import fr.codingfactory.kanban.service.Statistiques;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.TriTache;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * Les étapes qui modifient la base ne sont jouées que sur une base vide :
 * aux lancements suivants, on retrouve les données enregistrées.
 * MenuConsole prend ensuite la main.
 */
@Component
@Order(1)
public class DemoKanban implements CommandLineRunner {

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ProjetService projetService;
    private final CommentaireService commentaireService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      ProjetService projetService, CommentaireService commentaireService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.projetService = projetService;
        this.commentaireService = commentaireService;
    }

    @Override
    public void run(String... args) {
        // US-1 : les données survivent à l'arrêt
        System.out.println();
        System.out.println("=== Au démarrage : " + tacheService.compter() + " tâche(s) enregistrée(s) ===");

        if (utilisateurService.compter() == 0) {
            creerDonneesDeDemo();
            montrerSuppressions();
            montrerLimiteEnCours();
        }

        montrerTaches();
        montrerRefus();
        montrerPages();
        montrerRecherches();
        montrerProjets();
        montrerCommentaires();
        montrerHistorique();
        montrerStatistiques();
        System.out.println();
    }

    /** US-2, US-3, US-5, US-6 : créer, modifier, assigner, faire avancer, ranger, commenter. */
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
                Priorite.BASSE, j.minusDays(1));
        tacheService.assigner(t1.getId(), alice.getId());
        tacheService.assigner(t2.getId(), bob.getId());
        tacheService.changerStatut(t2.getId(), Statut.EN_COURS);

        Projet projet = projetService.creer("KanbanBoard");
        projetService.ajouterTache(projet.getId(), t1.getId());
        projetService.ajouterTache(projet.getId(), t2.getId());

        commentaireService.commenter(t2.getId(), alice.getId(), "Pense à vérifier la console H2.");
        commentaireService.commenter(t2.getId(), bob.getId(), "C'est fait, les tables sont là.");
    }

    /** US-2, US-5, US-6, US-8 : supprimer une tâche commentée et son historique, puis un projet avec ses tâches. */
    private void montrerSuppressions() {
        titre("Suppressions");
        Tache aSupprimer = tacheService.creer("Tâche à supprimer", null, Priorite.BASSE, null);
        Long auteurId = utilisateurService.lister().get(0).getId();
        commentaireService.commenter(aSupprimer.getId(), auteurId, "Commentaire à supprimer");
        tacheService.changerStatut(aSupprimer.getId(), Statut.EN_COURS);
        Projet jetable = projetService.creer("Projet jetable");
        Tache duProjet = tacheService.creer("Tâche du projet jetable", null, Priorite.BASSE, null, "test");
        projetService.ajouterTache(jetable.getId(), duProjet.getId());

        afficherTotaux("Avant                         ");
        tacheService.supprimer(aSupprimer.getId());
        afficherTotaux("Après suppression d'une tâche ");
        projetService.supprimer(jetable.getId());
        afficherTotaux("Après suppression d'un projet ");
    }

    private void afficherTotaux(String moment) {
        System.out.println(moment + " : " + tacheService.compter() + " tâche(s), "
                + commentaireService.compter() + " commentaire(s)");
    }

    /** US-10 : une tâche de trop en cours est refusée (les tâches d'essai sont ensuite supprimées). */
    private void montrerLimiteEnCours() {
        titre("Limite de tâches en cours par personne : " + tacheService.getLimiteEnCours());
        Utilisateur personne = utilisateurService.lister().get(0);
        for (int i = 1; i <= tacheService.getLimiteEnCours() + 1; i++) {
            Tache essai = tacheService.creer("Essai " + i, null, Priorite.BASSE, null);
            tacheService.assigner(essai.getId(), personne.getId());
            tenter(() -> System.out.println("Accepté : "
                    + tacheService.changerStatut(essai.getId(), Statut.EN_COURS)));
        }
        tacheService.rechercher(null, null, personne.getId(), "Essai", null)
                .forEach(t -> tacheService.supprimer(t.getId()));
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

    /** US-11 : tri et pagination faits par la base. */
    private void montrerPages() {
        for (TriTache tri : TriTache.values()) {
            Page<Tache> page = tacheService.lister(1, 2, tri);
            afficher("Tri " + tri + ", page 1/" + page.getTotalPages(), page.getContent());
        }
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

    /** US-6 : les commentaires de chaque tâche commentée. */
    private void montrerCommentaires() {
        for (Tache tache : tacheService.lister()) {
            List<Commentaire> commentaires = commentaireService.deLaTache(tache.getId());
            if (!commentaires.isEmpty()) {
                afficher("Commentaires de " + tache, commentaires);
            }
        }
    }

    /** US-8 : l'historique de chaque tâche qui a changé de statut. */
    private void montrerHistorique() {
        for (Tache tache : tacheService.lister()) {
            List<ChangementStatut> historique = tacheService.historique(tache.getId());
            if (!historique.isEmpty()) {
                afficher("Historique de " + tache, historique);
            }
        }
    }

    private void montrerStatistiques() {
        titre("Statistiques");
        Statistiques stats = tacheService.statistiques();
        System.out.println("Par statut      : " + stats.nombreParStatutComplet());
        System.out.println("Avancement      : " + Math.round(stats.tauxAvancement()) + " %");
        System.out.println(stats.resumeParUtilisateur());

        // US-9 : calculées par la base
        afficher("Charge par personne (JPQL)", tacheService.chargeParPersonne());
        afficher("Tâches en retard (JPQL)", tacheService.enRetard());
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
