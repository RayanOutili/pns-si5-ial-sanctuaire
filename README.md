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

Les capteurs publient leurs mesures en MQTT sur un broker EMQX, chacun dans le format de son
fabricant. Un service de télémétrie les traduit, les vérifie, les enregistre dans sa propre base
et les republie propres pour le backend. Le backend Spring Boot, un monolithe modulaire, applique
les règles d'alerte, garde les soins et les dossiers médicaux, et expose son API derrière la
gateway Traefik. Le front Angular a un espace par persona, mis à jour en direct.

Ce qui est construit : la télémétrie avec sept modèles de capteur (sonde de bassin, balance,
capteur de porte, station climat, puce thermique, balise de présence et collier GPS), le Registre
(enclos, animaux, affectations, soigneurs, capteurs), la Surveillance (plages normales, alertes,
prise en charge, capteurs muets, télémétrie muette, porte restée ouverte, flux en direct), les Soins
quotidiens (observations, repas), le Dossier médical (consultations, traitements, observations
signalées, journal), les trois espaces du front, et un scénario de démonstration qui fait vivre
tous les capteurs.

## Ce qui n'est pas développé, ou pas comme prévu

| Partie | Où on en est | Ce qu'il y a à la place |
|---|---|---|
| Authentification et rôles | pas développée. L'API n'a aucune authentification, dossier médical compris | chaque espace du front signe avec une identité de démonstration, `camille` pour la soigneuse. Voir l'[ADR 0015](docs/adr/0015-pas-de-serveur-d-identite.md) et le risque 2 de la [FMEA](docs/risques.md) |
| Notifications hors des écrans (SMS, courriel) | pas développées | les alertes arrivent en direct sur les écrans ouverts, et Hulotte s'inquiète ou s'endort dans le bandeau. C'est le risque le plus haut de la FMEA |
| Indicateurs de la direction sur plusieurs mois (incidents par semaine, occupation sur 12 mois) | pas développés | les séries agrégées par jour existent sur `/api/series`, la vue direction montre l'état du jour |
| Saisie du Registre depuis le front (enclos, animaux, capteurs, affectations) | pas développée | tout se fait par l'API `/api/registre` |
| Événement `AnimalTransféré` | pas émis | un transfert passe par l'API du Registre, et l'historique d'un animal garde ses enclos |
| Position GPS | pas comme prévu : le collier publie lui-même en MQTT au lieu d'interroger l'API du fabricant toutes les 15 minutes | voir l'[ADR 0014](docs/adr/0014-position-gps-poussee-par-le-collier.md). Il n'y a pas de périmètre GPS par enclos, la présence vient d'une balise captée par la passerelle de l'enclos |
| Compteur de passage d'un enclos collectif | remplacé par la balise de présence de chaque animal | une absence de plus de 10 minutes ouvre une alerte |
| Capteurs réels | simulés | chaque simulateur publie au format de son fabricant, avec le compte de son capteur et la garantie de livraison de sa donnée. Le scénario suit l'heure de la journée avec un peu de bruit |
| Tests d'intégration avec de vrais EMQX et bases, tests du front | pas développés | tests unitaires et de contrats, règles ArchUnit, build du front, et les essais de ce README sur la pile lancée |
| Déploiement sécurisé (TLS sur MQTT, mots de passe générés) | pas développé | comptes et droits par topic, ports internes liés à la machine locale |

## La documentation

| Document | Ce qu'on y trouve |
|---|---|
| [Domaines](docs/domaines.md) | les données, les fonctionnalités, le langage commun, les sous-domaines, la context map, le modèle de chaque contexte et une domain story par persona |
| [Architecture](docs/architecture.md) | les vues C4, les échanges et leurs garanties, l'intérieur du backend et de la télémétrie, le front et la stack |
| [Décisions](docs/adr/README.md) | les ADR, avec les alternatives écartées |
| [Risques](docs/risques.md) | la FMEA et le Bowtie |
| [CI/CD](docs/ci-cd.md) | les tests, le build, la validation des contrats et la façon de travailler avec git |
| [Structure du code](docs/structure-code.md) | l'organisation du répo et de chaque application |
| [AsyncAPI](contrats/asyncapi.yaml) | les topics MQTT, leurs messages et leurs garanties |

