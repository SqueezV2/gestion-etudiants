# UniFlow — modèle de données et backlog initial

## Modèle relationnel

```mermaid
erDiagram
    ETUDIANTS ||--o{ INSCRIPTIONS : effectue
    FORMATIONS ||--o{ INSCRIPTIONS : accueille
    ETUDIANTS {
        bigint id PK
        varchar nom
        varchar email UK
    }
    FORMATIONS {
        bigint id PK
        varchar code UK
        varchar titre
        int capacite_max
    }
    INSCRIPTIONS {
        bigint id PK
        bigint etudiant_id FK
        bigint formation_id FK
        varchar statut
        timestamp date_inscription
    }
```

Chaque inscription appartient à un étudiant et à une formation. La base impose l'unicité du couple `(etudiant_id, formation_id)`. Une annulation conserve la ligne et libère une place. Une réinscription se fait par PUT sur cette ligne. Pour supprimer un étudiant ou une formation, supprimer d'abord les inscriptions associées. Les clés étrangères empêchent la suppression accidentelle des dépendances.

Le service verrouille la ligne de la formation cible pendant le contrôle des places et la réduction de capacité. Les vues JSON d'inscription contiennent uniquement les identifiants des deux parents.

## Backlog proposé

Les repères ci-dessous servent à la planification. Aucun ticket, responsable ou état de livraison n'est présumé.

| Semaine | Besoin ou tâche | Critère d'acceptation |
| --- | --- | --- |
| 1 | Comme gestionnaire, créer et corriger une fiche étudiant | Une adresse invalide renvoie 400 et un doublon 409 |
| 1 | Comme gestionnaire, tenir un catalogue | Chaque formation a un code unique et une capacité positive |
| 1 | Comme gestionnaire, inscrire un étudiant et suivre son statut | Un couple unique et aucune validation au-delà de la capacité |
| 1 | Comme gestionnaire, retrouver un dossier | Combiner nom et formation, filtrer le catalogue et les inscriptions |
| 1 | Organiser Git et relier les changements aux besoins | Préparer main, develop et branches dédiées, planifier les revues |
| 2 | Documenter et tester les contrats | Swagger expose les trois CRUD, tests des succès et des erreurs 400, 404 et 409 |
| 2 | Reproduire le lancement avec Compose | Retrouver la même inscription après recréation des conteneurs et diagnostiquer une panne |
| 3 | Déployer sur Minikube | Retrouver les données après remplacement de db-0, contrôler les sondes |
| 3 | Vérifier la montée en charge et la mise à jour | Observer trois réplicas prêts et les changements d'image |
| 3 | Préparer la restitution | Associer les liens Git, résultats, captures et limites aux étapes réellement réalisées |
