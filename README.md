# Refuge de réhabilitation animalière

## Le sujet

On conçoit un système de suivi pour un refuge qui recueille des animaux,
notamment des espèces menacées, pour les aider à se rétablir. Le système suit la santé des
animaux et l'état de leurs enclos, et doit permettre à plusieurs types d'utilisateurs de
travailler dessus au quotidien.

## Qui utilise le système

| Utilisateur | Ce qu'il fait |
|---|---|
| Soigneur animalier | s'occupe des animaux au quotidien : nourrissage, observation, entretien des enclos |
| Vétérinaire | suit la santé de chaque animal, pose des diagnostics, règle les seuils d'alerte médicaux |
| Direction | supervise l'ensemble du refuge, suit les tendances, gère les accès |

Les trois regardent globalement les mêmes données, mais pas de la même façon : un soigneur veut
savoir si tout va bien dans son enclos aujourd'hui, un vétérinaire veut l'historique complet d'un
animal, la direction veut une vue d'ensemble sur tout le refuge. L'interface doit donc changer
selon qui se connecte, plutôt que d'afficher la même chose à tout le monde.

## En bref

Les capteurs publient leurs mesures en MQTT sur un broker EMQX. Un service de télémétrie les
traduit, les vérifie, les enregistre dans sa propre base et les republie propres pour le
backend. Le backend Spring Boot, un monolithe modulaire, applique les règles d'alerte et sert
les trois vues du front Angular, le tout derrière la gateway Traefik.

## La documentation

| Document | Ce qu'on y trouve |
|---|---|
| [Domaines](docs/domaines.md) | les données, les fonctionnalités, le découpage DDD et un schéma par persona |
| [Architecture](docs/architecture.md) | l'architecture, les échanges et leurs garanties, la stack et nos choix |
| [Risques](docs/risques.md) | l'analyse des risques (FMEA) |
| [CI/CD](docs/ci-cd.md) | les tests, le build et la façon de travailler avec git |
| [Structure du code](docs/structure-code.md) | l'organisation du répo et de chaque application |

## Lancer le projet

Il faut Docker et Node 22. Pour lancer les tests du backend en dehors de Docker, il faut aussi
Java 21.

```bash
docker compose up --build
```

Le premier lancement est long, le temps de télécharger les images et les dépendances Maven.
Une fois tout démarré, voici où trouver chaque service.

| Service | Adresse |
|---|---|
| API du backend, via Traefik | http://localhost/api/sante |
| Ms télémétrie | http://localhost:3000/sante |
| Dashboard EMQX | http://localhost:18083 (admin / public) |
| Dashboard Traefik | http://localhost:8080 |
| Base des mesures (TimescaleDB) | localhost:5433 |
| Base du backend (PostgreSQL) | localhost:5432 |

Les identifiants des bases ont des valeurs par défaut. Pour les changer, copier `.env.example`
en `.env`.

### Démo sans capteur

Le simulateur envoie des messages au format du fabricant de la sonde de bassin `t7`, rattachée
au bassin des loutres dans le registre.

```bash
cd simulateurs
npm install
node sonde-bassin.js            # une mesure normale toutes les 5 s
node sonde-bassin.js --pic      # une seule mesure à 24,8 °C
node sonde-bassin.js --absurde  # une seule mesure impossible, rejetée par la télémétrie
```

Pour suivre le trajet d'une mesure, regarder les logs de la télémétrie puis la base des mesures.

```bash
docker compose logs -f telemetry
docker exec sanctuaire-measurements-db psql -U telemetry -d measurements \
  -c "select recorded_at, subject_id, value, unit from measurements order by recorded_at desc limit 5"
```

Les mesures propres republiées pour le backend se voient en s'abonnant à `evenements/mesures`
depuis le client WebSocket du dashboard EMQX.

### Tests

```bash
(cd telemetrie && npm test)
(cd backend && ./mvnw test)
```

La CI lance les mêmes tests et le build des deux applis à chaque push sur main et sur chaque PR.
