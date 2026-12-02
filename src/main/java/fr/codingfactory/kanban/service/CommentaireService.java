package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Commentaire;
import fr.codingfactory.kanban.repository.CommentaireRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Logique métier des commentaires. */
@Service
public class CommentaireService {

    private final CommentaireRepository commentaires;
    private final TacheService taches;
    private final UtilisateurService utilisateurs;

    public CommentaireService(CommentaireRepository commentaires, TacheService taches,
                              UtilisateurService utilisateurs) {
        this.commentaires = commentaires;
        this.taches = taches;
        this.utilisateurs = utilisateurs;
    }

    public Commentaire commenter(Long tacheId, Long auteurId, String texte) {
        return commentaires.save(new Commentaire(
                taches.trouver(tacheId), utilisateurs.trouver(auteurId), texte));
    }

    /** Les commentaires d'une tâche, du plus ancien au plus récent. */
    public List<Commentaire> deLaTache(Long tacheId) {
        taches.trouver(tacheId);     // exception si la tâche n'existe pas
        return commentaires.findByTacheIdOrderByDateAsc(tacheId);
    }

    public long compter() {
        return commentaires.count();
    }
}
