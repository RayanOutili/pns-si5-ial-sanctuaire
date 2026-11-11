# Architecture

On décrit le système avec le modèle C4, du plus large au plus fin, en suivant les données de leur
collecte à leur traitement. Le niveau 4, le code, n'est pas dessiné. Le C4 le garde pour les
parties où il apporte quelque chose, et l'organisation du code est décrite dans la
[structure du code](structure-code.md). Les choix qui le méritent sont justifiés dans les
[ADR](adr/README.md).

## Le contexte (niveau 1)

```mermaid
flowchart TB
  soigneur(["Soigneur<br/>[Personne]"])
  veto(["Vétérinaire<br/>[Personne]"])
  direction(["Direction<br/>[Personne]"])
  systeme["Système de suivi du refuge<br/>[Système logiciel]<br/>surveille animaux et enclos, lève les alertes, garde soins et dossiers médicaux"]
  capteurs["Capteurs des fabricants<br/>[Système externe]<br/>sondes, balances, portes, stations climat, puces, balises, colliers GPS"]

  soigneur -->|"prend en charge les alertes, note observations et repas"| systeme
  veto -->|"consulte les dossiers, règle les seuils"| systeme
  direction -->|"regarde l'état du refuge"| systeme
  capteurs -->|"publient leurs mesures en MQTT, chacun dans son format"| systeme
```

Les capteurs sont simulés, mais les simulateurs publient ce que publierait le vrai matériel, avec le
format du fabricant, un compte par capteur et la garantie de livraison qui convient à la donnée.

## Les conteneurs (niveau 2)

```mermaid
flowchart LR
  nav(["Navigateur"])
  capteurs["Capteurs ou simulateurs<br/>[Node]"]
  subgraph refuge["Système de suivi du refuge"]
    traefik["Gateway<br/>[Traefik]"]
    front["Front<br/>[Angular, nginx]"]
    backend["Backend<br/>[Spring Boot, Java 21]<br/>monolithe modulaire"]
    tele["Télémétrie<br/>[NestJS]"]
    emqx["Broker<br/>[EMQX, MQTT]"]
    ts[("Base des mesures<br/>[TimescaleDB]")]
    pg[("Base du backend<br/>[PostgreSQL]")]
  end

  nav -->|"HTTP"| traefik
  traefik -->|"/"| front
  traefik -->|"/api et flux SSE"| backend
  capteurs -->|"capteurs/type/id"| emqx
  emqx -->|"messages bruts"| tele
  tele -->|"mesures, mesures suspectes, battement"| emqx
  emqx -->|"mesures, mesures suspectes, battement"| backend
  backend -->|"associations des capteurs"| emqx
  emqx -->|"associations"| tele
  backend -->|"séries, HTTP"| tele
  tele --> ts
  backend --> pg
```

| Conteneur | Responsabilité |
|---|---|
| Traefik | seule entrée web, `/api` vers le backend et `/` vers le front |
| Front | trois espaces, un par persona, mis à jour en direct |
| Backend | comptes et rôles, règles d'alerte, registre, soins, dossiers médicaux, flux des alertes, relais des séries |
| Télémétrie | traduit les messages des capteurs, les vérifie, les enregistre et les republie propres |
| EMQX | transporte les messages des capteurs et les événements entre télémétrie et backend |
| TimescaleDB | les mesures dans le temps, à la télémétrie |
| PostgreSQL | le reste du métier, au backend, avec un schéma par module |

## La collecte et les composants de la télémétrie (niveau 3)

Les mesures arrivent en continu, dans le format de chaque fabricant. On les traite dans un service
à part pour qu'une rafale de messages ne ralentisse pas les écrans et que les mesures continuent
d'être enregistrées pendant un redémarrage du backend ([ADR 0001](adr/0001-telemetrie-en-service-a-part.md)).

Voici ce qu'envoie la balance de Nayla, et ce qu'en fait la télémétrie.

```
capteurs/balance/b12   {"dev": "b12", "w": 9500, "u": "g", "ts": 1791574860}
evenements/mesures     {"subject": {"type": "animal", "id": "nayla"}, "quantity": "weight", "value": 9.5, "unit": "kg", ...}
```

Le backend ne lit jamais les messages bruts. La télémétrie joue le rôle de couche anticorruption,
et changer de modèle de capteur ne touche qu'elle. Elle est construite comme un pipeline, et chaque
étape peut écarter un message avec sa raison.

