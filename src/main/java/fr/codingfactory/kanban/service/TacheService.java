package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Logique métier des tâches. Chaque modification est suivie d'un save :
 * sans lui, le changement resterait dans l'objet Java et n'arriverait pas en base.
 */
@Service
public class TacheService {

    private final TacheRepository taches;
    private final UtilisateurService utilisateurs;

    public TacheService(TacheRepository taches, UtilisateurService utilisateurs) {
        this.taches = taches;
        this.utilisateurs = utilisateurs;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    public List<Tache> parStatut(Statut statut) {
        return taches.findByStatut(statut).stream().sorted().toList();
    }

    public Tache trouver(Long id) {
        return taches.findById(id).orElseThrow(() -> new TacheIntrouvableException(id));
    }

    public Tache creer(String titre, String description, Priorite priorite, LocalDate echeance,
                       String... etiquettes) {
        Tache t = new Tache(titre, description, priorite, echeance);
        for (String e : etiquettes) {
            t.ajouterEtiquette(e);
        }
        return taches.save(t);
    }

    public Tache modifier(Long id, String titre, String description, Priorite priorite,
                          LocalDate echeance) {
        Tache t = trouver(id);
        t.setTitre(titre);
        t.setDescription(description);
        t.setPriorite(priorite);
        t.setEcheance(echeance);
        return taches.save(t);
    }

    /** Peut lever TransitionInvalideException (règle du jour 1). */
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        t.changerStatut(nouveau);
        return taches.save(t);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        t.assigner(u);
        return taches.save(t);
    }

    public void supprimer(Long id) {
        if (!taches.existsById(id)) {
            throw new TacheIntrouvableException(id);
        }
        taches.deleteById(id);
    }

    public long compter() {
        return taches.count();
    }

    /** Les statistiques du jour 1, calculées avec des streams. */
    public Statistiques statistiques() {
        return new Statistiques(taches.findAll());
    }
}
