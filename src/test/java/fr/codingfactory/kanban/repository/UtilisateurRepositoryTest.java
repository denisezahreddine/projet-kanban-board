package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Utilisateur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class UtilisateurRepositoryTest {

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Test
    void existsByEmailIgnoreLaCasse() {
        utilisateurs.save(new Utilisateur("Alice", "alice@kanban.fr"));

        assertTrue(utilisateurs.existsByEmailIgnoreCase("ALICE@kanban.fr"));
        assertFalse(utilisateurs.existsByEmailIgnoreCase("bob@kanban.fr"));
    }

    @Test
    void laBaseRefuseDeuxFoisLeMemeEmail() {
        utilisateurs.saveAndFlush(new Utilisateur("Alice", "alice@kanban.fr"));

        assertThrows(DataIntegrityViolationException.class,
                () -> utilisateurs.saveAndFlush(new Utilisateur("Alice bis", "alice@kanban.fr")));
    }
}
