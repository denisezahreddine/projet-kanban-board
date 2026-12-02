package fr.codingfactory.kanban.model;

/** Projection d'une requête JPQL : le nombre de tâches non terminées d'une personne. */
public record ChargePersonne(String nom, long nombreTaches) {
}
