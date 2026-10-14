# Architecture

## Vue d'ensemble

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
  tele --> ts[("Base des mesures, TimescaleDB")]
  tele -->|"evenements/mesures"| emqx
  emqx -->|"evenements/mesures"| backend["Backend Spring Boot"]
  nav["Navigateur"] -->|"HTTP, WebSocket"| traefik["Traefik"]
  traefik -->|"/"| front["Front Angular"]
  traefik -->|"/api, /ws"| backend
  backend -->|"séries de mesures"| tele
  backend --> pg[("Base du backend, PostgreSQL")]
```

## Pourquoi la télémétrie est un service à part

C'est la partie qui traite les données de la façon la plus différente, avec un flux continu
d'écritures, des séries temporelles et des formats propres à chaque fabricant. Elle traite aussi
chaque capteur selon son importance, comme on le décrit plus bas. La séparer évite qu'une rafale
de messages capteurs ralentisse les écrans des utilisateurs, et les mesures continuent d'être
enregistrées même si le backend redémarre.

Un message brut n'est pas exploitable tel quel. Voici ce qu'envoie la balance de Nayla.

```
capteurs/balance/b12   {"dev": "b12", "w": 92050, "u": "g", "ts": 1759528800}
```

La télémétrie comprend le format du fabricant, vérifie que la valeur est cohérente, retrouve
que b12 est la balance de Nayla et enregistre la mesure. Elle publie ensuite une mesure propre.

```
evenements/mesures   {"subject": {"type": "animal", "id": "nayla"}, "quantity": "weight", "value": 92.05, "unit": "kg", ...}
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

## Les échanges et leurs garanties

### Qui parle à qui

| Canal | Qui écrit | Qui lit | Contenu | QoS | Retenu |
|---|---|---|---|---|---|
| `capteurs/<type>/<id>` | chaque capteur, sous son propre compte | télémétrie, en session persistante | format du fabricant | 0 ou 1 selon le capteur | non |
| `evenements/mesures` | télémétrie, depuis son outbox | backend, en session persistante | `contrats/mesure.schema.json` | 1 | non |
| `evenements/mesures-suspectes` | télémétrie, depuis son outbox | backend, en session persistante | `contrats/mesure-suspecte.schema.json` | 1 | non |
| `evenements/capteurs/<id>` | backend (Registre) | télémétrie | `contrats/association-capteur.schema.json` | 1 | oui |
| HTTP `GET /series` | backend | télémétrie | séries de mesures d'un sujet | | |
| HTTP `/api/...` | front | backend | REST, via Traefik | | |
| WebSocket `/ws` | backend | front | alertes en direct, via Traefik | | |

Le détail de chaque topic, de ses messages et de ses garanties est décrit en AsyncAPI dans
`contrats/asyncapi.yaml`, un fichier que la CI valide à chaque push. Chaque client se connecte au
broker avec son propre compte et n'a accès qu'aux topics de son rôle, décrits dans
`emqx/droits.conf`. Un capteur ne publie que sous son propre identifiant, seule la télémétrie
publie les mesures vérifiées et seul le backend publie les associations.

### Au plus une fois, au moins une fois

Toutes les données n'ont pas la même importance, donc on ne leur donne pas la même garantie.

- **Au plus une fois** (QoS 0) : le message part une fois, sans accusé de réception. Il peut se
  perdre, mais il n'arrive jamais en double. Ça suffit pour une mesure prise toutes les cinq
  minutes, puisque la suivante remplace celle qui manque.
- **Au moins une fois** (QoS 1) : le message est renvoyé tant qu'il n'est pas acquitté. Il
  n'est jamais perdu, mais il peut arriver deux fois. Il faut donc que celui qui le reçoit
  supporte les doublons.

| Donnée | Garantie entre le capteur et EMQX | Pourquoi |
|---|---|---|
| Température et humidité d'enclos | au plus une fois | la suivante arrive 5 min après |
| Température de l'eau | au plus une fois | idem |
| Porte ou clôture | au moins une fois | un « fermée » perdu donne une fausse alerte, un « ouverte » perdu en cache une vraie |
| Compteur de passage | au moins une fois | un passage perdu fausse l'occupation pour toujours |
| Poids | au moins une fois | une pesée est rare |
| Température corporelle | au moins une fois | c'est la santé d'un animal |
| Position GPS | appel HTTP | un appel raté est refait au tour suivant |

Une fois qu'une mesure est acceptée par la télémétrie, elle passe **au moins une fois** jusqu'au
backend, quel que soit le capteur. Une mesure enregistrée ne doit plus jamais se perdre.

