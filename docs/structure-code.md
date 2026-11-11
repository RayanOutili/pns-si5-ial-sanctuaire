# Structure du code

## Le répo

```
frontend/           front Angular, servi par nginx dans son image Docker
backend/            backend Spring Boot, un paquet par bounded context
telemetrie/         ms de télémétrie NestJS
contrats/           format des messages échangés, en JSON Schema, et description des topics en AsyncAPI
emqx/               configuration du broker : comptes, droits par topic
simulateurs/        faux capteurs pour la démo et les tests à la main
docs/               documentation
.github/workflows/  CI
docker-compose.yml  tous les services, lancés en une commande
.env.example        valeurs par défaut des mots de passe, à copier en .env pour les changer
.dockerignore       ce que les images Docker n'embarquent pas
```

Le code est écrit en anglais. Les topics MQTT, les routes d'API et les commentaires sont en
français, comme la documentation.

## La télémétrie

Un dossier par étape du pipeline, avec les tests à côté du code qu'ils vérifient.

```
telemetrie/src/
  main.ts            démarrage du ms
  app.module.ts      assemblage des modules
  mqtt/              connexions au broker
    mqtt.service.ts      connexion des capteurs en session persistante, pause et reprise,
                         et connexion à part pour publier, qui jette un message de QoS 0
                         envoyé hors connexion
    mqtt-credentials.ts  compte du ms, commun aux trois connexions
    topic-matches.ts     correspondance d'un topic avec un filtre MQTT
  ingestion/         réception d'un message brut et enchaînement des étapes
    ingestion.service.ts             traduire, vérifier, rattacher, enregistrer
    rejected-message.error.ts        les quatre types de rejet
    rejected-messages.controller.ts  GET /rejets
    measurement.ts                   la mesure dans le format commun
    translators/       un traducteur par modèle de capteur
      pool-probe.translator.ts         sonde de bassin
      scale.translator.ts              balance
      door.translator.ts               capteur de porte
      climate-station.translator.ts    station climat, deux canaux par message
      thermal-chip.translator.ts       puce thermique
      beacon.translator.ts             balise de présence
      gps-collar.translator.ts         collier GPS, deux canaux par message
      index.ts                         choix du traducteur et plage de mesure de chaque grandeur
    consistency/       rejet des valeurs et des dates incohérentes, repérage des valeurs hors plage
  registry/          annuaire des capteurs, rempli par les associations du Registre
  storage/           base des mesures
    measurement-record.entity.ts, measurement-store.service.ts        les mesures
    outbox-message.entity.ts, outbox-store.service.ts                 l'outbox
    series-store.service.ts                                           lecture brute et des agrégats
    rejected-message.entity.ts, rejected-message-store.service.ts     les messages rejetés
    storage.module.ts   connexion TypeORM et liste des migrations
    migrations/         une classe par évolution du schéma, numérotée, dont 30 jours de
                        mesures de démonstration pour Nayla et le bassin
  series/            l'historique des mesures, servi sur /series
    series.controller.ts   GET /series et GET /series/derniere
    series.service.ts      séries brutes ou agrégées, plafond de points
    series-query.ts        lecture et vérification des paramètres, messages d'erreur en français
  heartbeat/         battement de cœur de la télémétrie
    heartbeat.service.ts   publie sur evenements/telemetrie/vie à intervalle régulier
    heartbeat-message.ts   le message au format de contrats/telemetrie-vie.schema.json
  publishing/        republication
    measurement-message.ts, suspect-message.ts   les messages au format des contrats
    outbox-relay.service.ts                      le relais, qui publie l'outbox sur le broker
  contracts/         lecture et vérification des schémas du dossier contrats
  health/            contrôle de santé sur /sante
  config/            configuration lue dans l'environnement, dont HEARTBEAT_INTERVAL_SECONDS
```

Voici les migrations dans l'ordre.

| Fichier | Ce qu'elle fait |
|---|---|
| `1791122400000-MeasurementsTable.ts` | la table des mesures en hypertable TimescaleDB |
| `1791574200000-Outbox.ts` | la table de l'outbox |
| `1791576000000-RejectedMessages.ts` | la table des messages rejetés |
| `1791578400000-OutOfSensorRange.ts` | le type de rejet pour une valeur hors de la plage du capteur |
| `1791580800000-MeasurementAggregates.ts` | les agrégats continus `measurements_hourly` et `measurements_daily`, avec leurs politiques de rafraîchissement |

Elles se jouent toutes seules au démarrage du ms. Pour changer le schéma, on ajoute une nouvelle
classe de migration à la liste de `storage.module.ts`, sans modifier une migration déjà jouée.

