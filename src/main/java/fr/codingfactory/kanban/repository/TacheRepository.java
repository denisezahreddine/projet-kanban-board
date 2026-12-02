package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.ChargePersonne;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TacheRepository extends JpaRepository<Tache, Long> {

    /** Charge les tâches et leurs relations en une seule requête (évite le N + 1). */
    @Override
    @EntityGraph(attributePaths = {"assigne", "projet", "etiquettes"})
    List<Tache> findAll();

    List<Tache> findByStatut(Statut statut);

    List<Tache> findByAssigneId(Long utilisateurId);

    List<Tache> findByTitreContainingIgnoreCase(String mot);

    List<Tache> findByProjetId(Long projetId);

    long countByStatut(Statut statut);

    long countByAssigneIdAndStatut(Long utilisateurId, Statut statut);

    /**
     * Recherche multicritère : un critère null est ignoré.
     * left join : garde les tâches non assignées ou sans étiquette.
     * distinct : une tâche à deux étiquettes sort deux fois de la jointure.
     */
    @Query("""
            select distinct t from Tache t
              left join t.assigne a
              left join t.etiquettes e
            where (:statut is null or t.statut = :statut)
              and (:priorite is null or t.priorite = :priorite)
              and (:assigneId is null or a.id = :assigneId)
              and (:mot is null or lower(t.titre) like lower(concat('%', cast(:mot as string), '%')))
              and (:etiquette is null or e = :etiquette)
            """)
    List<Tache> rechercher(@Param("statut") Statut statut,
                           @Param("priorite") Priorite priorite,
                           @Param("assigneId") Long assigneId,
                           @Param("mot") String mot,
                           @Param("etiquette") String etiquette);

    /** Tâches non terminées par personne, la plus chargée d'abord ; 0 si elle n'en a aucune. */
    @Query("""
            select new fr.codingfactory.kanban.model.ChargePersonne(u.nom, count(t))
            from Utilisateur u
              left join Tache t on t.assigne = u
                and t.statut <> fr.codingfactory.kanban.model.Statut.TERMINEE
            group by u.id, u.nom
            order by count(t) desc, u.nom
            """)
    List<ChargePersonne> chargeParPersonne();

    @Query("""
            select t from Tache t
            where t.echeance < :jour
              and t.statut <> fr.codingfactory.kanban.model.Statut.TERMINEE
            order by t.echeance
            """)
    List<Tache> enRetard(@Param("jour") LocalDate jour);
}
