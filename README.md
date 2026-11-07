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
backend. Le backend Spring Boot, un monolithe modulaire, applique les règles d'alerte et expose
son API derrière la gateway Traefik.

Ce qui est construit aujourd'hui : la télémétrie (sonde de bassin, balance, capteur de porte,
battement de cœur, API de séries), le Registre (enclos, animaux, affectations, soigneurs,
capteurs), la Surveillance (plages normales, alertes, prise en charge, capteurs muets et
télémétrie muette), les Soins quotidiens (observations, repas) et le Dossier médical
(consultations, traitements, observations signalées, journal). Le front Angular,
l'authentification, les tableaux de bord et les notifications en direct restent à venir.

## La documentation

| Document | Ce qu'on y trouve |
|---|---|
| [Domaines](docs/domaines.md) | les données, les fonctionnalités, le découpage DDD et un schéma par persona |
| [Architecture](docs/architecture.md) | l'architecture, les échanges et leurs garanties, la stack et nos choix |
| [Risques](docs/risques.md) | l'analyse des risques (FMEA) |
| [CI/CD](docs/ci-cd.md) | les tests, le build, la validation des contrats et la façon de travailler avec git |
| [Structure du code](docs/structure-code.md) | l'organisation du répo et de chaque application |
| [AsyncAPI](contrats/asyncapi.yaml) | les topics MQTT, leurs messages et leurs garanties |

## Lancer le projet

Il faut Docker et Node 22. Pour lancer les tests du backend en dehors de Docker, il faut aussi
Java 21.

```bash
docker compose up --build
```

Le premier lancement est long, le temps de télécharger les images et les dépendances Maven.
Une fois tout démarré, voici où trouver chaque service.

| Service | Adresse | Accessible depuis |
|---|---|---|
| Front, via Traefik | http://localhost, puis les espaces `/soigneur`, `/veterinaire` et `/direction` | tout le réseau |
| API du backend, via Traefik | http://localhost/api/sante | tout le réseau |
| Broker MQTT (EMQX) | localhost:1883, avec un compte | tout le réseau |
| Ms télémétrie | http://localhost:3000/sante, `/rejets`, `/series` et `/series/derniere` | cette machine seulement |
| Dashboard EMQX | http://localhost:18083 (admin / public par défaut) | cette machine seulement |
| Base des mesures (TimescaleDB) | localhost:5433 | cette machine seulement |
| Base du backend (PostgreSQL) | localhost:5432 | cette machine seulement |

Le backend et le front n'ont pas de port à eux, on les joint par Traefik sur le port 80. Pour
travailler sur le front, `cd frontend && npm ci && npm start` le sert sur http://localhost:4200 et
envoie `/api` vers Traefik. Traefik n'a plus de
dashboard.

### Réglages

Les mots de passe ont des valeurs par défaut pour le développement local. Pour les changer,
copier `.env.example` en `.env`, que docker compose lit tout seul.

| Variable | Valeur par défaut | Rôle |
|---|---|---|
| `MEASUREMENTS_DB_NAME`, `MEASUREMENTS_DB_USER`, `MEASUREMENTS_DB_PASSWORD` | `measurements`, `telemetry`, `telemetry` | base des mesures de la télémétrie |
| `BACKEND_DB_NAME`, `BACKEND_DB_USER`, `BACKEND_DB_PASSWORD` | `sanctuary`, `backend`, `backend` | base du backend |
| `MQTT_TELEMETRY_USER`, `MQTT_TELEMETRY_PASSWORD` | `telemetry`, `telemetrie-demo` | compte MQTT de la télémétrie |
| `MQTT_BACKEND_USER`, `MQTT_BACKEND_PASSWORD` | `backend`, `backend-demo` | compte MQTT du backend |

La télémétrie lit aussi `HEARTBEAT_INTERVAL_SECONDS`, l'intervalle de son battement de cœur
(30 secondes par défaut). `docker-compose.yml` ne la transmet pas : pour la changer, il faut
l'ajouter à la section `environment` du service `telemetry`. Le backend lit de la même façon trois
propriétés de `application.yml` :

