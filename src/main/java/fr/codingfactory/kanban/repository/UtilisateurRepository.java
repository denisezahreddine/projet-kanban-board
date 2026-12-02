package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    boolean existsByEmailIgnoreCase(String email);
}
