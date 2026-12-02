package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.ProjetIntrouvableException;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.repository.ProjetRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/** Logique métier des projets. */
@Service
public class ProjetService {

    private final ProjetRepository projets;
    private final TacheRepository taches;
    private final TacheService tacheService;

    public ProjetService(ProjetRepository projets, TacheRepository taches, TacheService tacheService) {
        this.projets = projets;
        this.taches = taches;
        this.tacheService = tacheService;
    }

    /** Tous les projets, triés par nom. */
    public List<Projet> lister() {
        return projets.findAll(Sort.by("nom", "id"));
    }

    public Projet creer(String nom) {
        return projets.save(new Projet(nom));
    }

    public Projet trouver(Long id) {
        return projets.findById(id).orElseThrow(() -> new ProjetIntrouvableException(id));
    }

    public Tache ajouterTache(Long projetId, Long tacheId) {
        Projet p = trouver(projetId);
        Tache t = tacheService.trouver(tacheId);
        t.setProjet(p);
        return taches.save(t);
    }

    public List<Tache> taches(Long projetId) {
        trouver(projetId);     // exception si le projet n'existe pas
        return taches.findByProjetId(projetId).stream().sorted().toList();
    }

    /** Supprime le projet et, par cascade, ses tâches. */
    public void supprimer(Long id) {
        if (!projets.existsById(id)) {
            throw new ProjetIntrouvableException(id);
        }
        projets.deleteById(id);
    }
}