| Propriété | Valeur par défaut | Rôle |
|---|---|---|
| `monitoring.silence.telemetry-delay-seconds` | 90 | silence de la télémétrie avant l'alerte |
| `monitoring.silence.sensor-factor` | 3 | un capteur est muet au-delà de ce nombre de fois sa fréquence attendue |
| `monitoring.silence.check-delay-ms` | 15000 | pause entre deux vérifications du silence |

Chaque client se connecte au broker avec un compte, déclaré dans `emqx/utilisateurs.csv`, et ses
droits sont dans `emqx/droits.conf`. Les comptes MQTT d'un service doivent être changés à la fois
dans `.env` et dans `emqx/utilisateurs.csv`. Comme le broker n'importe que les comptes qui
n'existent pas encore, un mot de passe modifié pour un compte existant demande de repartir de
zéro (voir plus bas).

| Compte MQTT | Mot de passe de démonstration | Sert à |
|---|---|---|
| `telemetry` | `telemetrie-demo` | la télémétrie |
| `backend` | `backend-demo` | le backend |
| `t7` | `t7-demo` | la sonde de bassin |
| `b12` | `b12-demo` | la balance |
| `p3` | `p3-demo` | le capteur de porte |

Un capteur ne peut publier que sous son propre identifiant, et un message refusé par le broker
est ignoré sans erreur. Ces mots de passe sont ceux de la démonstration, à ne pas réutiliser.

### Démo sans capteur

Les simulateurs envoient des messages au format de chaque fabricant. Le registre de démonstration
contient le bassin des loutres, les loutres Nayla et Oscar, la sonde de bassin `t7` et le capteur
de porte `p3` du bassin, la balance `b12` de Nayla, et la soigneuse `camille`. Les plages
normales de démonstration sont de 18 à 23 °C pour l'eau du bassin, avec une tolérance de 0,5 °C,
et de 8 à 12 kg pour Nayla, avec une tolérance de 200 g.

```bash
cd simulateurs
npm install
```

Attendre que le backend ait démarré avant de lancer un simulateur : il publie les associations
des capteurs à son démarrage, et un message d'un capteur encore inconnu est rejeté. Attendre
aussi plus d'une seconde entre deux mesures du même capteur, car deux mesures datées de la même
seconde sont prises pour un doublon.

Chaque simulateur se connecte avec le compte de son capteur. Les variables `MQTT_URL`,
`MQTT_USERNAME` et `MQTT_PASSWORD` changent de broker ou de compte, et l'option `--device` change
d'identifiant, à condition que son compte existe dans `emqx/utilisateurs.csv`.

**Sonde de bassin**, `sonde-bassin.js`, identifiant `t7` :

```bash
node sonde-bassin.js              # une mesure normale, entre 19 et 22 °C, toutes les 5 s
node sonde-bassin.js --interval 2 # une mesure toutes les 2 s
node sonde-bassin.js --pic        # une seule mesure à 24,8 °C, au-dessus de la plage normale
node sonde-bassin.js --valeur 20  # une seule mesure à la valeur choisie, en °C
node sonde-bassin.js --absurde    # une seule mesure à 150 °C, hors de ce que la sonde mesure
```

**Balance**, `balance.js`, identifiant `b12` :

```bash
node balance.js                   # une pesée de Nayla entre 9 et 10 kg toutes les 10 s
node balance.js --interval 30     # une pesée toutes les 30 s
node balance.js --poids 7.4       # une seule pesée à la valeur choisie, en kg
```

**Capteur de porte**, `porte.js`, identifiant `p3` :

```bash
node porte.js --ouvrir            # la porte du bassin s'ouvre
node porte.js --fermer            # la porte du bassin se ferme
```

Chaque simulateur a aussi un script npm, par exemple `npm run balance -- --poids 7.4`.

Ce qu'on peut observer :

