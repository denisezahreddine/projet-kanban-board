package fr.codingfactory.kanban.service;

import org.springframework.data.domain.Sort;

/**
 * Les tris proposés, chacun avec sa stratégie (pattern Strategy).
 * L'id départage les ex æquo : une tâche n'apparaît jamais sur deux pages.
 * Pas de tri par priorité : stockée en STRING, la base la trierait par ordre alphabétique.
 */
public enum TriTache {
    TITRE(Sort.by(Sort.Order.asc("titre").ignoreCase())),
    ECHEANCE(Sort.by(Sort.Order.asc("echeance").nullsLast())),
    RECENTES(Sort.by(Sort.Order.desc("id")));

    private final Sort sort;

    TriTache(Sort sort) {
        this.sort = sort;
    }

    Sort getSort() {
        return sort.and(Sort.by("id"));
    }
}