Les doublons sont absorbés à chaque étape. La base des mesures refuse une seconde mesure pour le
même capteur, la même grandeur et le même instant. Côté backend, il n'y a jamais plus d'une
alerte active par sujet et par grandeur, donc une mesure reçue deux fois ne crée pas deux
alertes.

On ne vise pas « exactement une fois ». MQTT ne le propose qu'entre un client et le broker
(QoS 2), pas de bout en bout jusqu'à la base. « Au moins une fois » avec des traitements qui
supportent les doublons donne le même résultat, avec un mécanisme plus simple.

Cette différence de traitement ne change pas l'architecture. C'est justement le rôle de la
télémétrie de traiter différemment des données différentes.

Ce qui reste à faire pour tenir ces garanties de bout en bout est suivi dans
[l'analyse des risques](risques.md), notamment la reprise de la télémétrie après un arrêt.

## À l'intérieur du backend

Le backend est un monolithe modulaire, avec un paquet Java par bounded context. Les données n'y
sont pas toutes traitées de la même façon.

- La surveillance est en architecture hexagonale, pour que les règles d'alerte se testent sans
  base ni broker.
- Les formulaires passent par des contrôleurs qui vérifient le jeton et les données, puis
  enregistrent.
- Les tableaux de bord ne font que lire et assembler ce que savent les autres modules et la
  télémétrie.

```mermaid
flowchart LR
  emqx(["EMQX"])
  tele(["Service de télémétrie"])
  traefik(["Traefik"])
  pg[("Base du backend")]
  subgraph backend["Backend Spring Boot"]
    ecoute["Écoute de evenements/mesures"]
    api["Contrôleurs REST et WebSocket"]
    surveillance["Surveillance"]
    registre["Registre"]
    soins["Soins quotidiens"]
    medical["Dossier médical"]
    tdb["Tableaux de bord"]
    auth["Authentification"]
    notif["Notifications"]
  end
  emqx --> ecoute
  ecoute -.->|"MesureEnregistrée"| surveillance
  registre -.->|"association capteur, topic retenu"| emqx
  traefik --> api
  surveillance -.->|"AlerteDéclenchée"| notif
  soins -.->|"ObservationSignalée"| medical
  api --> auth & soins & medical & surveillance & tdb
  tdb --> registre & surveillance & soins & medical
  tdb -->|"séries"| tele
  notif -->|"push"| api
  backend --> pg
```

Les flèches pleines sont des appels, les pointillés des événements.

Les modules se parlent de deux façons. Pour poser une question, un module appelle le service
que l'autre expose. Pour annoncer un fait, il émet un événement du domaine, sans savoir qui
l'écoute. Un module ne lit jamais les tables d'un autre. C'est ce qui garde les bounded
contexts séparés, et ce qui permettrait d'en sortir un en service à part plus tard, comme on
l'a fait pour la télémétrie.

## Le front

Une seule application Angular. Après la connexion, le rôle contenu dans le jeton décide de la
vue affichée. Chaque écran fait un seul appel au backend, qui assemble les données de
plusieurs modules et de la télémétrie. Le front reste simple et les droits sont vérifiés une
seule fois.

| Vue | Ce qu'on y voit | Appel principal |
|---|---|---|
| Soigneur | ses enclos du jour, les dernières mesures, les alertes en cours, un formulaire d'observation | `GET /api/tableaux/soigneur` |
| Vétérinaire | la fiche d'un animal, l'historique de ses mesures, ses alertes, ses consultations, le réglage des seuils | `GET /api/tableaux/veterinaire/animaux/:id` |
| Direction | les indicateurs du refuge, les incidents par semaine, l'occupation sur 12 mois, les capteurs muets | `GET /api/tableaux/direction` |

Les alertes arrivent en direct par WebSocket, sans recharger la page.

## Deux flux en détail

Une porte reste ouverte :

```mermaid
sequenceDiagram
  participant Capteur as Capteur de porte
  participant EMQX
  participant Tele as Télémétrie
  participant Surveillance
  participant Notifications
  participant Front as Front soigneur
  Capteur->>EMQX: publie "porte ouverte" (QoS 1)
  EMQX->>Tele: message brut
  Tele->>Tele: traduit, vérifie, retrouve l'enclos, enregistre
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
  participant DB as Base du backend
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

## Stack technique

| Partie | Choix | Pourquoi |
|---|---|---|
| Front | Angular | même langage que la télémétrie, gardes de route par rôle |
| Temps réel | WebSocket (STOMP) | les alertes poussées sans recharger, gérées par Spring côté backend |
| Backend | Spring Boot 3, Java 21 | un paquet par bounded context, injection de dépendances pour brancher le domaine de la surveillance sur ses adaptateurs, transactions et événements internes fournis par Spring |
| Télémétrie | NestJS, TypeScript | un service d'entrées et de sorties, léger, où Node est à l'aise |
| Accès aux données | JPA et Flyway côté backend, TypeORM côté télémétrie | les repositories du modèle tactique, et des migrations SQL versionnées |
| Broker | EMQX | MQTT est léger et adapté aux capteurs. EMQX gère les sessions persistantes, les messages retenus, les comptes et les droits par topic dont on se sert |
| Gateway | Traefik | une seule entrée côté web, configurée depuis docker compose |
| Bases | TimescaleDB et PostgreSQL | TimescaleDB pour les mesures dans le temps, PostgreSQL pour le reste du métier et les comptes |
| Authentification | JWT avec Spring Security | standard, pas de serveur d'identité à faire tourner |
| Contrats | JSON Schema | le format des messages écrit une seule fois, vérifié des deux côtés |
| Tests et CI | JUnit, Jest, GitHub Actions | tests et build à chaque push |
| Déploiement | Docker Compose, nginx pour servir le front | tout se lance avec une commande |

## Nos choix et les alternatives écartées

### Deux langages

Le backend et la télémétrie n'utilisent pas la même stack, et c'est voulu. Le backend porte la
logique métier et le découpage en bounded contexts, et Spring Boot y apporte un cadre solide pour
les transactions, l'injection de dépendances et l'accès aux données. La télémétrie ne fait que
recevoir, vérifier, enregistrer et republier des messages, un travail d'entrées et de sorties pour
lequel Node est léger et efficace. Les deux ne se parlent que par deux messages MQTT et un appel
HTTP, dont le format est décrit en JSON Schema dans le dossier `contrats`. Le prix à payer est
deux chaînes d'outils, Maven et npm.

### Un seul broker

EMQX sert à la fois pour les capteurs et pour les événements entre la télémétrie et le backend.
Un second broker n'aurait d'intérêt que s'il apportait une fonctionnalité dont on a besoin et
qu'EMQX n'a pas.

| Broker | Ce qu'il apporterait | Pourquoi on ne le prend pas |
|---|---|---|
| Kafka | relire l'historique des messages, de très gros volumes | l'historique est déjà dans TimescaleDB, et notre volume est faible |
| RabbitMQ ou ActiveMQ Artemis | nouveaux essais et file des messages qu'on n'arrive pas à traiter | on obtient la même chose avec une table des messages rejetés et un envoi fiable depuis la télémétrie |

Si le refuge grandissait au point d'avoir besoin de relire les messages ou de traiter les règles
d'alerte en continu sur des fenêtres de temps, Kafka deviendrait pertinent.

### Deux bases

Toutes nos données sont des données métier, mesures comprises. On les range dans deux bases
parce qu'elles n'ont pas le même profil.

| Base | Ce qu'elle contient | Appartient à |
|---|---|---|
| Base des mesures (TimescaleDB) | les mesures dans le temps, écrites en continu | la télémétrie |
| Base du backend (PostgreSQL) | registre, surveillance, soins, dossier médical et comptes, avec un schéma par module | le backend |

Les comptes ne sont donc jamais dans la même base que les mesures. Si la base du backend tombe,
les mesures continuent d'être enregistrées.

On avait d'abord pensé à SQLite. On l'a abandonné : il n'accepte qu'une écriture à la fois alors
que les capteurs écrivent en continu, et il n'a rien de prévu pour les séries temporelles. On a
aussi regardé InfluxDB, mais c'est un autre moteur avec son propre langage de requête, alors que
TimescaleDB reste du PostgreSQL, avec le même SQL et les mêmes outils pour nos deux bases.

### Un monolithe modulaire en paquets

Les modules du backend sont des paquets d'un seul projet Maven, plutôt qu'un projet Maven par
module. C'est plus simple à construire et suffisant pour notre taille. La contrepartie est que
rien n'empêche un module d'en importer un autre. On le vérifiera par un test d'architecture
dans la CI, qui échouera si un module touche à l'intérieur d'un autre.

### Pas de serveur d'identité

Les comptes et les rôles sont gérés par le module Authentification avec Spring Security et des
jetons JWT. Un serveur comme Keycloak apporterait la connexion unique et la double
authentification, mais c'est un service de plus à faire tourner pour trois rôles et un système
interne.

### Des tableaux assemblés à la demande

Chaque vue est assemblée au moment où on l'ouvre, à partir des modules et de la télémétrie. Une
séparation complète entre écriture et lecture, avec des vues tenues à jour par les événements,
serait plus rapide à grande échelle. À notre taille, l'assemblage à la demande reste rapide et
bien plus simple. Les tendances sur plusieurs mois seront précalculées par TimescaleDB.