| Commande | Ce qui se passe |
|---|---|
| `sonde-bassin.js --pic` | la mesure est enregistrée puis une alerte s'ouvre pour le bassin (24,8 °C, au-dessus de 23,0 °C) |
| `sonde-bassin.js --valeur 20` après un pic | l'alerte se ferme toute seule, puisque 20 °C est de nouveau dans la plage avec la tolérance |
| `sonde-bassin.js --valeur 87` | 87 °C est possible pour la sonde, donc c'est une mesure enregistrée qui ouvre une alerte de seuil |
| `sonde-bassin.js --absurde` | 150 °C dépasse la plage de la sonde, de -20 à 100 °C. La mesure n'entre pas dans les courbes, elle est publiée comme mesure suspecte et le backend ouvre une alerte « à vérifier sur place » |
| `balance.js --poids 7.4` | alerte de poids pour Nayla (7,4 kg, en dessous de 8,0 kg). `--poids 9.5` la referme |
| `balance.js --poids 500` | 500 kg dépasse la plage de la balance, de 0 à 300 kg, donc mesure suspecte |
| `porte.js --ouvrir` | la mesure d'état est enregistrée et republiée. Aucune alerte, puisque aucune plage normale n'est réglée pour la porte |
| aucun simulateur lancé | la sonde `t7` est déclarée muette environ 90 secondes après le démarrage du backend (fréquence attendue de 30 secondes, fois 3), la balance `b12` après 3 minutes. Le capteur de porte `p3`, qui n'envoie que ses changements d'état, après 3 jours |

Une alerte « à vérifier sur place » ne se ferme pas toute seule. Il faut la résoudre à la main
avec l'API des alertes.

### Essayer le silence

Les alertes de silence se lisent comme les autres, avec `GET /api/alertes?statut=ACTIVE`.

1. Lancer `node sonde-bassin.js --interval 5` et attendre quelques instants : aucune alerte de
   silence pour `t7`.
2. Arrêter le simulateur avec Ctrl+C. Environ 90 secondes plus tard, plus une vérification de 15
   secondes au plus, une alerte `SENSOR_SILENT` s'ouvre pour le capteur `t7`.
3. Relancer le simulateur : l'alerte se ferme toute seule à la vérification suivante.
4. Pour la télémétrie, lancer `docker compose stop telemetry`. Au bout d'environ 90 secondes, une
   alerte `TELEMETRY_SILENT` s'ouvre pour le service `telemetrie`. Pendant qu'elle est ouverte, plus
   aucune alerte de capteur muet ne s'ouvre.
5. `docker compose start telemetry` : le premier battement part 30 secondes après le démarrage,
   puis l'alerte se ferme toute seule.

Le dernier battement est gardé en mémoire par le backend. Après un redémarrage du backend, le
silence de la télémétrie se compte depuis le démarrage du backend.

Pour suivre le trajet d'une mesure :

```bash
docker compose logs -f telemetry backend
docker exec sanctuaire-measurements-db psql -U telemetry -d measurements \
  -c "select recorded_at, subject_id, value, unit from measurements order by recorded_at desc limit 5"
docker exec sanctuaire-backend-db psql -U backend -d sanctuary \
  -c "select kind, status, subject_id, quantity, value, reason from monitoring.alert order by raised_at desc limit 5"
curl "http://localhost:3000/rejets?limite=5"
curl "http://localhost:3000/rejets?type=out_of_sensor_range"
```

Les séries de mesures se lisent sur la télémétrie, avec des dates à adapter :

```bash
curl "http://localhost:3000/series?type=enclosure&id=bassin-loutres&grandeur=water_temperature&depuis=2026-10-18&jusqua=2026-10-19&pas=heure"
curl "http://localhost:3000/series/derniere?type=enclosure&id=bassin-loutres"
```

Le paramètre `pas` vaut `brut` (fenêtre de 7 jours au plus), `heure` ou `jour`. Une réponse ne
dépasse jamais 5000 points, et les tranches sont alignées sur l'UTC.

