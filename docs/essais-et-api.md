# Essais et API

Ce qui sert à manipuler la pile lancée, avec les réglages, les capteurs de la démo, la vérification
des choix d'architecture, les essais pas à pas et les routes de l'API. Le lancement est dans le [README](../README.md).

## Les réglages

Les mots de passe ont des valeurs par défaut pour le développement local. Pour les changer,
copier `.env.example` en `.env`, que docker compose lit tout seul.

| Variable | Valeur par défaut | Rôle |
|---|---|---|
| `MEASUREMENTS_DB_NAME`, `MEASUREMENTS_DB_USER`, `MEASUREMENTS_DB_PASSWORD` | `measurements`, `telemetry`, `telemetry` | base des mesures de la télémétrie |
| `BACKEND_DB_NAME`, `BACKEND_DB_USER`, `BACKEND_DB_PASSWORD` | `sanctuary`, `backend`, `backend` | base du backend |
| `MQTT_TELEMETRY_USER`, `MQTT_TELEMETRY_PASSWORD` | `telemetry`, `telemetrie-demo` | compte MQTT de la télémétrie |
| `MQTT_BACKEND_USER`, `MQTT_BACKEND_PASSWORD` | `backend`, `backend-demo` | compte MQTT du backend |
| `JWT_SECRET` | un secret de démonstration | clé qui signe les jetons de connexion |
| `JWT_ACCESS_EXPIRATION`, `JWT_REFRESH_EXPIRATION` | 15 minutes et une semaine, en millisecondes | durée du jeton et du jeton de renouvellement |

La télémétrie lit aussi `HEARTBEAT_INTERVAL_SECONDS`, l'intervalle de son battement de cœur
(30 secondes par défaut). `docker-compose.yml` ne la transmet pas, et pour la changer, il faut
l'ajouter à la section `environment` du service `telemetry`. Le backend lit de la même façon trois
propriétés de `application.yml`.

| Propriété | Valeur par défaut | Rôle |
|---|---|---|
| `monitoring.silence.telemetry-delay-seconds` | 90 | silence de la télémétrie avant l'alerte |
| `monitoring.silence.sensor-factor` | 3 | un capteur est muet au-delà de ce nombre de fois sa fréquence attendue |
| `monitoring.silence.check-delay-ms` | 15000 | pause entre deux vérifications du silence |

Chaque client se connecte au broker avec un compte, déclaré dans `emqx/utilisateurs.csv`, et ses
droits sont dans `emqx/droits.conf`. Les comptes MQTT d'un service doivent être changés à la fois
dans `.env` et dans `emqx/utilisateurs.csv`. Comme le broker n'importe que les comptes qui
n'existent pas encore, un mot de passe modifié pour un compte existant demande de repartir de
zéro avec `docker compose down -v`.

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

## Les capteurs de la démo

Le registre de démonstration contient le bassin des loutres, les loutres Nayla et
Oscar, et la soigneuse `camille`. Le service `simulateurs` fait vivre leurs capteurs, chacun au
format de son fabricant et avec sa garantie de livraison.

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
plages normales, et les alertes viennent de ce qu'on provoque à la main.

## Se connecter en ligne de commande

Les essais qui touchent à l'API demandent un compte du bon rôle. On se connecte avec les trois
comptes de démonstration, et on garde le cookie de chacun dans un fichier.

```bash
curl -s -c camille.txt -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '{"username":"camille","password":"refuge"}'
curl -s -c veto.txt -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '{"username":"martin","password":"refuge"}'
curl -s -c direction.txt -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '{"username":"claire","password":"refuge"}'
```

`-b camille.txt` envoie ensuite la requête au nom de la soigneuse, `-b veto.txt` au nom du
vétérinaire et `-b direction.txt` au nom de la direction. Le jeton dure 15 minutes, on relance ces
trois commandes quand les routes répondent 401.

## Vérifier les choix d'architecture

Chaque décision importante se voit sur la pile lancée. Les commandes `curl` vers `/api` renvoient le
cookie du compte direction, créé plus haut.

