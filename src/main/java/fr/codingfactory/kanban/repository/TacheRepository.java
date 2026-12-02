package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TacheRepository extends JpaRepository<Tache, Long> {

    List<Tache> findByStatut(Statut statut);
}