`GET /rejets` liste les derniers messages capteurs que la télémétrie n'a pas transformés en
mesure, avec la raison. Le paramètre `type` prend `unreadable`, `unknown_sensor`,
`inconsistent` ou `out_of_sensor_range`, et `limite` va de 1 à 500 (50 par défaut).

Pour voir passer les mesures republiées pour le backend, depuis le dossier `simulateurs` :

```bash
node -e "const c=require('mqtt').connect('mqtt://localhost:1883',{username:'backend',password:'backend-demo'});c.subscribe(['evenements/mesures','evenements/mesures-suspectes']);c.on('message',(t,m)=>console.log(t,m.toString()))"
```

### Essayer la porte restée ouverte

La porte du bassin doit rester fermée, et une porte ouverte plus de 15 minutes ouvre une alerte,
même si le capteur ne renvoie plus rien. Pour ne pas attendre, on peut raccourcir la durée.

1. `curl -X PUT http://localhost/api/surveillance/profils/enclosure/bassin-loutres/plages/door_state -H 'Content-Type: application/json' -d '{"min":0,"max":0,"tolerance":0,"minDurationSeconds":45}'`
2. Ouvrir la porte avec `node porte.js --ouvrir`, puis ne plus rien envoyer.
3. Une quarantaine de secondes plus tard, plus une vérification de 15 secondes au plus, l'alerte
   « La porte est restée ouverte trop longtemps » apparaît d'elle-même dans l'espace soigneur.
4. `node porte.js --fermer` la referme et l'alerte se ferme toute seule.

### Alertes et API à essayer

Toutes les routes passent par Traefik, sur `http://localhost`. Elles n'ont pas d'authentification
pour l'instant.

