package fr.codingfactory.kanban.exception;

public class LimiteEnCoursException extends KanbanException {
    public LimiteEnCoursException(String nom, int limite) {
        super(nom + " a déjà " + limite + " tâche(s) en cours : limite atteinte");
    }
}
