# Projet IAL — Refuge de réhabilitation animalière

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

## Les données

Deux familles de données arrivent dans le système : celles que les capteurs envoient seuls,
et celles que l'équipe saisit. S'y ajoutent celles que le système calcule lui-même. La dernière
colonne indique le bounded context qui en est responsable (voir plus bas).

| Donnée | D'où elle vient | Comment elle arrive | Fréquence prévue | Contexte |
|---|---|---|---|---|
| Température et humidité de l'enclos | capteur d'enclos | MQTT | toutes les 5 min | Télémétrie |
| Température de l'eau du bassin | sonde de bassin | MQTT | toutes les 5 min | Télémétrie |
| Poids | balance ou mangeoire connectée | MQTT | à chaque pesée | Télémétrie |
| Température corporelle | capteur individuel | MQTT | toutes les 15 min | Télémétrie |
| Position GPS | balise de l'animal | on interroge l'API du fabricant | toutes les 15 min | Télémétrie |
| Présence dans un enclos collectif | compteur de passage | MQTT | à chaque passage | Télémétrie |
| Porte ou clôture | capteur de porte | MQTT | à chaque ouverture ou fermeture | Télémétrie |
| État des capteurs | broker MQTT | message envoyé quand un capteur se déconnecte | quand un capteur tombe | Télémétrie |
| Observations, repas | soigneur | formulaire | au fil de la journée | Soins quotidiens |
| Consultations, traitements | vétérinaire | formulaire | à la demande | Dossier médical |
| Seuils d'alerte | vétérinaire | formulaire | rarement | Surveillance |
| Animaux, enclos, capteurs installés, affectations | direction | formulaire | rarement | Registre |
| Comptes et rôles | direction | formulaire | rarement | Authentification |
| Alertes | calculées par le système | | dès qu'une règle est dépassée | Surveillance |
| Indicateurs et tendances | calculés par le système | | à l'ouverture du tableau de bord | Tableaux de bord |

Les fréquences sont des hypothèses de départ, à ajuster avec les vrais capteurs.

## Fonctionnalités du système

Pour le soigneur : voir l'état du jour de son enclos et les alertes en cours, pouvoir noter une observation sur un animal.

Pour le vétérinaire : consulter l'historique de santé d'un animal, être prévenu si une mesure sort de la normale, régler lui-même les seuils d'alerte.

Pour la direction : voir tous les enclos d'un coup d'œil, suivre les tendances d'occupation et d'incidents dans le temps.

Un point important à respecter : pouvoir ajouter un nouvel enclos ou un nouvel animal sans avoir à retoucher le code des tableaux de bord existants.

## Les domaines

Avant de parler technique, on a découpé le problème métier en suivant le Domain-Driven Design.

### Langage commun