Ajouter un modèle de capteur revient à ajouter un traducteur dans `translators/` et à
l'enregistrer dans `translators/index.ts` avec la plage de mesure de chacune de ses grandeurs.
Un traducteur rend une mesure, ou plusieurs quand le capteur en envoie plusieurs dans un même
message, une par canal. Si sa grandeur est
nouvelle, il faut aussi l'ajouter au type `Quantity` et aux enums des schémas du dossier
`contrats`. Le reste du pipeline ne change pas.

## Le backend

Un paquet par bounded context sous `sanctuary.backend`. Chaque module se découpe en couches,
plus ou moins détaillées selon son importance.

```
backend/src/main/java/sanctuary/backend/
  auth/              Authentification, contexte générique, en couches simples
    controller/        /api/auth : inscription, connexion, renouvellement, déconnexion,
                       compte connecté, comptes et rôles
    model/, repository/  compte, rôle et jeton de renouvellement, repositories Spring Data
    security/          filtre qui lit le jeton, jetons JWT, routes réservées par rôle
    service/           chargement d'un compte et jetons de renouvellement
  monitoring/        Surveillance, contexte cœur, en hexagonal
    domain/            modèle et règles, sans Spring ni JPA : alerte, plage normale, profil,
                       évaluateur, dépassement, évaluateur de silence
    application/       cas d'usage : évaluer une mesure, signaler une mesure suspecte,
                       prendre en charge ou résoudre une alerte, régler un profil, lister
                       les alertes, noter l'activité d'un capteur et le battement de la
                       télémétrie, vérifier le silence de la télémétrie et des capteurs,
                       ouvrir l'alerte d'un dépassement qui dure sans nouvelle mesure,
                       donner l'état de la télémétrie
    infrastructure/    adaptateurs
      persistence/       JPA, dont l'activité des capteurs
      mqtt/              écoute de evenements/mesures, evenements/mesures-suspectes et
                         evenements/telemetrie/vie
      memory/            le dernier battement de la télémétrie, gardé en mémoire
      scheduling/        les tâches planifiées du silence et des dépassements qui durent
    api/               contrôleurs REST : /api/alertes, /api/surveillance/profils et
                       /api/surveillance/telemetrie, et le flux /api/alertes/flux
  registry/          Registre, contexte support, plus simple
    domain/            entités enregistrées directement par JPA : enclos, animal, capteur
                       (avec sa fréquence attendue), affectations
    application/       enregistrer un animal, le transférer, affecter un soigneur, publier
                       les associations de capteurs, répondre aux autres modules
    infrastructure/    repositories Spring Data
    api/               contrôleurs REST : /api/registre/enclos, animaux et capteurs
  care/              Soins quotidiens, contexte cœur
    domain/            observation, repas, période, événement ObservationFlagged et ports,
                       sans Spring ni JPA
    application/       noter une observation ou un repas, signaler une observation, les
                       lister, vérifier l'animal auprès du Registre
    infrastructure/    persistence/ : adaptateurs JPA
    api/               contrôleurs REST : /api/soins/observations et /api/soins/repas
  medical/           Dossier médical, contexte cœur
    domain/            dossier (agrégat), consultation, traitement, observation signalée,
                       journal et port, sans Spring ni JPA
    application/       ajouter une consultation, prescrire et clôturer un traitement,
                       consulter le dossier, accueillir une observation signalée et l'écouteur
                       de l'événement des soins
    infrastructure/    persistence/ : adaptateurs JPA
    api/               contrôleurs REST : /api/dossier-medical/animaux/{id}
  history/           relais de l'historique des mesures vers la télémétrie
    api/               /api/series et /api/series/derniere
  shared/            ce que les modules partagent sans être un bounded context
    mqtt/              connexion au broker et compte du backend
    SchedulingConfig.java   active les tâches régulières
backend/src/main/resources/application.yml   configuration
backend/src/main/resources/db/migration/     migrations Flyway
backend/src/test/java/                       tests, dans les mêmes paquets que le code, et
                                             ArchitectureTest pour les règles du découpage
```

Dans la surveillance, le domaine ne dépend de rien. Il déclare ce dont il a besoin sous forme
d'interfaces, par exemple `AlertRepository`, et l'infrastructure les implémente avec JPA. Spring
branche les deux au démarrage. Les règles d'alerte se testent ainsi en quelques millisecondes,
sans démarrer Spring ni base.

Les soins quotidiens et le dossier médical suivent le même découpage. Leur domaine ne dépend
ni de Spring ni de JPA et se teste sans les démarrer. Les contextes support et génériques
restent plus simples. Ces règles ne restent pas qu'écrites, `ArchitectureTest` les vérifie avec
ArchUnit à chaque build.

Chaque module a son propre schéma dans la base du backend (`registry`, `monitoring`, `care` et
`medical`). Les comptes sont dans le schéma par défaut. Les migrations sont numérotées dans l'ordre et préfixées par le module concerné, par exemple
`V3__monitoring_schema.sql`.

