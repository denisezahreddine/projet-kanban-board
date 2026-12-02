package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Un utilisateur. Un record ne peut pas être une entité JPA : c'est donc une classe. */
@Entity
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false, unique = true)
    private String email;

    /** Requis par JPA. */
    protected Utilisateur() {
    }

    public Utilisateur(String nom, String email) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (email == null || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email invalide : " + email);
        }
        this.nom = nom;
        this.email = email;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Utilisateur autre)) return false;
        return id != null && id.equals(autre.id);
    }

    /** Constant : l'id passe de null à une valeur au moment du save. */
    @Override
    public int hashCode() {
        return Utilisateur.class.hashCode();
    }

    @Override
    public String toString() {
        return "#" + id + " " + nom + " <" + email + ">";
    }
}
