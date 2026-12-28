# UniFlow — trame de rapport technique

Document de travail à compléter avec des observations datées. Masquer les secrets et les données personnelles dans les pièces jointes.

## 1. Périmètre

Décrire le besoin, les utilisateurs, les règles à faire valider, la semaine et la révision présentée. Relier les cas d'utilisation au [backlog et au schéma](conception.md). Indiquer les personnes et contributions réelles.

## 2. Architecture et choix

- Expliquer le parcours HTTP depuis Spring MVC et Bean Validation jusqu'aux repositories Spring Data et à PostgreSQL.
- Illustrer une inscription avec ses clés étrangères, son DTO, les contraintes d'unicité et le verrou de capacité.
- Comparer les rôles du volume Compose et du PVC, du ConfigMap et du Secret, des sondes de vivacité et de disponibilité.
- Décrire les étapes réelles de GitHub Actions, les conditions de publication GHCR et la correspondance entre commit et image.

## 3. Traçabilité et preuves à collecter

| Élément | Données à joindre | Référence réelle |
| --- | --- | --- |
| Git | Branches, commits, au moins trois PR, revues par un autre membre avant fusion | À renseigner |
| Conflit réel | Branches, fichiers concernés, choix de résolution, diff et tests de contrôle | À renseigner |
| Build | JDK, version Maven, SHA, résultats Jupiter, MockMvc et Cucumber | À renseigner |
| API | Exemples de CRUD, recherches, refus, Swagger et santé | À renseigner |
| Compose | Images, démarrage, logs et même inscription avant et après redémarrage | À renseigner |
| Minikube | Pods, services, PVC, données relues, sondes, échelle et historique du déploiement | À renseigner |
| Démonstration | Captures ou vidéo datées et lien vers la révision montrée | À renseigner |

## 4. Fiche d'incident à dupliquer

Pistes de simulation en environnement isolé uniquement : indisponibilité PostgreSQL, image absente ou PVC en attente. Indiquer si l'incident est simulé ou observé.

1. Date, durée, environnement, version et impact constaté.
2. Étapes de reproduction et signal initial.
3. Extraits anonymisés des logs, événements et états HTTP.
4. Hypothèses examinées et cause établie.
5. Correction ou retour arrière et vérification des données.
6. Action préventive et test de non-régression.

## 5. Limites et suites

L'application pédagogique ne possède ni authentification ni pagination. Le schéma automatique requiert une stratégie de migrations versionnées avant production. La base mono-instance et son PVC nécessitent des sauvegardes et un test de restauration. H2 ne couvre pas toutes les particularités des transactions PostgreSQL. Prévoir un test concurrent sur PostgreSQL pour la dernière place disponible. Documenter les écarts et les risques restant après la démonstration.
