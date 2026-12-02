package fr.codingfactory.kanban.model;

import fr.codingfactory.kanban.exception.TransitionInvalideException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Une tâche du Kanban. Elle est mutable (statut, assignation, priorité) :
 * ce ne peut donc pas être un record.
 */
@Entity
public class Tache implements Comparable<Tache> {

    private static final int TITRE_MAX = 100;
    private static final int DESCRIPTION_MAX = 1000;

    /**
     * Ordre naturel : priorité décroissante, puis échéance la plus proche
     * (les tâches sans échéance en dernier), puis identifiant.
     * Le dernier critère garantit que compareTo ne renvoie 0 que pour
     * deux tâches égales au sens de equals (même id).
     */
    private static final Comparator<Tache> ORDRE_NATUREL =
            Comparator.comparing(Tache::getPriorite).reversed()
                    .thenComparing(Tache::getEcheance,
                                   Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Tache::getId,
                                   Comparator.nullsLast(Comparator.naturalOrder()));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = TITRE_MAX)
    private String titre;

    @Column(length = DESCRIPTION_MAX)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.A_FAIRE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priorite priorite;

    private LocalDate echeance;          // peut être null

    @ManyToOne
    @JoinColumn(name = "assigne_id")
    private Utilisateur assigne;         // peut être null

    @ManyToOne
    @JoinColumn(name = "projet_id")
    private Projet projet;               // peut être null

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tache_etiquettes", joinColumns = @JoinColumn(name = "tache_id"))
    @Column(name = "etiquette")
    private Set<String> etiquettes = new HashSet<>();

    /** Côté inverse : sert à supprimer les commentaires avec la tâche. */
    @OneToMany(mappedBy = "tache", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Commentaire> commentaires = new ArrayList<>();

    /** Côté inverse : sert à supprimer l'historique avec la tâche. */
    @OneToMany(mappedBy = "tache", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChangementStatut> changements = new ArrayList<>();

    /** Requis par JPA. */
    protected Tache() {
    }

    public Tache(String titre, String description, Priorite priorite, LocalDate echeance) {
        setTitre(titre);
        setDescription(description);
        setPriorite(priorite);
        setEcheance(echeance);
    }

    // ---------- Méthodes métier ----------

    public void assigner(Utilisateur utilisateur) {
        this.assigne = utilisateur;
    }

    /**
     * Change le statut en respectant deux règles :
     * une tâche terminée ne revient pas « à faire »,
     * une tâche « à faire » ne peut pas être terminée directement.
     * Une violation lève TransitionInvalideException.
     */
    public void changerStatut(Statut nouveau) {
        if (nouveau == null) {
            throw new IllegalArgumentException("Le statut est obligatoire");
        }
        if (statut == Statut.TERMINEE && nouveau == Statut.A_FAIRE) {
            throw new TransitionInvalideException(statut, nouveau);
        }
        if (statut == Statut.A_FAIRE && nouveau == Statut.TERMINEE) {
            throw new TransitionInvalideException(statut, nouveau);
        }
        this.statut = nouveau;
    }

    public void ajouterEtiquette(String etiquette) {
        if (etiquette == null || etiquette.isBlank()) {
            throw new IllegalArgumentException("Étiquette vide");
        }
        etiquettes.add(etiquette.trim().toLowerCase());
    }

    /** En retard : échéance dépassée et tâche non terminée. */
    public boolean estEnRetard() {
        return estEnRetard(LocalDate.now());
    }

    /** Variante qui facilite les tests : on fixe la date du jour. */
    public boolean estEnRetard(LocalDate aujourdhui) {
        return echeance != null
                && echeance.isBefore(aujourdhui)
                && statut != Statut.TERMINEE;
    }

    public boolean estTerminee() {
        return statut == Statut.TERMINEE;
    }

    // ---------- Getters / setters ----------

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Statut getStatut() { return statut; }
    public Priorite getPriorite() { return priorite; }
    public LocalDate getEcheance() { return echeance; }
    public Utilisateur getAssigne() { return assigne; }

    /** Copie triée et non modifiable : on ne peut pas contourner ajouterEtiquette. */
    public SortedSet<String> getEtiquettes() {
        return Collections.unmodifiableSortedSet(new TreeSet<>(etiquettes));
    }

    public void setTitre(String titre) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire");
        }
        if (titre.length() > TITRE_MAX) {
            throw new IllegalArgumentException("Le titre dépasse " + TITRE_MAX + " caractères");
        }
        this.titre = titre;
    }

    public void setDescription(String description) {
        if (description != null && description.length() > DESCRIPTION_MAX) {
            throw new IllegalArgumentException("La description dépasse " + DESCRIPTION_MAX + " caractères");
        }
        this.description = description;
    }

    public void setPriorite(Priorite priorite) {
        if (priorite == null) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        this.priorite = priorite;
    }

    public void setEcheance(LocalDate echeance) { this.echeance = echeance; }
    public void setProjet(Projet projet) { this.projet = projet; }

    // ---------- equals / hashCode / compareTo / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tache autre)) return false;
        return id != null && id.equals(autre.id);
    }

    /** Constant : l'id passe de null à une valeur au moment du save. */
    @Override
    public int hashCode() {
        return Tache.class.hashCode();
    }

    @Override
    public int compareTo(Tache autre) {
        return ORDRE_NATUREL.compare(this, autre);
    }

    @Override
    public String toString() {
        return "#" + id + " [" + priorite + "] " + titre + " (" + statut + ")";
    }
}
