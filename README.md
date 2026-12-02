# KanbanBoard — la persistance

Application de gestion de tâches en Java 17 et Spring Boot 4.1. Les données sont enregistrées dans une base H2 en fichier avec Spring Data JPA.

## Équipe et rôles

Membres : *à compléter*

| | Mardi | Mercredi | Jeudi | Vendredi |
|---|---|---|---|---|
| PO | *à compléter* | *à compléter* | *à compléter* | *à compléter* |
| SM | *à compléter* | *à compléter* | *à compléter* | *à compléter* |

Tableau d'équipe : *lien GitHub Projects ou capture à ajouter*

## Lancer l'application

```bash
mvn spring-boot:run
```

Ou, dans IntelliJ : ouvrir le dossier qui contient `pom.xml`, puis ▶ sur `KanbanApplication`.

Le scénario `DemoKanban` s'affiche dans la console, puis un menu permet de lister, créer, faire avancer et rechercher des tâches (0 pour quitter). Au premier lancement, il crée les données (« Au démarrage : 0 tâche(s) ») ; aux suivants, il les retrouve (« Au démarrage : 3 tâche(s) »). Pour repartir d'une base neuve : arrêter l'application et supprimer le dossier `data/`.

## Ouvrir la console H2

Pendant que l'application tourne : <http://localhost:8080/h2-console>