| Choix | Ce qu'on fait | Ce qu'on doit voir |
|---|---|---|
| La télémétrie traduit le format de chaque fabricant ([ADR 0001](adr/0001-telemetrie-en-service-a-part.md)) | `docker compose logs simulateurs`, puis `curl -b direction.txt "http://localhost/api/series/derniere?type=enclosure&id=bassin-loutres"` | sept formats différents en entrée, des mesures toutes au même format en sortie |
| Un capteur qui mesure deux grandeurs donne deux canaux ([ADR 0013](adr/0013-capteurs-a-plusieurs-grandeurs.md)) | `curl -b direction.txt http://localhost/api/registre/capteurs` | `h5-t` et `h5-h` pour la station climat, `g8-lat` et `g8-lon` pour le collier |
| Une mesure acceptée n'est pas perdue si le backend s'arrête ([ADR 0003](adr/0003-outbox-pour-publier-les-mesures.md)) | l'[essai de l'arrêt du backend](#essayer-un-arrêt-du-backend) | l'alerte s'ouvre au redémarrage, datée de la pesée |
| Une valeur impossible n'est pas jetée ([ADR 0007](adr/0007-mesures-suspectes-plutot-que-rejetees.md)) | `docker compose run --rm simulateurs node sonde-bassin.js --absurde` | une alerte « à vérifier sur place », et rien dans les courbes |
| Un point GPS douteux est rejeté avec sa raison | `docker compose run --rm simulateurs node collier-gps.js --sans-fix`, puis `curl "http://localhost:3000/rejets?limite=1"` | le message brut, avec « sans point fiable (2 satellites) » |
| Le silence devient une alerte ([ADR 0008](adr/0008-battement-de-coeur-et-silence-par-capteur.md)) | `docker compose stop telemetry`, attendre deux minutes, puis `docker compose start telemetry` | l'alerte « télémétrie muette », et Hulotte endormie sur les trois écrans |
| Un capteur ne publie que sous son identifiant ([ADR 0012](adr/0012-comptes-et-droits-sur-le-broker.md)) | `docker compose run --rm -e MQTT_USERNAME=t7 -e MQTT_PASSWORD=t7-demo simulateurs node balance.js --poids 7.4` | le broker ignore la pesée, aucune alerte |
| Les alertes arrivent en direct ([ADR 0010](adr/0010-flux-sse-plutot-que-websocket.md)) | `curl -N -b direction.txt http://localhost/api/alertes/flux` dans un terminal, puis provoquer une alerte | un événement à chaque changement, et l'écran qui se met à jour sans recharger |
| Les modules restent séparés ([ADR 0009](adr/0009-hexagonal-pour-le-coeur-couches-pour-le-support.md)) | `(cd backend && ./mvnw test -Dtest=ArchitectureTest)`, avec Java 21 | les règles ArchUnit au vert, elles tournent aussi dans la CI |
| Chaque persona n'accède qu'à ce qui le concerne | `curl -b direction.txt -o /dev/null -w '%{http_code}\n' http://localhost/api/registre/capteurs`, puis la même commande sur `/api/dossier-medical/animaux/nayla` | 200 pour le registre, 401 pour le dossier médical, réservé au vétérinaire |
| Le web n'a qu'une porte d'entrée | `curl http://localhost:8080/api/sante` | connexion refusée, le backend ne se joint que par Traefik |

## Provoquer une alerte

Le scénario de démonstration reste dans les plages normales. Pour voir une alerte, on lance un
simulateur à la main dans l'image des simulateurs, sans rien installer.

```bash
docker compose run --rm simulateurs node sonde-bassin.js --pic
```

| Commande, après `docker compose run --rm simulateurs` | Ce qui se passe |
|---|---|
| `node sonde-bassin.js --pic` | l'eau passe à 24,8 °C et une alerte s'ouvre, puis se referme à la mesure normale suivante |
| `node balance.js --poids 7.4` | alerte de poids pour Nayla |
| `node sonde-bassin.js --absurde` | 150 °C, mesure suspecte et alerte « à vérifier sur place », à fermer à la main |
| `node balise.js --absent` | Oscar n'est plus capté, l'alerte s'ouvre au bout de 10 minutes |
| `node puce-thermique.js --temp 40.5` | fièvre de Nayla, l'alerte s'ouvre si elle dure 5 minutes |
| `node porte.js --ouvrir` | la porte du bassin s'ouvre, l'alerte part au bout de 15 minutes |

Comme le scénario continue d'envoyer des valeurs normales, une alerte qui doit durer demande de lui
retirer le capteur, par exemple `SCENARIO_SANS=bl2 docker compose up -d simulateurs`. On remet le
scénario complet avec `docker compose up -d simulateurs`.

## Les essais pas à pas

### Essayer le silence

Les alertes de silence se lisent comme les autres, avec `GET /api/alertes?statut=ACTIVE`.

1. `SCENARIO_SANS=t7 docker compose up -d simulateurs` et la sonde `t7` se tait. Environ 90
   secondes plus tard (fréquence attendue de 30 secondes, fois 3), plus une vérification de 15
   secondes au plus, une alerte `SENSOR_SILENT` s'ouvre pour `t7`.
2. `docker compose up -d simulateurs` fait reparler la sonde, puis l'alerte se ferme toute seule.
3. `docker compose stop telemetry` et au bout d'environ 90 secondes, une alerte `TELEMETRY_SILENT`
   s'ouvre et Hulotte s'endort. Pendant qu'elle est ouverte, aucune alerte de capteur muet ne
   s'ouvre.
4. `docker compose start telemetry` et le premier battement part 30 secondes après le démarrage,
   puis l'alerte se ferme toute seule.

Le dernier battement est gardé en mémoire par le backend. Après un redémarrage du backend, le
silence de la télémétrie se compte depuis le démarrage du backend.

### Essayer la porte restée ouverte

La porte du bassin doit rester fermée, et une porte ouverte plus de 15 minutes ouvre une alerte,
même si le capteur ne renvoie plus rien. Pour ne pas attendre, on raccourcit la durée.

1. `SCENARIO_SANS=p3 docker compose up -d simulateurs`
2. `curl -b veto.txt -X PUT http://localhost/api/surveillance/profils/enclosure/bassin-loutres/plages/door_state -H 'Content-Type: application/json' -d '{"min":0,"max":0,"tolerance":0,"minDurationSeconds":45}'`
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
4. `docker compose start backend` et une fois le backend démarré, l'alerte de poids de Nayla
   s'ouvre, datée de la pesée.
5. `docker compose up -d simulateurs` rend la balance au scénario, puis l'alerte se ferme.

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
dates à adapter.

```bash
curl "http://localhost:3000/series?type=enclosure&id=bassin-loutres&grandeur=water_temperature&depuis=2026-11-09&jusqua=2026-11-10&pas=heure"
curl "http://localhost:3000/series/derniere?type=animal&id=oscar"
```

Le paramètre `pas` vaut `brut` (fenêtre de 7 jours au plus), `heure` ou `jour`. Une réponse ne
dépasse jamais 5000 points, et les tranches sont alignées sur l'UTC.

`GET /rejets` liste les derniers messages capteurs que la télémétrie n'a pas transformés en
mesure, avec la raison. Le paramètre `type` prend `unreadable`, `unknown_sensor`,
`inconsistent` ou `out_of_sensor_range`, et `limite` va de 1 à 500 (50 par défaut).

Pour voir passer les mesures republiées pour le backend.

```bash
docker compose run --rm simulateurs node -e "const c=require('mqtt').connect('mqtt://emqx:1883',{username:'backend',password:'backend-demo'});c.subscribe(['evenements/mesures','evenements/mesures-suspectes']);c.on('message',(t,m)=>console.log(t,m.toString()))"
```

## Les routes de l'API

Toutes les routes passent par Traefik, sur `http://localhost`. À part `/api/sante` et l'inscription,
la connexion, le renouvellement et la déconnexion, elles demandent le cookie `accessToken` posé à la
connexion, ou le même jeton dans un en-tête `Authorization: Bearer`. Sans jeton valable, ou avec
un rôle qui n'a pas accès, la réponse est 401.

| Routes | Rôles qui y ont accès |
|---|---|
| `/api/registre` | les trois |
| `/api/soins` | soigneur |
| `/api/dossier-medical` | vétérinaire |
| `/api/surveillance/profils` | soigneur et vétérinaire |
| `/api/auth/users` | direction |
| les autres, dont les alertes, le flux et les séries | tout compte connecté |


| Route | Ce qu'elle fait |
|---|---|
| `GET /api/sante` | l'état du backend |
| `POST /api/auth/register` | crée un compte, corps `{"username": "...", "password": "...", "role": "SOIGNEUR"}`. Le rôle vaut `SOIGNEUR`, `VETERINAIRE` ou `DIRECTION`, soigneur s'il manque |
| `POST /api/auth/login` | se connecte avec le même corps sans le rôle, et pose les cookies `accessToken` et `refreshToken` |
| `POST /api/auth/refresh` et `POST /api/auth/logout` | renouvelle le jeton à partir du cookie `refreshToken`, ou efface les deux cookies |
| `GET /api/auth/me` | le compte connecté et son rôle |
| `GET /api/auth/users` et `PATCH /api/auth/users/<nom>/role` | les comptes, et le changement de rôle d'un autre compte, corps `{"role": "VETERINAIRE"}` |
| `GET /api/alertes` | les alertes, de la plus récente à la plus ancienne. Filtres `enclos=<id>` (l'enclos et les animaux qui y vivent) et `statut=ACTIVE`, `OPEN`, `ACKNOWLEDGED` ou `RESOLVED` (`ACTIVE` regroupe les deux premiers) |
| `GET /api/alertes/flux` | le flux en direct des alertes, un événement `alerte` avec l'identifiant et le statut à chaque ouverture, prise en charge ou fermeture. À essayer avec `curl -N -b direction.txt http://localhost/api/alertes/flux` |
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
| `GET` et `POST /api/soins/repas` | les repas, avec les mêmes filtres, et la saisie d'un repas avec `{"animalId": "nayla", "author": "camille", "food": "poisson", "quantityGrams": 400, "eaten": "PARTLY"}`. `eaten` vaut `ALL`, `PARTLY` ou `NOTHING` |
| `GET /api/dossier-medical/animaux/<id>` | le dossier médical avec ses consultations, traitements en cours et terminés, observations signalées, journal |
| `GET /api/dossier-medical/animaux/<id>/journal` | le journal des modifications, de la plus récente à la plus ancienne |
| `POST /api/dossier-medical/animaux/<id>/consultations` | ajoute une consultation, corps `{"veterinarian": "...", "diagnosis": "...", "notes": "..."}` |
| `POST /api/dossier-medical/animaux/<id>/traitements` | prescrit un traitement, corps `{"prescribedBy": "...", "name": "...", "dosage": "...", "plannedEndDate": "2026-11-01"}`. `consultationId` et `startDate` sont facultatifs |
| `POST /api/dossier-medical/animaux/<id>/traitements/<traitement>/cloture` | clôture un traitement, corps `{"by": "..."}`, une seule fois |

Les erreurs reviennent en JSON `{"erreur": "..."}`, avec 400 pour une saisie invalide, 404 pour un
animal ou un enclos inconnu, 409 pour un conflit, par exemple une observation déjà signalée, ou un
dossier médical modifié par quelqu'un d'autre au même moment.

Par exemple, pour signaler une observation au vétérinaire puis la retrouver dans le dossier de
Nayla.

```bash
curl -b camille.txt -X POST http://localhost/api/soins/observations \
  -H "Content-Type: application/json" \
  -d '{"animalId": "nayla", "author": "camille", "text": "Nayla boite et a peu mangé", "flagged": true}'
curl -b veto.txt http://localhost/api/dossier-medical/animaux/nayla
```

Pour prendre en charge la dernière alerte active.

```bash
curl -b camille.txt "http://localhost/api/alertes?statut=ACTIVE"
curl -b camille.txt -X POST http://localhost/api/alertes/<id>/prise-en-charge \
  -H "Content-Type: application/json" -d '{"by": "camille"}'
```