```mermaid
flowchart LR
  emqx(["EMQX"])
  ts[("Base des mesures")]
  backend(["Backend"])
  subgraph tele["Télémétrie"]
    traduction["Traduction<br/>un traducteur par modèle"]
    verification["Vérification<br/>cohérence, plage du capteur"]
    annuaire["Annuaire des capteurs<br/>associations du Registre"]
    stockage["Stockage<br/>mesures, outbox, rejets"]
    relais["Relais de l'outbox"]
    battement["Battement de cœur"]
    api["API séries et rejets"]
  end

  emqx --> traduction --> verification --> stockage
  verification -->|"à quel sujet ?"| annuaire
  emqx -->|"associations retenues"| annuaire
  stockage --> ts
  relais -->|"lit l'outbox"| ts
  relais -->|"mesures vérifiées"| emqx
  battement -->|"toutes les 30 s"| emqx
  backend -->|"GET /series"| api
  api --> ts
```

L'annuaire sait à quel animal ou enclos appartient chaque capteur. Le Registre du backend publie
ces associations en messages retenus, que la télémétrie reçoit toutes avant de traiter la moindre
mesure.

Un message qui ne donne pas de mesure n'est jamais jeté sans trace.

| Cas | Exemple | Ce qu'on en fait |
|---|---|---|
| illisible | pas du JSON, format inconnu, identifiant différent de celui du topic | gardé avec sa raison, consultable sur `GET /rejets` |
| capteur inconnu | absent du Registre, ou déclaré pour une autre grandeur | idem |
| incohérent | date dans le futur, point GPS pris avec moins de 4 satellites | idem |
| hors de la plage du capteur | 150 °C pour une sonde qui mesure de -20 à 100 °C | gardé, et publié comme mesure suspecte, car ce peut être une vraie urgence ([ADR 0007](adr/0007-mesures-suspectes-plutot-que-rejetees.md)) |

Certains capteurs envoient deux grandeurs dans le même message, comme la station climat (air et
humidité) et le collier GPS (latitude et longitude). Leur traducteur rend une mesure par grandeur,
et chaque grandeur est un canal avec son identifiant dans le Registre, comme `h5-t` et `h5-h`. Le
reste du système les traite comme n'importe quel capteur ([ADR 0013](adr/0013-capteurs-a-plusieurs-grandeurs.md)).

## Les échanges et leurs garanties

| Canal | Qui écrit | Qui lit | Contenu | QoS |
|---|---|---|---|---|
| `capteurs/<type>/<id>` | chaque capteur, sous son propre compte | télémétrie, session persistante | format du fabricant | 0 ou 1 selon la donnée |
| `evenements/mesures` | télémétrie, par son outbox | backend, session persistante | `contrats/mesure.schema.json` | 1 |
| `evenements/mesures-suspectes` | télémétrie, par son outbox | backend, session persistante | `contrats/mesure-suspecte.schema.json` | 1 |
| `evenements/telemetrie/vie` | télémétrie, sans outbox | backend, connexion sans session | `contrats/telemetrie-vie.schema.json` | 0 |
| `evenements/capteurs/<id>` | backend (Registre), message retenu | télémétrie | `contrats/association-capteur.schema.json` | 1 |
| HTTP `/series` | backend, qui relaie au front | télémétrie | historique d'un sujet | |
| HTTP `/api/...` et `/api/alertes/flux` | front | backend, via Traefik | REST et événements envoyés par le serveur | |

Les topics et leurs messages sont décrits en AsyncAPI dans `contrats/asyncapi.yaml`, que la CI
valide. Chaque compte n'a accès qu'aux topics de son rôle ([ADR 0012](adr/0012-comptes-et-droits-sur-le-broker.md)).

Toutes les données n'ont pas la même importance, donc pas la même garantie entre le capteur et le
broker ([ADR 0004](adr/0004-au-moins-une-fois-et-doublons-absorbes.md)).

| Donnée | Garantie | Pourquoi |
|---|---|---|
| eau, air, présence, position | au plus une fois (QoS 0) | la valeur suivante remplace celle qui manque |
| porte | au moins une fois (QoS 1) | un « fermée » perdu donne une fausse alerte, un « ouverte » perdu en cache une vraie |
| poids, température corporelle | au moins une fois (QoS 1) | une pesée est rare, et c'est la santé d'un animal |

Une fois acceptée par la télémétrie, une mesure arrive au moins une fois jusqu'au backend. Trois
mécanismes s'en chargent.

| Mécanisme | Ce qu'il fait |
|---|---|
| L'outbox | la mesure et le message à publier sont écrits dans la même transaction, puis un relais les publie ([ADR 0003](adr/0003-outbox-pour-publier-les-mesures.md)) |
| La reprise | session persistante d'un jour, accusé de réception envoyé seulement après l'enregistrement, pause si la base des mesures tombe, une seule instance ([ADR 0005](adr/0005-une-seule-instance-de-telemetrie.md)) |
| Les doublons absorbés | la base refuse une seconde mesure pour le même capteur, la même grandeur et le même instant, et il n'y a jamais plus d'une alerte active par sujet, grandeur et type |