| Migrations | Contenu |
|---|---|
| `V1`, `V3`, `V5`, `V6`, `V8`, `V10`, `V12` à `V14`, `V17` à `V22`, `V27` à `V29` | les schémas. Pour le Registre, enclos et capteurs (V1), animaux (V6), affectations des animaux (V8) et des soigneurs (V10), fréquence attendue et date d'installation des capteurs (V17). Pour la Surveillance, plages normales et alertes (V3), type d'alerte (V5), tolérance et dépassements (V12), prise en charge (V13), messages illisibles (V14), activité des capteurs (V18), types d'alerte de silence (V19), valeur gardée dans les dépassements (V22). Soins quotidiens (V20) et dossier médical (V21). Comptes (V27), jetons de renouvellement (V28) et rôles (V29) |
| `V2`, `V4`, `V7`, `V9`, `V11`, `V15`, `V16`, `V23` à `V26`, `V30` | les données de démonstration, avec le bassin des loutres et la sonde t7 (V2), la plage de l'eau (V4), les loutres Nayla et Oscar (V7 et V9), la soigneuse (V11), la balance et le capteur de porte (V15), la plage de poids de Nayla (V16), la porte du bassin qui doit rester fermée (V23), la station climat (V24), la puce thermique de Nayla (V25), les balises et le collier GPS (V26), chacun avec ses plages, et les trois comptes de démonstration (V30) |

Un module ne lit jamais les tables d'un autre. Il appelle le service que l'autre expose, ou
écoute ses événements. Par exemple, la surveillance, les soins et le dossier médical passent
par `RegistryDirectory` pour savoir si un sujet existe.

## Le front

```
frontend/src/
  styles/            couleurs de la DA en variables CSS, styles de base et du bandeau
  app/
    core/              client unique des routes du backend, espaces, compte connecté et garde
                       des routes par rôle, mots affichés pour les codes du backend, écoute du
                       flux des alertes et de l'état de la télémétrie
    shared/            composants partagés : la chouette Hulotte, le bandeau, le badge de
                       statut, la jauge de plage, la carte d'alerte, l'avatar, la courbe
    features/
      auth/              connexion et inscription, /login et /register
      keeper/            espace soigneur, /soigneur
      vet/               espace vétérinaire, /veterinaire et /veterinaire/animaux/{id}
      direction/         espace direction, /direction, et ses comptes, /direction/equipe
frontend/Dockerfile    build Angular puis image nginx
frontend/nginx.conf    renvoie index.html pour les routes Angular
```

Les composants sont autonomes et lisent leurs données dans des signaux. En développement,
`npm start` sert le front sur le port 4200 et envoie `/api` vers Traefik.

## Les contrats

```
contrats/
  mesure.schema.json                la mesure propre publiée par la télémétrie
  mesure-suspecte.schema.json       la mesure hors plage du capteur, publiée par la télémétrie
  telemetrie-vie.schema.json        le battement de cœur de la télémétrie
  association-capteur.schema.json   l'association publiée par le Registre
  asyncapi.yaml                     les topics MQTT, leurs messages et leurs garanties
```

Les deux applications vérifient leurs messages contre ces schémas, dans leurs tests et à la
réception. Le backend les embarque dans son jar au moment du build, et la télémétrie les copie
dans son image. Le fichier AsyncAPI référence les schémas, et décrit en plus les messages bruts
des sept modèles de capteur. La CI le valide.

## Le broker

```
emqx/
  base.hocon        authentification par mot de passe et source des droits
  utilisateurs.csv  les comptes : les deux services et un compte par capteur
  droits.conf       ce que chaque compte peut publier ou lire
```

Ces trois fichiers sont montés dans le conteneur d'EMQX par `docker-compose.yml`. Installer un
nouveau capteur demande d'ajouter son compte dans `utilisateurs.csv`, nommé comme son
identifiant.

## Les simulateurs

```
simulateurs/
  scenario.js         la démo, tous les capteurs du bassin en même temps, lancée par docker compose
  sonde-bassin.js     sonde de température de bassin, identifiant t7 par défaut
  balance.js          balance, identifiant b12 par défaut
  porte.js            capteur de porte, identifiant p3 par défaut
  station-climat.js   station climat de l'abri, identifiant h5 par défaut
  puce-thermique.js   lecteur de la puce thermique de Nayla, identifiant c21 par défaut
  balise.js           passerelle qui capte la balise d'une loutre, identifiant bl2 par défaut
  collier-gps.js      collier GPS d'Oscar, identifiant g8 par défaut
  Dockerfile          image des simulateurs, qui lance le scénario par défaut
  package.json        dépendance mqtt, et un script npm par simulateur
```

Chaque simulateur se connecte avec le compte de son capteur et publie au format du fabricant.
Le scénario suit l'heure de la journée avec un peu de bruit et reste dans les plages normales.
Les simulateurs à lancer à la main servent à provoquer une alerte, leurs options sont décrites
dans le [README](../README.md#provoquer-une-alerte).
