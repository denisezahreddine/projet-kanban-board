package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Une ligne de l'historique d'une tâche. Elle ne change pas après sa création. */
@Entity
public class ChangementStatut {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tache_id")
    private Tache tache;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut ancien;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut nouveau;

    @Column(nullable = false)
    private LocalDateTime date;

    /** Requis par JPA. */
    protected ChangementStatut() {
    }

    public ChangementStatut(Tache tache, Statut ancien, Statut nouveau) {
        this.tache = tache;
        this.ancien = ancien;
        this.nouveau = nouveau;
        this.date = LocalDateTime.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangementStatut autre)) return false;
        return id != null && id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return ChangementStatut.class.hashCode();
    }

    @Override
    public String toString() {
        return date.format(FORMAT) + " : " + ancien + " -> " + nouveau;
    }
}
