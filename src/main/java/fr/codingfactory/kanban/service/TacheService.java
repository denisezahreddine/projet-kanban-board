package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.LimiteEnCoursException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.ChargePersonne;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final ChangementStatutRepository changements;
    private final int limiteEnCours;

    public TacheService(TacheRepository taches, UtilisateurService utilisateurs,
                        ChangementStatutRepository changements,
                        @Value("${kanban.limite-en-cours}") int limiteEnCours) {
        this.taches = taches;
        this.utilisateurs = utilisateurs;
        this.changements = changements;
        this.limiteEnCours = limiteEnCours;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return taches.findAll().stream().sorted().toList();
    }

    /** Une page de tâches triée par la base ; la première page porte le numéro 1. */
    public Page<Tache> lister(int page, int taille, TriTache tri) {
        if (page < 1 || taille < 1) {
            throw new IllegalArgumentException("Le numéro et la taille de page commencent à 1");
        }
        return taches.findAll(PageRequest.of(page - 1, taille, tri.getSort()));
    }

    public List<Tache> parStatut(Statut statut) {
        return taches.findByStatut(statut).stream().sorted().toList();
    }

    public List<Tache> parTitre(String mot) {
        return taches.findByTitreContainingIgnoreCase(mot).stream().sorted().toList();
    }

    public List<Tache> assigneesA(Long utilisateurId) {
        utilisateurs.trouver(utilisateurId);     // exception si l'utilisateur n'existe pas
        return taches.findByAssigneId(utilisateurId).stream().sorted().toList();
    }

    /** Tous les critères sont facultatifs et combinables : null ou vide = ignoré. */
    public List<Tache> rechercher(Statut statut, Priorite priorite, Long assigneId,
                                  String mot, String etiquette) {
        String etiquetteCherchee = videEnNull(etiquette);
        if (etiquetteCherchee != null) {
            etiquetteCherchee = etiquetteCherchee.toLowerCase();   // comme dans ajouterEtiquette
        }
        return taches.rechercher(statut, priorite, assigneId, videEnNull(mot), etiquetteCherchee)
                .stream().sorted().toList();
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

    /**
     * Peut lever TransitionInvalideException (règle du jour 1) ou LimiteEnCoursException.
     * La transaction enregistre le statut et son historique ensemble, ou pas du tout.
     */
    @Transactional
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        Statut ancien = t.getStatut();
        // Avant la modification : la requête de comptage écrirait d'abord le nouveau statut en base
        if (ancien != nouveau && nouveau == Statut.EN_COURS && t.getAssigne() != null) {
            verifierLimite(t.getAssigne());
        }
        t.changerStatut(nouveau);
        if (ancien != nouveau) {
            changements.save(new ChangementStatut(t, ancien, nouveau));
        }
        return taches.save(t);
    }

    /** Les changements de statut d'une tâche, du plus ancien au plus récent. */
    public List<ChangementStatut> historique(Long id) {
        trouver(id);     // exception si la tâche n'existe pas
        return changements.findByTacheIdOrderByDateAsc(id);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        if (t.getStatut() == Statut.EN_COURS && !u.equals(t.getAssigne())) {
            verifierLimite(u);
        }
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

    public long compter(Statut statut) {
        return taches.countByStatut(statut);
    }

    /** Calculée par la base : tâches non terminées par personne. */
    public List<ChargePersonne> chargeParPersonne() {
        return taches.chargeParPersonne();
    }

    /** Calculées par la base : échéance dépassée et tâche non terminée. */
    public List<Tache> enRetard() {
        return taches.enRetard(LocalDate.now());
    }

    /** Les statistiques du jour 1, calculées avec des streams. */
    public Statistiques statistiques() {
        return new Statistiques(taches.findAll());
    }

    public int getLimiteEnCours() {
        return limiteEnCours;
    }

    private void verifierLimite(Utilisateur u) {
        if (taches.countByAssigneIdAndStatut(u.getId(), Statut.EN_COURS) >= limiteEnCours) {
            throw new LimiteEnCoursException(u.getNom(), limiteEnCours);
        }
    }

    private static String videEnNull(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
