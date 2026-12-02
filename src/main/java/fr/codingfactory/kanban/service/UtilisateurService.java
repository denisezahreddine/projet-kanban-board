package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.UtilisateurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Logique métier des utilisateurs.
 * Le stockage est délégué au repository Spring Data.
 */
@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurs;

    public UtilisateurService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    /** Tous les utilisateurs, triés par nom. */
    public List<Utilisateur> lister() {
        return utilisateurs.findAll(Sort.by("nom", "id"));
    }

    public Utilisateur creer(String nom, String email) {
        Utilisateur u = new Utilisateur(nom, email);     // valide le nom et l'email
        if (utilisateurs.existsByEmailIgnoreCase(email)) {
            throw new EmailDejaUtiliseException(email);
        }
        return utilisateurs.save(u);
    }

    public Utilisateur trouver(Long id) {
        return utilisateurs.findById(id).orElseThrow(() -> new UtilisateurIntrouvableException(id));
    }

    public long compter() {
        return utilisateurs.count();
    }
}
