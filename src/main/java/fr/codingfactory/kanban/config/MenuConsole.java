package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.TriTache;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * Menu console (US-7), affiché après la démonstration.
 * Il ne fait que lire et afficher : les règles métier restent dans les services et les entités.
 */
@Component
@Order(2)
public class MenuConsole implements CommandLineRunner {

    private static final int TAILLE_PAGE = 5;

    private final TacheService tacheService;
    private final ApplicationContext contexte;
    private final Scanner scanner = new Scanner(System.in);

    public MenuConsole(TacheService tacheService, ApplicationContext contexte) {
        this.tacheService = tacheService;
        this.contexte = contexte;
    }

    /** Sans entrée clavier, le menu s'arrête mais l'application (console H2) reste disponible. */
    @Override
    public void run(String... args) {
        afficherMenu();
        while (scanner.hasNextLine()) {
            String choix = scanner.nextLine().trim();
            if (choix.equals("0")) {
                System.exit(SpringApplication.exit(contexte));
            }
            executer(choix);
            afficherMenu();
        }
    }

    private void afficherMenu() {
        System.out.println("""

                ===== KanbanBoard =====
                1. Lister les tâches
                2. Créer une tâche
                3. Faire avancer une tâche
                4. Rechercher des tâches
                5. Parcourir les tâches par page
                0. Quitter""");
        System.out.print("Votre choix : ");
    }

    private void executer(String choix) {
        try {
            switch (choix) {
                case "1" -> afficher(tacheService.lister());
                case "2" -> creer();
                case "3" -> faireAvancer();
                case "4" -> rechercher();
                case "5" -> parcourir();
                default -> System.out.println("Choix inconnu : " + choix);
            }
        } catch (KanbanException | IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void creer() {
        String titre = lire("Titre");
        String description = lire("Description (facultative)");
        Priorite priorite = lireValeur("Priorité", Priorite.values());
        LocalDate echeance = lireDate("Échéance AAAA-MM-JJ (facultative)");
        System.out.println("Créée : " + tacheService.creer(titre, description, priorite, echeance));
    }

    private void faireAvancer() {
        Long id = lireNombre("Numéro de la tâche");
        Statut statut = lireValeur("Nouveau statut", Statut.values());
        System.out.println("Modifiée : " + tacheService.changerStatut(id, statut));
    }

    private void rechercher() {
        System.out.println("Laissez vide pour ignorer un critère.");
        Statut statut = lireValeur("Statut", Statut.values());
        Priorite priorite = lireValeur("Priorité", Priorite.values());
        Long assigneId = lireNombreFacultatif("Numéro de la personne assignée");
        String mot = lire("Mot du titre");
        String etiquette = lire("Étiquette");
        afficher(tacheService.rechercher(statut, priorite, assigneId, mot, etiquette));
    }

    private void parcourir() {
        TriTache tri = lireValeur("Tri (TITRE par défaut)", TriTache.values());
        int numero = lireNombre("Numéro de page").intValue();
        Page<Tache> page = tacheService.lister(numero, TAILLE_PAGE,
                tri == null ? TriTache.TITRE : tri);
        System.out.println("Page " + numero + "/" + page.getTotalPages());
        afficher(page.getContent());
    }

    private void afficher(List<Tache> taches) {
        if (taches.isEmpty()) {
            System.out.println("Aucune tâche");
        }
        taches.forEach(System.out::println);
    }

    private String lire(String question) {
        System.out.print(question + " : ");
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    private Long lireNombre(String question) {
        Long nombre = lireNombreFacultatif(question);
        if (nombre == null) {
            throw new IllegalArgumentException("Un nombre est attendu");
        }
        return nombre;
    }

    private Long lireNombreFacultatif(String question) {
        String saisie = lire(question);
        try {
            return saisie.isEmpty() ? null : Long.valueOf(saisie);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nombre invalide : " + saisie);
        }
    }

    private LocalDate lireDate(String question) {
        String saisie = lire(question);
        try {
            return saisie.isEmpty() ? null : LocalDate.parse(saisie);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date invalide : " + saisie);
        }
    }

    /** Lit une valeur d'enum sans tenir compte de la casse ; null si la saisie est vide. */
    private <E extends Enum<E>> E lireValeur(String question, E[] valeurs) {
        String saisie = lire(question + " " + Arrays.toString(valeurs));
        if (saisie.isEmpty()) {
            return null;
        }
        return Arrays.stream(valeurs)
                .filter(v -> v.name().equalsIgnoreCase(saisie))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Valeur inconnue : " + saisie));
    }
}