Le battement de cœur, lui, part en QoS 0 sans outbox ni rejeu, car un vieux battement rejoué
masquerait justement le silence qu'on cherche à voir ([ADR 0008](adr/0008-battement-de-coeur-et-silence-par-capteur.md)).

## Le stockage

| Base | Contenu | Propriétaire |
|---|---|---|
| TimescaleDB | mesures, outbox, messages rejetés, agrégats par heure et par jour | télémétrie |
| PostgreSQL | un schéma par module (`registry`, `monitoring`, `care`, `medical`) et les comptes dans le schéma par défaut | backend |

Les deux bases n'ont pas le même profil et une panne de l'une n'arrête pas l'autre
([ADR 0006](adr/0006-deux-bases-timescaledb-et-postgresql.md)). Les schémas évoluent par
migrations versionnées, jouées au démarrage, Flyway côté backend et TypeORM côté télémétrie.

Les courbes lisent deux agrégats continus de TimescaleDB, par heure et par jour, que la base tient
à jour seule. La dernière tranche, pas encore calculée, est complétée à la volée. Une requête ne
renvoie jamais plus de 5000 points, et le pas brut est limité à 7 jours.

## Le traitement et les composants du backend (niveau 3)

Le backend est un monolithe modulaire, avec un paquet par bounded context. L'effort suit la valeur
du contexte. La surveillance est en architecture hexagonale, les soins et le dossier médical ont un
domaine sans Spring, le Registre reste en couches simples ([ADR 0009](adr/0009-hexagonal-pour-le-coeur-couches-pour-le-support.md)).

```mermaid
flowchart LR
  emqx(["EMQX"])
  tele(["Télémétrie"])
  traefik(["Traefik"])
  subgraph backend["Backend"]
    auth["Comptes et rôles<br/>en couches"]
    ecoute["Écoute MQTT"]
    api["Contrôleurs REST"]
    surveillance["Surveillance<br/>hexagonal"]
    flux["Flux des alertes<br/>SSE"]
    registre["Registre<br/>en couches"]
    soins["Soins quotidiens"]
    medical["Dossier médical"]
    series["Relais des séries"]
  end
  emqx --> ecoute
  ecoute -->|"mesure, battement"| surveillance
  surveillance -->|"sujets, occupants, capteurs"| registre
  soins -->|"l'animal existe ?"| registre
  medical -->|"l'animal existe ?"| registre
  registre -.->|"associations retenues"| emqx
  traefik --> auth
  auth -->|"affecte le soigneur"| registre
  traefik --> api
  traefik --> flux
  surveillance -.->|"AlertChanged"| flux
  soins -.->|"ObservationFlagged"| medical
  api --> registre & surveillance & soins & medical & series
  series -->|"GET /series"| tele
```

Les flèches pleines sont des appels, les pointillés des événements. Un module pose ses questions au
service qu'un autre expose, et annonce ses faits par un événement, sans savoir qui écoute. Il ne lit
jamais les tables d'un autre. Un test ArchUnit vérifie ces règles à chaque build.

**Les comptes** sont gardés par le module `auth`, avec Spring Security. À la connexion, le backend
pose deux cookies `httpOnly`, un jeton JWT signé valable 15 minutes et un jeton de renouvellement
valable une semaine, gardé en base. Un filtre lit le jeton à chaque requête, et chaque groupe de
routes est réservé à des rôles. La direction n'ouvre pas un dossier médical, un soigneur non plus.
Le jeton voyage dans un cookie plutôt que dans un en-tête parce que le flux des alertes passe par
`EventSource`, qui ne sait pas ajouter d'en-tête. On n'a pas pris de serveur d'identité comme
Keycloak, un service de plus pour trois rôles.

**La surveillance** compare chaque mesure à la plage normale de son sujet. Une plage a un minimum,
un maximum, une tolérance et une durée minimale. La tolérance évite les alertes en rafale. Une
alerte ouverte à 23,4 °C pour une plage de 18 à 23 °C ne se ferme qu'en dessous de 22,5 °C avec une
tolérance de 0,5. La durée minimale demande qu'un écart dure avant d'alerter. Elle est aussi
surveillée par une tâche planifiée, si bien qu'une porte restée ouverte 15 minutes déclenche une
alerte même si son capteur ne renvoie plus rien.

**Le silence** est surveillé toutes les 15 secondes. Sans battement de la télémétrie depuis 90
secondes, l'alerte « télémétrie muette » s'ouvre. Un capteur dont on n'a rien reçu depuis trois fois
sa fréquence attendue est déclaré muet. Les deux alertes se ferment seules quand ça reparle.