## Lancer le projet

Il ne faut que Docker.

```bash
docker compose up --build
```

Le premier lancement est long, le temps de télécharger les images et les dépendances. Une fois
le backend démarré, le service `simulateurs` fait vivre tous les capteurs du bassin des loutres,
et le front se remplit tout seul. Il n'y a rien d'autre à lancer.

| Service | Adresse | Accessible depuis |
|---|---|---|
| Front, via Traefik | http://localhost, puis les espaces `/soigneur`, `/veterinaire` et `/direction` | tout le réseau |
| API du backend, via Traefik | http://localhost/api/sante | tout le réseau |
| Broker MQTT (EMQX) | localhost:1883, avec un compte | tout le réseau |
| Ms télémétrie | http://localhost:3000/sante, `/rejets`, `/series` et `/series/derniere` | cette machine seulement |
| Dashboard EMQX | http://localhost:18083 (admin / public par défaut) | cette machine seulement |
| Base des mesures (TimescaleDB) | localhost:5433 | cette machine seulement |
| Base du backend (PostgreSQL) | localhost:5432 | cette machine seulement |

Le backend et le front n'ont pas de port à eux, on les joint par Traefik sur le port 80. Les ports
80, 1883, 3000, 5432, 5433 et 18083 doivent être libres. Pour travailler sur le front avec Node,
`cd frontend && npm ci && npm start` le sert sur http://localhost:4200 et envoie `/api` vers
Traefik.

## Vérifier les choix d'architecture

Chaque choix se voit sur la pile lancée. Les commandes sont détaillées plus bas.

