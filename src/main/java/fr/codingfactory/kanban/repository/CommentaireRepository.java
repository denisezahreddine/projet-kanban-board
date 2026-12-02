package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Commentaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {

    List<Commentaire> findByTacheIdOrderByDateAsc(Long tacheId);
}
