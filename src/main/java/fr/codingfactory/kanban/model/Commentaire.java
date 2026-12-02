package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Entity
public class Commentaire {

    private static final int TEXTE_MAX = 1000;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = TEXTE_MAX)
    private String texte;

    @Column(nullable = false)
    private LocalDateTime date;

    @ManyToOne(optional = false)
    @JoinColumn(name = "auteur_id")
    private Utilisateur auteur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tache_id")
    private Tache tache;

    /** Requis par JPA. */
    protected Commentaire() {
    }

    public Commentaire(Tache tache, Utilisateur auteur, String texte) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le texte est obligatoire");
        }
        if (texte.length() > TEXTE_MAX) {
            throw new IllegalArgumentException("Le texte dépasse " + TEXTE_MAX + " caractères");
        }
        this.tache = tache;
        this.auteur = auteur;
        this.texte = texte;
        this.date = LocalDateTime.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Commentaire autre)) return false;
        return id != null && id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return Commentaire.class.hashCode();
    }

    @Override
    public String toString() {
        return date.format(FORMAT) + " " + auteur.getNom() + " : " + texte;
    }
}
