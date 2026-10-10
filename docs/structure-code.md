# Structure du code

## Le répo

```
backend/          backend Spring Boot, un paquet par bounded context
telemetrie/       ms de télémétrie NestJS
contrats/         format des messages échangés, en JSON Schema
simulateurs/      faux capteurs pour la démo et les tests à la main
docs/             documentation
docker-compose.yml  tous les services, lancés en une commande
.github/          CI
```

Le code est écrit en anglais. Les topics MQTT, les routes d'API et les commentaires sont en
français, comme la documentation.

## La télémétrie

Un dossier par étape du pipeline, avec les tests à côté du code qu'ils vérifient.

```
telemetrie/src/
  mqtt/          connexion au broker, partagée par tout le ms
  ingestion/     réception d'un message brut et enchaînement des étapes
    translators/   un traducteur par modèle de capteur
    consistency/   rejet des valeurs impossibles
  registry/      annuaire des capteurs, rempli par les associations du Registre
  storage/       enregistrement dans la base des mesures
  publishing/    republication des mesures propres sur evenements/mesures
  contracts/     lecture et vérification des schémas du dossier contrats
  health/        contrôle de santé sur /sante
  config/        configuration lue dans l'environnement
telemetrie/db/init.sql   création de la table des mesures en hypertable TimescaleDB
```

Ajouter un modèle de capteur revient à ajouter un traducteur dans `translators/`, et les bornes
de sa grandeur dans `consistency/` si elle est nouvelle. Le reste du pipeline ne change pas.

## Le backend

Un paquet par bounded context sous `sanctuary.backend`. Chaque module se découpe en couches,
plus ou moins détaillées selon son importance.

```
backend/src/main/java/sanctuary/backend/
  monitoring/        Surveillance, contexte cœur, en hexagonal
    domain/            modèle et règles, sans Spring ni JPA
    application/       cas d'usage, transactions, écoute des événements
    infrastructure/    adaptateurs JPA et MQTT
    api/               contrôleurs REST
  registry/          Registre, contexte support, plus simple
    domain/            entités enregistrées directement par JPA
    application/       publication des associations de capteurs
    infrastructure/    repositories Spring Data
  shared/mqtt/       connexion au broker, partagée par les modules
backend/src/main/resources/db/migration/   migrations Flyway
```

Dans la surveillance, le domaine ne dépend de rien. Il déclare ce dont il a besoin sous forme
d'interfaces, par exemple `AlertRepository`, et l'infrastructure les implémente avec JPA. Spring
branche les deux au démarrage. Les règles d'alerte se testent ainsi en quelques millisecondes,
sans démarrer Spring ni base.

Les autres modules suivront le même découpage. Les contextes cœur, comme Soins quotidiens et
Dossier médical, auront un domaine séparé. Les contextes support et génériques resteront plus
simples.

Chaque module a son propre schéma dans la base du backend. Les migrations sont numérotées dans
l'ordre et préfixées par le module concerné, par exemple `V3__monitoring_schema.sql`.

Un module ne lit jamais les tables d'un autre. Il appelle le service que l'autre expose, ou
écoute ses événements.

## Les contrats

```
contrats/
  mesure.schema.json                la mesure propre publiée par la télémétrie
  association-capteur.schema.json   l'association publiée par le Registre
```

Les deux applications vérifient leurs messages contre ces schémas, dans leurs tests et à la
réception. Le backend les embarque dans son jar au moment du build.