| Champ | Valeur |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/kanban` |
| User Name | `sa` |
| Password | *(vide)* |

## Lancer les tests

```bash
mvn test
```

Les tests `@DataJpaTest` utilisent une base H2 en mémoire : ils ne touchent pas au dossier `data/`.

## Utiliser PostgreSQL à la place de H2

Docker doit être démarré. `compose.yaml` lance la base, le profil Spring `postgres` s'y connecte :

```bash
docker compose up -d --wait
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
docker compose down          # arrête la base ; ajouter -v pour effacer les données
```

Dans IntelliJ : mettre `postgres` dans *Active profiles*. Sans profil, l'application utilise H2.

## Schéma des tables et des relations

| Table | Colonnes |
|---|---|
| `UTILISATEUR` | `id` (PK), `nom`, `email` (unique) |
| `PROJET` | `id` (PK), `nom` |
| `TACHE` | `id` (PK), `titre`, `description`, `statut`, `priorite`, `echeance`, `assigne_id` (FK), `projet_id` (FK) |
| `TACHE_ETIQUETTES` | `tache_id` (FK), `etiquette` |
| `COMMENTAIRE` | `id` (PK), `texte`, `date`, `auteur_id` (FK), `tache_id` (FK) |
| `CHANGEMENT_STATUT` | `id` (PK), `ancien`, `nouveau`, `date`, `tache_id` (FK) |

```mermaid
erDiagram
    UTILISATEUR |o--o{ TACHE : "assigne_id"
    PROJET |o--o{ TACHE : "projet_id"
    TACHE ||--o{ TACHE_ETIQUETTES : "tache_id"
    TACHE ||--o{ COMMENTAIRE : "tache_id"
    TACHE ||--o{ CHANGEMENT_STATUT : "tache_id"
    UTILISATEUR ||--o{ COMMENTAIRE : "auteur_id"
```

## User stories implémentées

| Story | Où la voir dans la démonstration |
|---|---|
| US-1 Persistance | « Au démarrage », au deuxième lancement |
| US-2 Gérer les tâches | données de démonstration, « Suppressions », « Refus métier » |
| US-3 Gérer les utilisateurs | « Utilisateurs », « Refus métier » |
| US-4 Rechercher des tâches | « Titre contenant », « Recherche », « Tâches assignées à » |
| US-5 Organiser en projets | « Projet #1 », « Suppressions » |
| US-6 Commenter une tâche | « Commentaires de », « Suppressions » |
| US-7 Menu console | menu affiché après le scénario |
| US-8 Historique des statuts | « Historique de » |
| US-9 Statistiques par la base | « Charge par personne », « Tâches en retard » |
| US-10 Limite de tâches en cours | « Limite de tâches en cours par personne » (premier lancement) |
| US-11 Trier et paginer | « Tri … page 1/2 », choix 5 du menu |
| US-12 PostgreSQL | profil `postgres` (à vérifier sur une base lancée avec Docker) |
| US-13 Tests des repositories | `mvn test` |

## Choix de conception

- **Couches** : `config` (démonstration) → `service` (logique métier) → `repository` (Spring Data) ; `model` contient les entités, `exception` les exceptions métier. Seuls les services utilisent les repositories, injectés par constructeur.
- **Règles métier** : les transitions de statut et les validations sont dans les entités ; l'unicité de l'email est vérifiée dans `UtilisateurService` par une requête, et garantie par une contrainte `UNIQUE` en base.
- **`Utilisateur`** était un record : une entité JPA a besoin d'un constructeur vide et d'un id attribué par la base, c'est donc devenu une classe.
- **Enums en `STRING`** : la base reste lisible et l'ordre des valeurs peut changer sans fausser les données.
- **`equals` / `hashCode`** : égalité sur l'id, hashCode constant car l'id est null avant le premier `save`.
- **Relation Projet / Tache** : `Tache` est le côté propriétaire (`projet_id`), `Projet.taches` le côté inverse (`mappedBy`). Cette liste sert à la cascade de suppression ; la lecture passe par `findByProjetId`, car la liste est chargée tardivement.
- **Commentaires** : même principe, la cascade de `Tache.commentaires` les supprime avec leur tâche (donc aussi avec le projet).
- **Historique** : `TacheService.changerStatut` est la seule façon de changer un statut. La méthode est `@Transactional` : le statut et sa ligne d'historique sont enregistrés ensemble, ou pas du tout.
- **Étiquettes en `EAGER`** : elles sont lues hors d'une requête au repository, un chargement tardif échouerait.
- **Menu** : `MenuConsole` lit et affiche seulement ; les refus viennent des services et des entités, et sont affichés sans arrêter le programme.
- **Statistiques** : la charge par personne (`group by`, `count`, projection dans le record `ChargePersonne`) et les tâches en retard sont calculées en JPQL ; le `left join` garde les personnes sans tâche. L'avancement et la répartition par statut restent en streams.
- **Limite de tâches en cours** : réglée par `kanban.limite-en-cours`, vérifiée dans `TacheService` par une requête `countBy…`, quand une tâche passe EN_COURS et quand on assigne une tâche déjà EN_COURS.
- **Tri et pagination** : `TriTache` associe à chaque tri un `Sort` de Spring Data (pattern Strategy : ajouter un tri ne change pas le service) ; `Pageable` limite les lignes lues. Utilisateurs et projets sont triés par nom. Pas de tri par priorité : stockée en `STRING`, la base la trierait par ordre alphabétique.
- **PostgreSQL** : le profil `postgres` ne remplace que la connexion, le code est le même. Dans la recherche, `cast(:mot as string)` donne un type au paramètre quand il est null, ce que PostgreSQL peut exiger.
- **Recherche** : une seule requête JPQL où un critère null est ignoré. `left join` garde les tâches non assignées ou sans étiquette ; `distinct` évite qu'une tâche à deux étiquettes apparaisse deux fois.

## Bonus : le N + 1 et `@EntityGraph`

**Le problème.** `TacheRepository.findAll()` (choix 1 du menu, statistiques) lisait les tâches en une requête, puis la personne, le projet et les étiquettes par des requêtes séparées, tâche par tâche.

**La correction.** `@EntityGraph(attributePaths = {"assigne", "projet", "etiquettes"})` sur `findAll()` : tout est lu par une seule requête avec jointures.

| Nombre de requêtes pour lister les tâches | Avant | Après |
|---|---|---|
| Démonstration (3 tâches), comptées avec `show-sql` | 7 | 1 |
| `ChargementTachesTest` (10 tâches, 10 personnes, 10 projets) | 31 | 1 |

**Où le voir.** Dans la console, juste avant « Toutes les tâches ». Pour revoir l'« avant », commenter l'annotation et relancer. `ChargementTachesTest` échoue si le N + 1 revient.

**Limite.** La correction porte sur la liste complète. Les autres requêtes (`findByStatut`, recherche, pages…) gardent le chargement par défaut. Pour les pages, joindre la collection d'étiquettes obligerait Hibernate à paginer en mémoire.

## Ce qui n'a pas été fait, et pourquoi

- **Interface web, API REST, authentification, déploiement** : hors périmètre (Won't).
