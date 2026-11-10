# CI/CD

## Intégration continue

La CI tourne sur GitHub Actions, à chaque push sur `main` et sur chaque pull request. Elle est
décrite dans `.github/workflows/ci.yml` et lance trois jobs en parallèle, un par application et
un pour les contrats.

| Job | Ce qu'il fait |
|---|---|
| Ms télémétrie (NestJS) | Node 22, installation des dépendances, tests Jest, build TypeScript |
| Backend (Spring Boot) | Java 21, `./mvnw verify`, qui compile, lance les tests JUnit, vérifie les règles d'architecture avec ArchUnit et construit le jar |
| Front (Angular) | Node 22, installation des dépendances, build de production, qui compile aussi les gabarits et casse sur un champ mal nommé |
| Contrats (AsyncAPI) | Node 22, validation de `contrats/asyncapi.yaml` et des schémas qu'il référence, avec `@asyncapi/cli` en version 6.2.0 |

Pour lancer la même chose en local, hors de Docker, il faut Node 22 et Java 21 :

```bash
(cd telemetrie && npm ci && npm test)
(cd backend && ./mvnw test)
(cd frontend && npm ci && npm run build)
npx -y @asyncapi/cli@6.2.0 validate contrats/asyncapi.yaml --fail-severity=warn
```

Les tests de contrat des deux applications lisent les mêmes schémas du dossier `contrats`. Si
l'un des deux côtés change le format d'un message sans mettre le schéma à jour, sa CI échoue
avant la fusion.

Le job des contrats exécute la même commande qu'on peut lancer en local :

```bash
npx -y @asyncapi/cli@6.2.0 validate contrats/asyncapi.yaml --fail-severity=warn
```

L'option `--fail-severity=warn` fait échouer le job dès le premier avertissement, pas
seulement sur une erreur, pour que le fichier reste propre. Le job vérifie que le fichier est
une description AsyncAPI valide et que ses références vers les schémas se résolvent. Il ne
vérifie pas que les messages réellement publiés suivent la description : ça, ce sont les tests
des deux applications.

Les dépendances npm et Maven des deux premiers jobs sont gardées en cache entre deux exécutions.

La CI ne fait pas encore tourner la pile complète, ne construit pas les images Docker et ne lance
pas de linter.

## Façon de travailler

- Une branche par fonctionnalité, partie de `main`, par exemple `feat/ms-telemetrie`, fusionnée
  par une pull request, puis des commits directs sur `main` pour la fin du projet.
- Des commits courts, un par étape, avec un préfixe conventionnel (`feat:`, `fix:`, `docs:`,
  `ci:`, `chore:`, `test:`).
- On ne pousse que si les tests, le build et la validation des contrats passent, comme dans la CI.

## Ce qui va s'ajouter

| Ajout | Pourquoi |
|---|---|
| Tests d'intégration avec Testcontainers | vérifier le trajet complet d'une mesure, et la reprise après un arrêt, avec un vrai EMQX et de vraies bases |
| Tests et lint du front | le build est vérifié, il manque encore des tests de composants |
| Publication des images Docker | à chaque fusion sur `main`, les images sont construites et publiées sur le registre de GitHub, prêtes à être déployées. C'est la partie livraison continue |
