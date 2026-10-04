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
| Température et humidité de l'enclos | capteur d'enclos | MQTT | toutes les 5 min | Ingestion |
| Température de l'eau du bassin | sonde de bassin | MQTT | toutes les 5 min | Ingestion |
| Poids | balance ou mangeoire connectée | MQTT | à chaque pesée | Ingestion |
| Température corporelle | capteur individuel | MQTT | toutes les 15 min | Ingestion |
| Position GPS | balise de l'animal | on interroge l'API du fabricant | toutes les 15 min | Ingestion |
| Présence dans un enclos collectif | compteur de passage | MQTT | à chaque passage | Ingestion |
| Porte ou clôture | capteur de porte | MQTT | à chaque ouverture ou fermeture | Ingestion |
| État des capteurs | broker MQTT | message envoyé quand un capteur se déconnecte | quand un capteur tombe | Ingestion |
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
et le vocabulaire restent cohérents. Dans notre backend, un bounded context correspond à un
module, pas à un microservice.

| Bounded context | Ce dont il s'occupe | Type de sous-domaine |
|---|---|---|
| Surveillance | appliquer les règles aux mesures, déclencher et suivre les alertes | cœur |
| Ingestion | recevoir les mesures des capteurs et du GPS, les valider, les rattacher à un sujet | support |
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
  ingestion["Ingestion"]
  registre["Registre"]
  surveillance["Surveillance"]
  soins["Soins quotidiens"]
  medical["Dossier médical"]
  tdb["Tableaux de bord"]
  notif["Notifications"]
  auth["Authentification"]

  capteurs -->|"couche anticorruption"| ingestion
  gpsApi -->|"couche anticorruption"| ingestion
  registre -->|"quel capteur pour quel sujet"| ingestion
  ingestion -->|"MesureEnregistrée"| surveillance
  registre -->|"AnimalTransféré"| surveillance
  surveillance -->|"AlerteDéclenchée"| notif
  soins -->|"ObservationSignalée"| medical
  registre --> tdb
  surveillance --> tdb
  auth -.->|"rôle de l'utilisateur"| tdb
```

Les capteurs et l'API GPS imposent leur propre format. Ingestion sert de couche
anticorruption : ces formats ne sortent jamais d'Ingestion, et le reste du système ne connaît
que des Mesure. Changer de modèle de capteur ne touche donc qu'un seul contexte.

### Modèle à l'intérieur des contextes

| Notion | Chez nous |
|---|---|
| Entité | Animal, Enclos, Capteur : identifiés par un identifiant qui ne change pas |
| Value object | Mesure (valeur, unité, date), PlageNormale (min, max), ZoneGPS : définis par leur valeur, jamais modifiés |
| Agrégat | ProfilDeSurveillance regroupe les règles d'un sujet (plages normales, tendances, zone) et on ne modifie une règle qu'en passant par lui ; Alerte gère son propre cycle de vie |
| Repository | un par agrégat, par exemple AlerteRepository : le domaine ne voit que l'interface, TypeORM est derrière |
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

Les capteurs publient leurs mesures en MQTT sur un broker EMQX, auquel le backend s'abonne.
La balise GPS est l'exception : on interroge l'API de son fabricant toutes les 15 minutes.
Côté web, tout passe par Traefik, qui envoie `/` vers le front Angular et `/api` et `/ws`
vers le backend. Au total, cinq conteneurs, dont deux qu'on code nous-mêmes.

```mermaid
flowchart LR
  nav["Navigateur"] -->|"HTTPS, WebSocket"| traefik["Traefik"]
  capteurs["Capteurs"] -->|"MQTT"| emqx["EMQX"]
  traefik -->|"/"| front["Front Angular"]
  traefik -->|"/api, /ws"| backend["Backend NestJS"]
  emqx -->|"capteurs/#"| backend
  backend -->|"toutes les 15 min"| gps["API GPS du fabricant"]
  backend --> pg[("PostgreSQL + TimescaleDB")]
```

### À l'intérieur du backend

Le backend est un monolithe modulaire : un module NestJS par bounded context. Les données n'y
sont pas toutes traitées de la même façon :

- les mesures passent par un pipeline : traduire le message du capteur, vérifier que la valeur
  est plausible, retrouver le sujet concerné, enregistrer ;
- la surveillance est en architecture hexagonale, pour que les règles d'alerte se testent sans
  base ni broker ;
- les tableaux de bord ne font que lire et assembler ce que les autres modules savent.

```mermaid
flowchart LR
  emqx(["EMQX"])
  gps(["API GPS"])
  traefik(["Traefik"])
  pg[("PostgreSQL")]
  subgraph backend["Backend NestJS"]
    ingestion["Ingestion"]
    api["Contrôleurs REST et WebSocket"]
    surveillance["Surveillance"]
    registre["Registre"]
    soins["Soins"]
    medical["Dossier médical"]
    tdb["Tableaux de bord"]
    auth["Auth"]
    notif["Notifications"]
  end
  emqx --> ingestion
  gps --> ingestion
  traefik --> api
  ingestion -->|"quel sujet ?"| registre
  ingestion -.->|"MesureEnregistrée"| surveillance
  surveillance -.->|"AlerteDéclenchée"| notif
  soins -.->|"ObservationSignalée"| medical
  api --> auth & soins & medical & surveillance & tdb
  tdb --> registre & surveillance
  notif -->|"push"| api
  backend --> pg