Ces mots ont le même sens dans nos discussions, dans ce README et dans le code (noms de classes,
de variables, d'événements).

| Terme | Sens |
|---|---|
| Sujet | ce à quoi une mesure se rapporte : un animal ou un enclos |
| Mesure | une valeur datée, avec son unité, pour un sujet |
| Plage normale | le minimum et le maximum acceptables pour une mesure |
| Règle de tendance | une variation maximale sur une période, par exemple -5 % de poids en 14 jours |
| Zone de l'enclos | le périmètre GPS dans lequel un animal doit rester |
| Profil de surveillance | l'ensemble des règles qui s'appliquent à un sujet |
| Alerte | le constat qu'une règle n'est pas respectée |
| Prise en charge | le moment où quelqu'un de l'équipe s'occupe d'une alerte |

### Sous-domaines et bounded contexts

Chaque sous-domaine a son bounded context : une frontière à l'intérieur de laquelle le modèle
et le vocabulaire restent cohérents. Un bounded context n'est pas forcément un microservice. Chez nous, la télémétrie est un
service à part, et tous les autres contextes sont des modules du backend.

| Bounded context | Ce dont il s'occupe | Type de sous-domaine |
|---|---|---|
| Surveillance | appliquer les règles aux mesures, déclencher et suivre les alertes | cœur |
| Télémétrie | recevoir les mesures des capteurs et du GPS, les valider, les rattacher à un sujet | support |
| Registre | les animaux, les enclos, les capteurs installés, les affectations des soigneurs | support |
| Soins quotidiens | les observations et les repas notés par les soigneurs | support |
| Dossier médical | les consultations et traitements du vétérinaire | support |
| Tableaux de bord | assembler les données pour les trois vues | support |
| Authentification | les comptes et les rôles | générique |
| Notifications | prévenir la bonne personne en direct | générique |

Le cœur, c'est la surveillance : repérer qu'un animal ou un enclos va mal et prévenir la bonne
personne. C'est là qu'on met le plus d'effort. Les contextes de support sont nécessaires mais
ne font pas la différence, et les contextes génériques sont des problèmes déjà résolus
ailleurs, pour lesquels on reprend des briques standard.

Un même mot ne veut pas dire la même chose d'un contexte à l'autre. Pour le Registre, un animal
est une fiche : nom, espèce, enclos. Pour la Surveillance, c'est un sujet avec des règles
d'alerte. Pour le Dossier médical, c'est un patient avec ses consultations. Chaque contexte
garde son propre modèle, et ils ne partagent que l'identifiant de l'animal.

### Context map

Les flèches vont du contexte qui fournit l'information (upstream) vers celui qui l'utilise
(downstream).

```mermaid
flowchart LR
  capteurs(["Capteurs, format du fabricant"])
  gpsApi(["API GPS du fabricant"])
  telemetrie["Télémétrie"]
  registre["Registre"]
  surveillance["Surveillance"]
  soins["Soins quotidiens"]
  medical["Dossier médical"]
  tdb["Tableaux de bord"]
  notif["Notifications"]
  auth["Authentification"]

  capteurs -->|"traduction et vérification"| telemetrie
  gpsApi -->|"traduction et vérification"| telemetrie
  registre -->|"quel capteur pour quel sujet"| telemetrie
  telemetrie -->|"MesureEnregistrée"| surveillance
  registre -->|"AnimalTransféré"| surveillance
  surveillance -->|"AlerteDéclenchée"| notif
  soins -->|"ObservationSignalée"| medical
  registre --> tdb
  surveillance --> tdb
  auth -.->|"rôle de l'utilisateur"| tdb
```

Les capteurs et l'API GPS ont chacun leur propre format. La télémétrie se charge de les
traduire et de les vérifier, si bien que ces formats ne sortent jamais d'elle et que le reste
du système ne connaît que des Mesure. Changer de modèle de capteur ne touche donc qu'un seul
contexte.

### Modèle à l'intérieur des contextes

| Notion | Chez nous |
|---|---|
| Entité | Animal, Enclos, Capteur : identifiés par un identifiant qui ne change pas |
| Value object | Mesure (valeur, unité, date), PlageNormale (min, max), ZoneGPS : définis par leur valeur, jamais modifiés |
| Agrégat | ProfilDeSurveillance regroupe les règles d'un sujet (plages normales, tendances, zone) et on ne modifie une règle qu'en passant par lui ; Alerte gère son propre cycle de vie |
| Repository | un par agrégat, par exemple AlerteRepository : le domaine ne voit que l'interface, JPA est derrière |
| Événement du domaine | MesureEnregistrée, AlerteDéclenchée, ObservationSignalée, AnimalTransféré |
| Service du domaine | l'Évaluateur, qui applique les règles d'un profil à une mesure, une logique qui n'appartient à aucune entité en particulier |

Le cycle de vie d'une alerte :

```mermaid
stateDiagram-v2
  state "Ouverte" as Ouverte
  state "Prise en charge" as PriseEnCharge
  state "Résolue" as Resolue
  [*] --> Ouverte : une règle est dépassée
  Ouverte --> PriseEnCharge : quelqu'un s'en occupe
  PriseEnCharge --> Resolue : le problème est réglé
  Ouverte --> Resolue : retour à la normale
  Resolue --> [*]
```

## Architecture

Les capteurs publient leurs mesures en MQTT sur un broker EMQX. Un service de télémétrie les
reçoit, interroge aussi l'API du fabricant des balises GPS toutes les 15 minutes, et enregistre
le tout dans sa propre base. Côté web, tout passe par Traefik, qui envoie `/` vers le front
Angular et `/api` et `/ws` vers le backend. On code trois applications, le front, le backend et
la télémétrie.

```mermaid
flowchart LR
  capteurs["Capteurs"] -->|"MQTT"| emqx["EMQX"]
  emqx -->|"capteurs/#"| tele["Service de télémétrie"]
  tele -->|"toutes les 15 min"| gps["API GPS du fabricant"]
  tele --> ts[("TimescaleDB, mesures")]
  tele -->|"evenements/mesures"| emqx
  emqx -->|"evenements/mesures"| backend["Backend Spring Boot"]
  nav["Navigateur"] -->|"HTTPS, WebSocket"| traefik["Traefik"]
  traefik -->|"/"| front["Front Angular"]
  traefik -->|"/api, /ws"| backend
  backend -->|"séries de mesures"| tele
  backend --> pg[("PostgreSQL, métier et comptes")]
```

### Pourquoi la télémétrie est un service à part

C'est la partie qui traite les données de la façon la plus différente, avec un flux continu
d'écritures, des séries temporelles et des formats propres à chaque fabricant. La séparer évite
qu'une rafale de messages capteurs ralentisse les écrans des utilisateurs, et les mesures
continuent d'être enregistrées même si le backend redémarre.

Un message brut n'est pas exploitable tel quel. Voici ce qu'envoie la balance de Nayla.

```
capteurs/balance/b12   {"dev": "b12", "w": 92050, "u": "g", "ts": 1759528800}
```

La télémétrie comprend le format du fabricant, vérifie que la valeur est plausible, retrouve
que b12 est la balance de Nayla et enregistre la mesure. Elle publie ensuite une mesure propre.

```
evenements/mesures   {"sujet": "animal/nayla", "grandeur": "poids", "valeur": 92.05, "unite": "kg"}
```

Le backend s'abonne à ce second topic, jamais aux capteurs. S'il lisait les messages bruts, il
devrait refaire ces étapes. La logique serait alors en double, et les deux pourraient se
contredire, par exemple avec une alerte déclenchée sur une valeur que la télémétrie a rejetée.
On passe par EMQX plutôt que par un appel direct pour deux raisons. Si le backend est arrêté,
le broker garde les messages et les lui donne au redémarrage, et la télémétrie n'a pas besoin
de savoir qui écoute.

Pour savoir quel capteur appartient à quel animal, la télémétrie s'appuie sur le Registre, qui
publie chaque association sur un topic retenu d'EMQX. Le broker garde le dernier message, et la
télémétrie le récupère dès son démarrage.

En contrepartie, il y a un service de plus à déployer, et les tableaux de bord doivent demander
les séries de mesures à la télémétrie au lieu de les lire directement.

### À l'intérieur du backend

Le backend est un monolithe modulaire, avec un paquet Java par bounded context. Les données n'y
sont pas toutes traitées de la même façon :

- la surveillance est en architecture hexagonale, pour que les règles d'alerte se testent sans
  base ni broker ;
- les formulaires passent par des contrôleurs qui vérifient le jeton et les données, puis
  enregistrent ;
- les tableaux de bord ne font que lire et assembler ce que savent les autres modules et la
  télémétrie.

```mermaid
flowchart LR
  emqx(["EMQX"])
  tele(["Service de télémétrie"])
  traefik(["Traefik"])
  pg[("PostgreSQL")]
  subgraph backend["Backend Spring Boot"]
    ecoute["Écoute de evenements/mesures"]
    api["Contrôleurs REST et WebSocket"]
    surveillance["Surveillance"]
    registre["Registre"]
    soins["Soins"]
    medical["Dossier médical"]
    tdb["Tableaux de bord"]
    auth["Auth"]
    notif["Notifications"]
  end
  emqx --> ecoute
  ecoute -.->|"MesureEnregistrée"| surveillance
  registre -.->|"association capteur, topic retenu"| emqx
  traefik --> api
  surveillance -.->|"AlerteDéclenchée"| notif
  soins -.->|"ObservationSignalée"| medical
  api --> auth & soins & medical & surveillance & tdb
  tdb --> registre & surveillance
  tdb -->|"séries"| tele
  notif -->|"push"| api
  backend --> pg
```

Les flèches pleines sont des appels, les pointillés des événements.

Les modules se parlent de deux façons. Pour poser une question, un module appelle le service
que l'autre expose. Pour annoncer un fait, il émet un événement du domaine, sans savoir qui
l'écoute. Un module ne lit jamais les tables d'un autre. C'est ce qui garde les bounded
contexts séparés, et ce qui permettrait d'en sortir un autre en service à part plus tard,
comme on l'a fait pour la télémétrie.

### Le front

Une seule application Angular. Après la connexion, le rôle contenu dans le jeton décide de la
vue affichée. Chaque écran fait un seul appel au backend, qui assemble les données de
plusieurs modules et de la télémétrie. Le front reste simple et les droits sont vérifiés une
seule fois.

| Vue | Ce qu'on y voit | Appel principal |
|---|---|---|
| Soigneur | ses enclos du jour, les dernières mesures, les alertes en cours, un formulaire d'observation | `GET /api/tableaux/soigneur` |
| Vétérinaire | la fiche d'un animal, l'historique de ses mesures, ses alertes, le réglage des seuils | `GET /api/tableaux/veterinaire/animaux/:id` |
| Direction | les indicateurs du refuge, les incidents par semaine, l'occupation sur 12 mois | `GET /api/tableaux/direction` |

Les alertes arrivent en direct par WebSocket, sans recharger la page.

### Deux flux en détail

Une porte reste ouverte :

```mermaid
sequenceDiagram
  participant Capteur as Capteur de porte
  participant EMQX
  participant Tele as Télémétrie
  participant Surveillance
  participant Notifications
  participant Front as Front soigneur
  Capteur->>EMQX: publie "porte ouverte"
  EMQX->>Tele: message brut
  Tele->>Tele: traduit, valide, retrouve l'enclos, enregistre
  Tele->>EMQX: mesure propre sur evenements/mesures
  EMQX->>Surveillance: MesureEnregistrée
  Surveillance->>Surveillance: ouverte depuis plus de 15 min ?
  Surveillance-)Notifications: AlerteDéclenchée
  Notifications->>Front: alerte en direct
```

Surveillance et Notifications sont deux modules du backend.

Une soigneuse se connecte et note une observation (les appels passent par Traefik, omis ici) :

```mermaid
sequenceDiagram
  participant S as Soigneuse
  participant Front as Front Angular
  participant Back as Backend
  participant DB as PostgreSQL
  participant Tele as Télémétrie
  S->>Front: identifiants
  Front->>Back: POST /api/auth/login
  Back->>DB: vérifie le compte
  Back-->>Front: jeton avec le rôle soigneur
  Front->>Back: GET /api/tableaux/soigneur
  Back->>DB: enclos affectés, alertes en cours
  Back->>Tele: dernières mesures de ces enclos
  Back-->>Front: tout l'écran en une réponse
  S->>Front: note une observation
  Front->>Back: POST /api/soins/observations
  Back->>DB: enregistre
  Back-->>Front: 201
  Back-)Back: ObservationSignalée vers le dossier médical
```

## Analyse des risques


## Stack technique

| Partie | Choix | Pourquoi |
|---|---|---|
| Front | Angular | même langage que la télémétrie, gardes de route par rôle |
| Temps réel | WebSocket (STOMP) | les alertes poussées sans recharger, gérées par Spring côté backend |
| Backend | Spring Boot 3, Java 21 | un paquet par bounded context, injection de dépendances pour brancher le domaine de la surveillance sur ses adaptateurs, transactions et événements internes fournis par Spring |
| Télémétrie | NestJS, TypeScript | un service d'entrées et de sorties, léger, où Node est à l'aise |
| Accès aux données | JPA et Flyway côté backend, TypeORM côté télémétrie | les repositories du modèle tactique, et des migrations SQL versionnées |
| Broker | EMQX | MQTT est léger et adapté aux capteurs, et EMQX signale quand un capteur se déconnecte |
| Gateway | Traefik | une seule entrée, HTTPS automatique, configuré depuis docker compose |
| Bases | PostgreSQL et TimescaleDB | PostgreSQL pour le métier et les comptes, TimescaleDB pour les mesures dans le temps |
| Authentification | JWT avec Spring Security | standard, pas de serveur d'identité à faire tourner |
| Tests et CI | JUnit, Jest, GitHub Actions | tests et build à chaque push |
| Déploiement | Docker Compose, nginx pour servir le front | tout se lance avec une commande |

Le backend et la télémétrie n'utilisent pas la même stack, et c'est voulu. Le backend porte la
logique métier et le découpage en bounded contexts, et Spring Boot y apporte un cadre solide pour
les transactions, l'injection de dépendances et l'accès aux données. La télémétrie ne fait que
recevoir, vérifier, enregistrer et republier des messages, un travail d'entrées et de sorties pour
lequel Node est léger et efficace. Les deux ne se parlent que par deux messages MQTT et un appel
HTTP, dont le format est décrit en JSON Schema dans le dossier `contrats`.

On avait d'abord pensé à SQLite. On l'a abandonné : il n'accepte qu'une écriture à la fois alors
que les capteurs écrivent en continu, et il n'a rien de prévu pour les séries temporelles. On a
aussi regardé InfluxDB, mais c'est un autre moteur avec son propre langage de requête, alors que TimescaleDB
reste du PostgreSQL, avec le même SQL et les mêmes outils pour nos deux bases.

Il y a deux bases, une par service. Celle des mesures appartient à la télémétrie. Celle du
backend contient les données métier, avec un schéma par bounded context, et les comptes
utilisateurs. Les comptes ne sont donc jamais dans la même base que les données des capteurs.
Si la base du backend tombe, les mesures continuent d'être enregistrées. Si c'est celle des
mesures, EMQX garde les messages en attente pendant une coupure courte.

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
| Base métier (PostgreSQL) | localhost:5432 |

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
