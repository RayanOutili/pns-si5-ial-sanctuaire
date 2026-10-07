# CI/CD

## Intégration continue

La CI tourne sur GitHub Actions, à chaque push sur `main` et sur chaque pull request. Elle est
décrite dans `.github/workflows/ci.yml` et lance deux jobs en parallèle, un par application.

| Job | Ce qu'il fait |
|---|---|
| Ms télémétrie (NestJS) | Node 22, installation des dépendances, tests Jest, build TypeScript |
| Backend (Spring Boot) | Java 21, `./mvnw verify`, qui compile, lance les tests JUnit et construit le jar |

Les tests de contrat des deux applications lisent les mêmes schémas du dossier `contrats`. Si
l'un des deux côtés change le format d'un message sans mettre le schéma à jour, sa CI échoue
avant la fusion.

Les dépendances npm et Maven sont gardées en cache entre deux exécutions.

## Façon de travailler

- Une branche par fonctionnalité, partie de `main`, par exemple `feat/ms-telemetrie`.
- Des commits courts, un par étape, avec un préfixe conventionnel (`feat:`, `fix:`, `docs:`,
  `ci:`, `chore:`, `test:`).
- Une pull request vers `main` pour chaque branche, relue par un autre membre du groupe.
- On ne fusionne que si la CI est verte.

## Ce qui va s'ajouter

| Ajout | Pourquoi |
|---|---|
| Tests d'intégration avec Testcontainers | vérifier le trajet complet d'une mesure, et la reprise après un arrêt, avec un vrai EMQX et de vraies bases |
| Test d'architecture avec ArchUnit | faire échouer la CI si un module du backend touche à l'intérieur d'un autre |
| Tests et lint du front | même exigence que pour les deux autres applications |
| Publication des images Docker | à chaque fusion sur `main`, les images sont construites et publiées sur le registre de GitHub, prêtes à être déployées. C'est la partie livraison continue |