```

Flèches pleines : un module en appelle un autre. Pointillés : un événement du domaine.

Les modules se parlent de deux façons. Pour poser une question, un module appelle le service
que l'autre expose. Pour annoncer un fait, il émet un événement du domaine, sans savoir qui
l'écoute. Un module ne lit jamais les tables d'un autre : c'est ce qui garde les bounded
contexts séparés, et ce qui permettrait d'en sortir un en service à part plus tard.

Une évolution qu'on envisage justement : sortir l'ingestion dans un microservice de
télémétrie. Il continuerait d'enregistrer les mesures pendant un redémarrage du backend, et
on pourrait le dimensionner à part si le nombre de capteurs augmente. En contrepartie, il
faudrait un service de plus et faire passer par le broker la communication entre les deux.
On n'a pas encore tranché : pour l'instant le volume reste faible, et le module suffit.

### Le front

Une seule application Angular. Après la connexion, le rôle contenu dans le jeton décide de la
vue affichée. Chaque écran fait un seul appel au backend, qui assemble les données de
plusieurs modules : le front reste simple et les droits sont vérifiés une seule fois.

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
  participant Ingestion
  participant Surveillance
  participant Notifications
  participant Front as Front soigneur
  Capteur->>EMQX: publie "porte ouverte"
  EMQX->>Ingestion: message
  Ingestion->>Ingestion: valide, retrouve l'enclos, enregistre
  Ingestion-)Surveillance: MesureEnregistrée
  Surveillance->>Surveillance: ouverte depuis plus de 15 min ?
  Surveillance-)Notifications: AlerteDéclenchée
  Notifications->>Front: alerte en direct
```

Une soigneuse se connecte et note une observation (les appels passent par Traefik, omis ici) :

```mermaid
sequenceDiagram
  participant S as Soigneuse
  participant Front as Front Angular
  participant Back as Backend
  participant DB as PostgreSQL
  S->>Front: identifiants
  Front->>Back: POST /api/auth/login
  Back->>DB: vérifie le compte
  Back-->>Front: jeton avec le rôle soigneur
  Front->>Back: GET /api/tableaux/soigneur
  Back->>DB: enclos affectés, dernières mesures, alertes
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
| Front | Angular | même logique de modules et d'injection de dépendances que NestJS, gardes de route par rôle |
| Temps réel | WebSocket (Socket.IO) | les alertes poussées sans recharger, intégré à NestJS |
| Backend | NestJS | les modules suivent les bounded contexts, client MQTT intégré |
| Accès aux données | TypeORM | intégré à NestJS, les repositories du modèle tactique |
| Broker | EMQX | MQTT est léger et adapté aux capteurs, et EMQX signale quand un capteur se déconnecte |
| Gateway | Traefik | une seule entrée, HTTPS automatique, configuré depuis docker compose |
| Base | PostgreSQL + TimescaleDB | un seul moteur, du SQL partout, et l'extension TimescaleDB pour les mesures dans le temps |
| Authentification | JWT dans le backend | standard, pas de serveur d'identité à faire tourner |
| Tests et CI | Jest, GitHub Actions | tests et build à chaque push |
| Déploiement | Docker Compose, nginx pour servir le front | tout se lance avec une commande |

On avait d'abord pensé à SQLite. On l'a abandonné : il n'accepte qu'une écriture à la fois alors
que les capteurs écrivent en continu, et il n'a rien de prévu pour les séries temporelles. On a
aussi regardé InfluxDB, mais il fallait un second moteur de base et un autre langage de requête,
pour un volume de données qui reste faible.

Il n'y a qu'une base, avec un schéma par bounded context. Les comptes utilisateurs sont dans
leur propre schéma, et chaque module a son propre rôle PostgreSQL : le module qui reçoit les
capteurs n'a aucun droit sur les comptes. Si la base tombe, tout s'arrête. C'est un risque
assumé, traité dans l'analyse des risques : redémarrage automatique, sauvegardes, et EMQX
garde les messages en attente pendant une coupure courte.