| Route | Ce qu'elle fait |
|---|---|
| `GET /api/sante` | l'état du backend |
| `GET /api/alertes` | les alertes, de la plus récente à la plus ancienne. Filtres `enclos=<id>` (l'enclos et les animaux qui y vivent) et `statut=ACTIVE`, `OPEN`, `ACKNOWLEDGED` ou `RESOLVED` (`ACTIVE` regroupe les deux premiers) |
| `GET /api/alertes/flux` | le flux en direct des alertes, un événement `alerte` avec l'identifiant et le statut à chaque ouverture, prise en charge ou fermeture. À essayer avec `curl -N http://localhost/api/alertes/flux` |
| `GET /api/surveillance/telemetrie` | le dernier battement de la télémétrie reçu par le backend et si une alerte « télémétrie muette » est ouverte |
| `GET /api/series` et `GET /api/series/derniere` | l'historique et les dernières mesures d'un sujet, relayés depuis la télémétrie avec les mêmes paramètres, par exemple `?type=animal&id=nayla&grandeur=weight&depuis=...&jusqua=...&pas=jour` |
| `POST /api/alertes/<id>/prise-en-charge` | prend en charge une alerte ouverte, corps `{"by": "camille"}` |
| `POST /api/alertes/<id>/resolution` | résout une alerte, corps `{"by": "camille"}` |
| `GET /api/surveillance/profils/<type>/<id>` | les plages normales d'un sujet, avec `enclosure` ou `animal` comme type, en minuscules ou en capitales |
| `PUT /api/surveillance/profils/<type>/<id>/plages/<grandeur>` | règle une plage, corps `{"min": 18, "max": 23, "tolerance": 0.5, "minDurationSeconds": 600}`. La grandeur vaut `water_temperature`, `weight` ou `door_state` |
| `DELETE /api/surveillance/profils/<type>/<id>/plages/<grandeur>` | retire une plage |
| `GET` et `POST /api/registre/enclos` | liste et création des enclos, type `terrestrial`, `aquatic` ou `aviary` |
| `POST /api/registre/enclos/<id>/soigneurs` | affecte un soigneur, corps `{"keeperId": "camille"}` |
| `DELETE /api/registre/enclos/<id>/soigneurs/<keeperId>` | retire l'affectation |
| `GET` et `POST /api/registre/animaux` | liste et arrivée d'un animal, avec son premier enclos |
| `GET /api/registre/animaux/<id>` | la fiche d'un animal, son enclos actuel et l'historique de ses transferts |
| `POST /api/registre/animaux/<id>/transferts` | change l'animal d'enclos, corps `{"enclosureId": "..."}` |
| `GET`, `POST`, `PUT`, `DELETE /api/registre/capteurs` | les capteurs installés et le sujet de chacun, avec `expectedIntervalSeconds` (300 par défaut) et `installedAt`. Chaque changement republie l'association pour la télémétrie |
| `GET /api/soins/observations` | les observations d'un animal (`animal=<id>`) ou des animaux d'un enclos (`enclos=<id>`), de la plus récente à la plus ancienne. Période facultative `du` et `au`, en ISO 8601 |
| `POST /api/soins/observations` | note une observation, corps `{"animalId": "nayla", "author": "camille", "text": "...", "flagged": false}`. Avec `"flagged": true`, elle est aussitôt signalée au vétérinaire |
| `POST /api/soins/observations/<id>/signalement` | signale après coup une observation, corps `{"by": "camille"}`. Une observation ne se signale qu'une fois |
| `GET` et `POST /api/soins/repas` | les repas, avec les mêmes filtres, et la saisie d'un repas : `{"animalId": "nayla", "author": "camille", "food": "poisson", "quantityGrams": 400, "eaten": "PARTLY"}`. `eaten` vaut `ALL`, `PARTLY` ou `NOTHING` |
| `GET /api/dossier-medical/animaux/<id>` | le dossier médical : consultations, traitements en cours et terminés, observations signalées, journal |
| `GET /api/dossier-medical/animaux/<id>/journal` | le journal des modifications, de la plus récente à la plus ancienne |
| `POST /api/dossier-medical/animaux/<id>/consultations` | ajoute une consultation, corps `{"veterinarian": "...", "diagnosis": "...", "notes": "..."}` |
| `POST /api/dossier-medical/animaux/<id>/traitements` | prescrit un traitement, corps `{"prescribedBy": "...", "name": "...", "dosage": "...", "plannedEndDate": "2026-11-01"}`. `consultationId` et `startDate` sont facultatifs |
| `POST /api/dossier-medical/animaux/<id>/traitements/<traitement>/cloture` | clôture un traitement, corps `{"by": "..."}`, une seule fois |

Les erreurs reviennent en JSON `{"erreur": "..."}` : 400 pour une saisie invalide, 404 pour un
animal ou un enclos inconnu, 409 pour un conflit, par exemple une observation déjà signalée, ou un
dossier médical modifié par quelqu'un d'autre au même moment.

Par exemple, pour signaler une observation au vétérinaire puis la retrouver dans le dossier de
Nayla :

```bash
curl -X POST http://localhost/api/soins/observations \
  -H "Content-Type: application/json" \
  -d '{"animalId": "nayla", "author": "camille", "text": "Nayla boite et a peu mangé", "flagged": true}'
curl http://localhost/api/dossier-medical/animaux/nayla
```

Pour prendre en charge la dernière alerte active :

```bash
curl "http://localhost/api/alertes?statut=ACTIVE"
curl -X POST http://localhost/api/alertes/<id>/prise-en-charge \
  -H "Content-Type: application/json" -d '{"by": "camille"}'
```

### Repartir de zéro

```bash
docker compose down -v
```

Cette commande arrête tout et supprime aussi les volumes : les bases des mesures et du backend,
et les données d'EMQX avec ses comptes. Tout est recréé au prochain `docker compose up`, avec les
données de démonstration. Sans `-v`, `docker compose down` garde les données.

### Tests

```bash
(cd telemetrie && npm ci && npm test)
(cd backend && ./mvnw test)
npx -y @asyncapi/cli@6.2.0 validate contrats/asyncapi.yaml --fail-severity=warn
```

La CI lance les mêmes tests et la même validation, plus le build des deux applis, à chaque push
sur main et sur chaque PR.