**Les soins et le dossier médical** forment le sous-domaine Santé de l'animal. Quand un soigneur
signale une observation, les soins émettent `ObservationFlagged` avec tout son contenu, et le
dossier médical l'ajoute dans sa propre transaction. Les deux modules vivent dans le même
processus, donc un événement interne suffit. En contrepartie, un ajout qui échoue trois fois est
abandonné avec une erreur dans les logs (risque 10 de la [FMEA](risques.md)).

## Le front

Une seule application Angular, servie par nginx. On s'y connecte avec un compte, dont le rôle ouvre
l'espace qui lui correspond, et un garde de route renvoie vers la connexion sinon. Chaque écran
assemble lui-même les routes des modules dont il a besoin ([ADR 0011](adr/0011-vues-assemblees-et-series-relayees.md)).

| Espace | Ce qu'on y voit |
|---|---|
| Soigneur | les alertes de ses enclos à prendre en charge, ses enclos avec leurs mesures sur leur plage et l'heure du relevé (eau, air, humidité, porte), ses animaux, la saisie d'une observation ou d'un repas |
| Vétérinaire | les dossiers, puis pour un animal ses alertes, son poids sur 7 à 90 jours en courbe ou en tableau, sa température sur 24 heures, son journal, ses traitements et ses seuils |
| Direction | les enclos et leur occupation, les alertes ouvertes, l'équipe et ses comptes, où sont les animaux d'après leur balise et leur collier, l'état de chaque capteur |

Les écrans écoutent le flux `/api/alertes/flux` et relisent les alertes à chaque changement
([ADR 0010](adr/0010-flux-sse-plutot-que-websocket.md)). Les écrans soigneur et vétérinaire
relisent en plus alertes et mesures toutes les 5 secondes. Hulotte, la chouette du bandeau, veille,
s'inquiète quand une alerte attend quelqu'un, et s'endort quand la télémétrie se tait.

## Deux flux en détail

Premier flux, une eau de bassin trop chaude.

```mermaid
sequenceDiagram
  participant Sonde as Sonde t7
  participant EMQX
  participant Tele as Télémétrie
  participant Base as Base des mesures
  participant Surv as Surveillance
  participant Front
  Sonde->>EMQX: 24,8 °C sur capteurs/sonde-bassin/t7
  EMQX->>Tele: message brut
  Tele->>Tele: traduit, vérifie, retrouve le bassin
  Tele->>Base: mesure et message, même transaction
  Tele-->>EMQX: accusé de réception
  Tele->>EMQX: evenements/mesures, par le relais
  EMQX->>Surv: mesure vérifiée
  Surv->>Surv: hors de 18 à 23 °C, ouvre l'alerte
  Surv-)Front: AlertChanged par le flux SSE
```

Second flux, la télémétrie s'arrête puis repart.

```mermaid
sequenceDiagram
  participant Tele as Télémétrie
  participant EMQX
  participant Back as Backend
  Tele->>EMQX: battement toutes les 30 s
  EMQX->>Back: battement, date de réception retenue
  Note over Tele: arrêt
  Back->>Back: plus de 90 s sans battement, alerte « télémétrie muette »
  Note over Tele: redémarrage
  Tele->>EMQX: battement
  EMQX->>Back: battement
  Back->>Back: l'alerte se ferme seule
```

Pendant l'arrêt, EMQX garde les messages des capteurs, qui sont traités à la reprise.

## Choix techniques et contraintes

| Partie | Choix | Pourquoi |
|---|---|---|
| Front | Angular 18, servi par nginx | composants autonomes et signaux, même langage que la télémétrie |
| Backend | Spring Boot 3, Java 21 | transactions, événements internes, tâches planifiées et injection pour brancher le domaine sur ses adaptateurs |
| Télémétrie | NestJS, TypeScript | un service d'entrées et de sorties, où Node est à l'aise |
| Broker | EMQX | MQTT est fait pour les capteurs, EMQX gère sessions persistantes, messages retenus, comptes et droits ([ADR 0002](adr/0002-un-seul-broker-emqx.md)) |
| Bases | TimescaleDB et PostgreSQL | séries temporelles d'un côté, métier de l'autre, et le même SQL partout |
| Authentification | Spring Security, JWT | des rôles vérifiés par l'API elle-même, sans service de plus à faire tourner |
| Gateway | Traefik | une seule entrée web, configurée depuis docker compose |
| Contrats | JSON Schema et AsyncAPI | le format des messages écrit une fois, vérifié des deux côtés |
| Tests | JUnit, ArchUnit, Jest, GitHub Actions | tests, règles d'architecture et build des trois applications à chaque push |
| Déploiement | Docker Compose | tout se lance avec une commande, simulateurs compris |

Les contraintes qui ont pesé sur ces choix sont une équipe de trois et peu de temps, un faible volume
de mesures, un lancement avec Docker seul, et des capteurs qu'on ne contrôle pas, chacun avec son
format.