| Choix | Ce qu'on fait | Ce qu'on voit |
|---|---|---|
| La télémétrie traduit chaque format de fabricant ([ADR 0001](docs/adr/0001-telemetrie-en-service-a-part.md)) | `docker compose logs simulateurs` puis `curl "http://localhost/api/series/derniere?type=enclosure&id=bassin-loutres"` | sept formats différents à l'entrée, des mesures toutes au même format à la sortie |
| Une station envoie deux grandeurs, chacune devient un canal ([ADR 0013](docs/adr/0013-capteurs-a-plusieurs-grandeurs.md)) | `curl http://localhost/api/registre/capteurs` | `h5-t` et `h5-h` pour la station, `g8-lat` et `g8-lon` pour le collier, et deux jauges dans l'espace soigneur |
| Une mesure acceptée n'est pas perdue quand le backend s'arrête ([ADR 0003](docs/adr/0003-outbox-pour-publier-les-mesures.md)) | arrêter le backend, provoquer une pesée trop basse, le redémarrer (voir [plus bas](#essayer-un-arrêt-du-backend)) | l'alerte s'ouvre au redémarrage, avec la date de la pesée |
| Une valeur impossible n'est pas jetée ([ADR 0007](docs/adr/0007-mesures-suspectes-plutot-que-rejetees.md)) | `docker compose run --rm simulateurs node sonde-bassin.js --absurde` | une alerte « à vérifier sur place », et la valeur absente des courbes |
| Un point GPS douteux est rejeté avec sa raison | `docker compose run --rm simulateurs node collier-gps.js --sans-fix` puis `curl "http://localhost:3000/rejets?limite=1"` | le message brut et « sans point fiable (2 satellites) » |
| Le silence devient une alerte ([ADR 0008](docs/adr/0008-battement-de-coeur-et-silence-par-capteur.md)) | `docker compose stop telemetry` | au bout de 90 secondes, l'alerte « télémétrie muette » et Hulotte qui s'endort sur les trois écrans |
| Un capteur ne publie que sous son identifiant ([ADR 0012](docs/adr/0012-comptes-et-droits-sur-le-broker.md)) | `docker compose run --rm -e MQTT_USERNAME=t7 -e MQTT_PASSWORD=t7-demo simulateurs node balance.js --poids 7.4` | le broker ignore la pesée, aucune alerte, le poids de Nayla ne change pas |
| Les alertes sont poussées aux écrans ([ADR 0010](docs/adr/0010-flux-sse-plutot-que-websocket.md)) | `curl -N http://localhost/api/alertes/flux`, puis provoquer une alerte | un événement `alerte` à chaque ouverture, prise en charge ou fermeture, et l'écran qui change sans recharger |
| Les modules restent séparés ([ADR 0009](docs/adr/0009-hexagonal-pour-le-coeur-couches-pour-le-support.md)) | `(cd backend && ./mvnw test -Dtest=ArchitectureTest)`, avec Java 21 | les sept règles ArchUnit, qui tournent aussi dans la CI |
| Une seule porte d'entrée web | `curl http://localhost:8080/api/sante` | refusé, le backend ne se joint que par Traefik |

## Réglages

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
| `b12` | `b12-demo` | la balance de Nayla |
| `p3` | `p3-demo` | le capteur de porte du bassin |
| `h5` | `h5-demo` | la station climat de l'abri |
| `c21` | `c21-demo` | la puce thermique de Nayla |
| `bl1`, `bl2` | `bl1-demo`, `bl2-demo` | les balises de Nayla et d'Oscar |
| `g8` | `g8-demo` | le collier GPS d'Oscar |

Un capteur ne peut publier que sous son propre identifiant, et un message refusé par le broker
est ignoré sans erreur. Ces mots de passe sont ceux de la démonstration, à ne pas réutiliser.

## La démo

Le registre de démonstration contient le bassin des loutres, les loutres Nayla et
Oscar, et la soigneuse `camille`. Le service `simulateurs` fait vivre leurs capteurs, chacun au
format de son fabricant et avec sa garantie de livraison :

| Capteur | Identifiant | Sujet | Rythme du scénario | Plage normale |
|---|---|---|---|---|
| Sonde de bassin | `t7` | eau du bassin | 15 s | 18 à 23 °C, tolérance 0,5 °C |
| Station climat | `h5`, canaux `h5-t` et `h5-h` | air de l'abri | 30 s | 8 à 28 °C et 40 à 85 %, pendant 10 min |
| Capteur de porte | `p3` | porte du bassin | ouverte 3 min toutes les 30 min | fermée, une ouverture de plus de 15 min ouvre une alerte |
| Balance | `b12` | poids de Nayla | 30 s | 8 à 12 kg, tolérance 200 g |
| Puce thermique | `c21` | température de Nayla | 60 s | 37,5 à 39,5 °C, pendant 5 min |
| Balises | `bl1`, `bl2` | présence de Nayla et d'Oscar | 30 s | captée, une absence de plus de 10 min ouvre une alerte |
| Collier GPS | `g8`, canaux `g8-lat` et `g8-lon` | position d'Oscar | 30 s | aucune |

L'eau et l'air suivent l'heure de la journée avec un peu de bruit, le poids bouge de quelques
grammes, et Oscar se promène à quelques mètres du bassin. Le scénario reste toujours dans les
plages normales : les alertes viennent de ce qu'on provoque à la main.

## Provoquer une alerte

Chaque capteur a son simulateur, qu'on lance dans l'image des simulateurs, sans rien installer :

```bash
docker compose run --rm simulateurs node sonde-bassin.js --pic
```

Le scénario continue d'envoyer des valeurs normales, donc une alerte de seuil se referme toute
seule à la mesure suivante, ce qui montre aussi la tolérance. Pour qu'elle reste ouverte, on
laisse le capteur au simulateur manuel avec `SCENARIO_SANS`, puis on remet le scénario complet :

```bash
SCENARIO_SANS=t7 docker compose up -d simulateurs
docker compose up -d simulateurs
```

| Commande, après `docker compose run --rm simulateurs` | Ce qui se passe |
|---|---|
| `node sonde-bassin.js --pic` | une mesure à 24,8 °C, une alerte s'ouvre pour l'eau du bassin |
| `node sonde-bassin.js --valeur 20` après un pic | l'alerte se ferme toute seule, 20 °C est de nouveau dans la plage avec la tolérance |
| `node sonde-bassin.js --absurde` | 150 °C dépasse ce que la sonde mesure (-20 à 100 °C) : mesure suspecte, hors des courbes, et alerte « à vérifier sur place » qui ne se ferme qu'à la main |
| `node balance.js --poids 7.4` | alerte de poids pour Nayla, `--poids 9.5` la referme |
| `node balance.js --poids 500` | 500 kg dépasse la plage de la balance (0 à 300 kg), donc mesure suspecte |
| `node station-climat.js --temp 31` | air trop chaud, l'alerte s'ouvre si l'écart dure 10 minutes, avec `SCENARIO_SANS=h5` |
| `node puce-thermique.js --temp 40.5` | fièvre de Nayla, l'alerte s'ouvre si elle dure 5 minutes, avec `SCENARIO_SANS=c21` et une lecture par minute |
| `node balise.js --absent` | Oscar n'est plus capté, l'alerte « absent de son enclos » s'ouvre au bout de 10 minutes, avec `SCENARIO_SANS=bl2` |
| `node collier-gps.js --sans-fix` | un point pris avec 2 satellites, rejeté et visible sur `GET /rejets` |
| `node porte.js --ouvrir` puis `--fermer` | la porte du bassin s'ouvre puis se ferme |

Les options des simulateurs sont en tête de chaque fichier du dossier `simulateurs`. Deux mesures
du même capteur datées de la même seconde sont prises pour un doublon.

### Essayer le silence

Les alertes de silence se lisent comme les autres, avec `GET /api/alertes?statut=ACTIVE`.

1. `SCENARIO_SANS=t7 docker compose up -d simulateurs` : la sonde `t7` se tait. Environ 90
   secondes plus tard (fréquence attendue de 30 secondes, fois 3), plus une vérification de 15
   secondes au plus, une alerte `SENSOR_SILENT` s'ouvre pour `t7`.
2. `docker compose up -d simulateurs` : la sonde reparle et l'alerte se ferme toute seule.
3. `docker compose stop telemetry` : au bout d'environ 90 secondes, une alerte `TELEMETRY_SILENT`
   s'ouvre et Hulotte s'endort. Pendant qu'elle est ouverte, aucune alerte de capteur muet ne
   s'ouvre.
4. `docker compose start telemetry` : le premier battement part 30 secondes après le démarrage,
   puis l'alerte se ferme toute seule.

Le dernier battement est gardé en mémoire par le backend. Après un redémarrage du backend, le
silence de la télémétrie se compte depuis le démarrage du backend.

### Essayer la porte restée ouverte

La porte du bassin doit rester fermée, et une porte ouverte plus de 15 minutes ouvre une alerte,
même si le capteur ne renvoie plus rien. Pour ne pas attendre, on raccourcit la durée.

1. `SCENARIO_SANS=p3 docker compose up -d simulateurs`
2. `curl -X PUT http://localhost/api/surveillance/profils/enclosure/bassin-loutres/plages/door_state -H 'Content-Type: application/json' -d '{"min":0,"max":0,"tolerance":0,"minDurationSeconds":45}'`
3. `docker compose run --rm simulateurs node porte.js --ouvrir`, puis ne plus rien envoyer.
4. Une quarantaine de secondes plus tard, plus une vérification de 15 secondes au plus, l'alerte
   apparaît d'elle-même dans l'espace soigneur.
5. `docker compose run --rm simulateurs node porte.js --fermer` la referme, et l'alerte se ferme
   toute seule. Remettre 900 secondes dans la plage et `docker compose up -d simulateurs`.

### Essayer un arrêt du backend

Une mesure acceptée par la télémétrie attend le backend dans le broker.

1. `SCENARIO_SANS=b12 docker compose up -d simulateurs`
2. `docker compose stop backend`
3. `docker compose run --rm simulateurs node balance.js --poids 7.4`
4. `docker compose start backend` : une fois le backend démarré, l'alerte de poids de Nayla
   s'ouvre, datée de la pesée.
5. `docker compose up -d simulateurs` : le scénario reprend la balance et l'alerte se ferme.

### Suivre une mesure

```bash
docker compose logs -f telemetry backend
docker exec sanctuaire-measurements-db psql -U telemetry -d measurements \
  -c "select recorded_at, device_id, subject_id, value, unit from measurements order by recorded_at desc limit 5"
docker exec sanctuaire-backend-db psql -U backend -d sanctuary \
  -c "select kind, status, subject_id, quantity, value, reason from monitoring.alert order by raised_at desc limit 5"
curl "http://localhost:3000/rejets?limite=5"
curl "http://localhost:3000/rejets?type=out_of_sensor_range"
```

Les séries de mesures se lisent sur la télémétrie, ou par le backend sur `/api/series`, avec des
dates à adapter :

```bash
curl "http://localhost:3000/series?type=enclosure&id=bassin-loutres&grandeur=water_temperature&depuis=2026-11-09&jusqua=2026-11-10&pas=heure"
curl "http://localhost:3000/series/derniere?type=animal&id=oscar"
```

Le paramètre `pas` vaut `brut` (fenêtre de 7 jours au plus), `heure` ou `jour`. Une réponse ne
dépasse jamais 5000 points, et les tranches sont alignées sur l'UTC.

`GET /rejets` liste les derniers messages capteurs que la télémétrie n'a pas transformés en
mesure, avec la raison. Le paramètre `type` prend `unreadable`, `unknown_sensor`,
`inconsistent` ou `out_of_sensor_range`, et `limite` va de 1 à 500 (50 par défaut).

Pour voir passer les mesures republiées pour le backend :

```bash
docker compose run --rm simulateurs node -e "const c=require('mqtt').connect('mqtt://emqx:1883',{username:'backend',password:'backend-demo'});c.subscribe(['evenements/mesures','evenements/mesures-suspectes']);c.on('message',(t,m)=>console.log(t,m.toString()))"
```

## L'API

Toutes les routes passent par Traefik, sur `http://localhost`. Elles n'ont pas d'authentification.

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
| `PUT /api/surveillance/profils/<type>/<id>/plages/<grandeur>` | règle une plage, corps `{"min": 18, "max": 23, "tolerance": 0.5, "minDurationSeconds": 600}`. La grandeur vaut `water_temperature`, `weight`, `door_state`, `air_temperature`, `air_humidity`, `body_temperature` ou `presence` |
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

## Repartir de zéro

```bash
docker compose down -v
```

Cette commande arrête tout et supprime aussi les volumes : les bases des mesures et du backend,
et les données d'EMQX avec ses comptes. Tout est recréé au prochain `docker compose up`, avec les
données de démonstration. Sans `-v`, `docker compose down` garde les données.

## Tests

Il faut Node 22 et Java 21 pour lancer les tests en dehors de Docker.

```bash
(cd telemetrie && npm ci && npm test)
(cd backend && ./mvnw test)
(cd frontend && npm ci && npm run build)
npx -y @asyncapi/cli@6.2.0 validate contrats/asyncapi.yaml --fail-severity=warn
```

La CI lance les mêmes tests, le même build et la même validation à chaque push sur main et sur
chaque pull request.
