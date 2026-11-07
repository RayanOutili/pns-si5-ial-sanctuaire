# Architecture

## Vue d'ensemble

Les capteurs publient leurs mesures en MQTT sur un broker EMQX. Un service de télémétrie les
reçoit, les traduit, les vérifie, les enregistre dans sa propre base et les republie propres
pour le backend. Côté web, tout passe par Traefik, qui envoie `/api` vers le backend et `/`
vers le front Angular servi par nginx. On code trois applications, le front, le backend et la télémétrie.

```mermaid
flowchart LR
  capteurs["Capteurs"] -->|"MQTT"| emqx["EMQX"]
  emqx -->|"capteurs/#"| tele["Service de télémétrie"]
  tele -.->|"toutes les 15 min"| gps["API GPS du fabricant"]
  tele --> ts[("Base des mesures, TimescaleDB")]
  tele -->|"mesures, mesures suspectes, battement"| emqx
  emqx -->|"mesures, mesures suspectes, battement"| backend["Backend Spring Boot"]
  backend -->|"associations retenues"| emqx
  emqx -->|"associations des capteurs"| tele
  nav["Navigateur"] -->|"HTTP, flux d'alertes"| traefik["Traefik"]
  traefik -->|"/"| front["Front Angular, nginx"]
  traefik -->|"/api"| backend
  backend -->|"séries de mesures en HTTP"| tele
  backend --> pg[("Base du backend, PostgreSQL")]
```

Les traits pleins existent dans le code, les pointillés sont ce qui reste à construire. Seule
l'interrogation de l'API GPS du fabricant reste en pointillés.

### Ce qui tourne aujourd'hui

| Partie | État |
|---|---|
| EMQX, avec comptes et droits par topic | en place |
| Ms télémétrie : traduction, vérification, enregistrement, outbox, messages rejetés, mesures suspectes, battement de cœur, API de séries | en place pour trois modèles de capteur, la sonde de bassin, la balance et le capteur de porte |
| Base des mesures (TimescaleDB) et base du backend (PostgreSQL) | en place, schéma géré par migrations dans les deux cas |
| Backend, module Registre : enclos, animaux, affectations, soigneurs, capteurs avec leur fréquence attendue, et publication de leurs associations | en place, avec l'API `/api/registre` |
| Backend, module Surveillance : plages normales, tolérance, durée minimale même sans nouvelle mesure, alertes et leur prise en charge, télémétrie muette et capteurs muets, flux en direct des alertes | en place, avec les API `/api/alertes`, `/api/alertes/flux`, `/api/surveillance/profils` et `/api/surveillance/telemetrie` |
| Backend, relais de l'historique des mesures vers la télémétrie | en place, avec l'API `/api/series` |
| Backend, module Soins quotidiens : observations et repas, signalement d'une observation | en place, avec l'API `/api/soins` |
| Backend, module Dossier médical : consultations, traitements, observations signalées, journal des modifications | en place, avec l'API `/api/dossier-medical` |
| Front Angular : espaces soigneur, vétérinaire et direction, mis à jour en direct | en place, servi par nginx |
| Traefik | route `/api` vers le backend et `/` vers le front |
| Simulateurs de la sonde de bassin, de la balance et du capteur de porte | en place |
| Authentification et protection des routes par rôle | à venir |
| Balises GPS | à venir |

Le reste du document décrit l'architecture visée, en disant ce qui n'est pas encore construit.

## Pourquoi la télémétrie est un service à part

C'est la partie qui traite les données de la façon la plus différente, avec un flux continu
d'écritures, des séries temporelles et des formats propres à chaque fabricant. Elle traite aussi
chaque capteur selon son importance, comme on le décrit plus bas. La séparer évite qu'une rafale
de messages capteurs ralentisse les écrans des utilisateurs, et les mesures continuent d'être
enregistrées même si le backend redémarre.

Un message brut n'est pas exploitable tel quel. Voici ce qu'envoie la balance de Nayla.

```
capteurs/balance/b12   {"dev": "b12", "w": 9500, "u": "g", "ts": 1791574860}
```

La télémétrie comprend le format du fabricant, vérifie que la valeur est cohérente, retrouve
que b12 est la balance de Nayla et enregistre la mesure. Elle publie ensuite une mesure propre.

```
evenements/mesures   {"subject": {"type": "animal", "id": "nayla"}, "quantity": "weight", "value": 9.5, "unit": "kg", ...}
```

Le backend s'abonne à ce second topic, jamais aux capteurs. S'il lisait les messages bruts, il
devrait refaire ces étapes. La logique serait alors en double, et les deux pourraient se
contredire, par exemple avec une alerte déclenchée sur une valeur que la télémétrie a rejetée.
On passe par EMQX plutôt que par un appel direct pour deux raisons. Si le backend est arrêté,
le broker garde les messages et les lui donne au redémarrage, et la télémétrie n'a pas besoin
de savoir qui écoute.

Pour savoir quel capteur appartient à quel animal, la télémétrie s'appuie sur le Registre, qui
publie chaque association sur un topic retenu d'EMQX. Le broker garde le dernier message, et la
télémétrie le récupère dès son démarrage, avant de traiter la moindre mesure.

Tout message qui n'aboutit pas à une mesure est gardé avec sa raison. La télémétrie en distingue
quatre sortes.

| Sorte | Quand | Ce qu'on en fait |
|---|---|---|
| `unreadable` | pas du JSON, format ou unité inconnus, type de capteur inconnu, identifiant du message différent de celui du topic | gardé dans la table des messages rejetés |
| `unknown_sensor` | capteur absent du Registre, ou déclaré pour une autre grandeur | gardé dans la table des messages rejetés |
| `inconsistent` | valeur non numérique, date invalide, date plus de 5 minutes dans le futur | gardé dans la table des messages rejetés |
| `out_of_sensor_range` | valeur en dehors de ce que le capteur sait mesurer | gardé, et signalé au backend comme mesure suspecte |

Les messages rejetés se consultent sur `GET /rejets` du ms télémétrie, avec les paramètres
`limite` et `type`. Cette route sert à l'équipe et n'est pas exposée par Traefik, et le port de
la télémétrie n'est ouvert que sur la machine qui fait tourner Docker.

En contrepartie, il y a un service de plus à déployer, et les tableaux de bord devront demander
les séries de mesures à la télémétrie au lieu de les lire directement. Elle les sert déjà sur
`GET /series`, décrit plus bas.

## Les échanges et leurs garanties

### Qui parle à qui

| Canal | Qui écrit | Qui lit | Contenu | QoS | Retenu |
|---|---|---|---|---|---|
| `capteurs/<type>/<id>`, avec `sonde-bassin`, `balance` ou `porte` | chaque capteur, sous son propre compte | télémétrie, en session persistante | format du fabricant | 0 ou 1 selon le capteur | non |
| `evenements/mesures` | télémétrie, depuis son outbox | backend, en session persistante | `contrats/mesure.schema.json` | 1 | non |
| `evenements/mesures-suspectes` | télémétrie, depuis son outbox | backend, en session persistante | `contrats/mesure-suspecte.schema.json` | 1 | non |
| `evenements/telemetrie/vie` | télémétrie, directement, sans outbox | backend, par une connexion dédiée sans session | `contrats/telemetrie-vie.schema.json` | 0 | non |
| `evenements/capteurs/<id>` | backend (Registre) | télémétrie, par une connexion à part sans session | `contrats/association-capteur.schema.json` | 1 | oui |
| HTTP `GET /rejets` | l'équipe, depuis la machine locale | télémétrie | messages capteurs rejetés | | |
| HTTP `GET /series` et `GET /series/derniere` | backend, qui les relaie sur `/api/series` | télémétrie | historique et dernières mesures d'un sujet | | |
| HTTP `/api/...` | front | backend, via Traefik | REST | | |
| HTTP `GET /api/alertes/flux`, événements envoyés par le serveur | backend | front, via Traefik | chaque alerte ouverte, prise en charge ou fermée | | |

Le détail de chaque topic, de ses messages et de ses garanties est décrit en AsyncAPI dans
`contrats/asyncapi.yaml`, un fichier que la CI valide à chaque push. Chaque client se connecte au
broker avec son propre compte et n'a accès qu'aux topics de son rôle, décrits dans
`emqx/droits.conf`. Un capteur ne publie que sous son propre identifiant, seule la télémétrie
publie les mesures vérifiées et son battement de cœur, et seul le backend publie les associations.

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

Seuls la sonde de bassin, la balance et le capteur de porte ont aujourd'hui un traducteur dans
la télémétrie. Les simulateurs de la balance et de la porte publient en QoS 1, comme le tableau le
prévoit. Celui de la sonde de bassin publie lui aussi en QoS 1, alors que la garantie visée pour
la température de l'eau est QoS 0. Ça ne pose pas de problème, puisque la télémétrie s'abonne en
QoS 1 et accepte donc les deux.

Une fois qu'une mesure est acceptée par la télémétrie, elle passe **au moins une fois** jusqu'au
backend, quel que soit le capteur. Une mesure enregistrée ne doit plus jamais se perdre. C'est le
rôle de l'outbox, décrite plus bas.

Les doublons sont absorbés à chaque étape. La base des mesures refuse une seconde mesure pour le
même capteur, la même grandeur et le même instant. Côté backend, il n'y a jamais plus d'une
alerte active par sujet, par grandeur et par type d'alerte, donc une mesure reçue deux fois ne
crée pas deux alertes.

On ne vise pas « exactement une fois ». MQTT ne le propose qu'entre un client et le broker
(QoS 2), pas de bout en bout jusqu'à la base. « Au moins une fois » avec des traitements qui
supportent les doublons donne le même résultat, avec un mécanisme plus simple.

Cette différence de traitement ne change pas l'architecture. C'est justement le rôle de la
télémétrie de traiter différemment des données différentes.

### L'outbox, pour ne pas perdre une mesure enregistrée

Enregistrer la mesure puis la publier sont deux écritures vers deux systèmes. Si la télémétrie
s'arrête entre les deux, la mesure est en base mais le backend ne la verra jamais. On évite ça
avec une table `outbox` dans la base des mesures.

1. La mesure et le message à publier sont écrits dans la même transaction. Si la mesure existe
   déjà, rien n'est écrit dans l'outbox.
2. Un relais lit les messages pas encore publiés, du plus ancien au plus récent, et les publie
   en QoS 1 sur le broker. Il part tout de suite après l'enregistrement et repasse chaque
   seconde, pour rattraper ce qui n'a pas pu partir.
3. Une fois le message confirmé par le broker, le relais le marque comme publié.

Si la télémétrie s'arrête entre la publication et le marquage, le message repart une seconde
fois, et le backend le supporte. Les messages publiés restent un jour dans l'outbox, puis sont
purgés. Le message d'une mesure suspecte passe par le même chemin, dans la même transaction que
la ligne de la table des messages rejetés.

### La reprise de la télémétrie après un arrêt

La télémétrie doit pouvoir s'arrêter ou perdre sa base sans perdre une mesure.

- **Session persistante** : elle se connecte toujours avec le même identifiant et une session
  qui dure un jour. Pendant son arrêt, EMQX met les messages de côté, dans une file de 50 000
  messages par session, et les lui redonne à la reconnexion.
- **Accusé après l'enregistrement** : elle traite un message à la fois et ne l'acquitte
  qu'une fois la mesure en base. Un message rejeté est acquitté, puisqu'il est gardé dans la
  table des messages rejetés.
- **Pause si la base tombe** : si l'enregistrement échoue, la télémétrie coupe sa connexion sans
  acquitter, donc EMQX redonnera le message. Elle teste la base toutes les 5 secondes et ne
  reprend que quand elle répond. Pendant la pause, `/sante` répond 503.
- **Annuaire chargé avant les mesures** : EMQX redonne les mesures en attente dès la
  reconnexion. Si l'annuaire des capteurs n'était pas encore chargé, elles seraient rejetées
  comme venant d'un capteur inconnu. La télémétrie lit donc d'abord les associations, par une
  connexion à part, et n'ouvre celle des capteurs qu'une fois l'annuaire chargé. L'annuaire est
  prêt quand plus aucune association n'arrive depuis une demi-seconde, ou au bout de 5 secondes
  au plus.
- **Une seule instance** : l'abonnement est simple et pas partagé. C'est un choix, expliqué plus
  bas.

Côté EMQX, trois réglages rendent ça possible : les sessions durent un jour, les files vont à
50 000 messages, et les messages retenus sont écrits sur disque, pour que les associations des
capteurs survivent à un redémarrage du broker.

### Le battement de cœur de la télémétrie

Si la télémétrie s'arrête, plus aucune mesure n'arrive et plus aucune alerte ne peut s'ouvrir,
sans que rien ne le dise. Elle publie donc un petit message, son battement de cœur, sur
`evenements/telemetrie/vie`, toutes les 30 secondes par défaut (variable
`HEARTBEAT_INTERVAL_SECONDS`). Il contient le nom du service et la date d'envoi, au format de
`contrats/telemetrie-vie.schema.json`.

Ce message n'a pas les mêmes garanties que les mesures, et c'est voulu.

- **QoS 0 et pas d'outbox** : un battement perdu n'a aucune conséquence, le suivant arrive 30
  secondes après. Le rejouer serait même nuisible.
- **Pas de rejeu hors connexion** : la connexion de publication de la télémétrie jette un
  message de QoS 0 envoyé quand elle est coupée, au lieu de le garder pour l'envoyer d'un coup
  à la reconnexion. Sans ça, une rafale de vieux battements masquerait le silence qui vient de
  se produire.
- **Côté backend, une session propre** : le backend s'abonne par une connexion dédiée, sans
  session persistante et en QoS 0, pour que le broker ne garde aucun battement pendant une
  coupure du backend, pour la même raison.
- **Pas de battement en pause** : quand la télémétrie est en pause parce que sa base est
  indisponible, elle ne publie pas de battement, pour que le backend le voie.

Les règles qui transforment ce silence en alerte sont décrites avec
[la surveillance](#le-silence-télémétrie-muette-et-capteurs-muets).

## Les séries de mesures

La télémétrie sert l'historique de ses mesures par deux routes HTTP. Elles sont destinées au
backend, qui assemblera les courbes des tableaux de bord. Elles ne passent pas par Traefik, et
le port de la télémétrie n'est ouvert que sur la machine qui fait tourner Docker. Le backend ne
les appelle pas encore.

| Route | Paramètres | Réponse |
|---|---|---|
| `GET /series` | `type` (`enclosure` ou `animal`), `id`, `grandeur` (`water_temperature`, `weight` ou `door_state`), `depuis`, `jusqua`, `pas` (`brut`, `heure` ou `jour`), tous obligatoires | pour le pas brut, une liste de points `date`, `valeur`, `unite`. Pour `heure` et `jour`, une liste de tranches `date` (début de la tranche), `moyenne`, `minimum`, `maximum`, `nombre`, `unite` |
| `GET /series/derniere` | `type`, `id` | la dernière mesure de chaque grandeur du sujet : `grandeur`, `valeur`, `unite`, `date`, `capteur`. Une grandeur sans mesure n'apparaît pas |

Les dates s'écrivent en ISO 8601, par exemple `2026-10-01` (minuit UTC) ou
`2026-10-01T08:30:00Z`. `depuis` est inclus, `jusqua` est exclu, et `depuis` doit précéder
`jusqua`. Les tranches d'une heure et d'un jour sont alignées sur l'UTC : un jour va de minuit à
minuit UTC. Quand `depuis` tombe au milieu d'une tranche, la réponse commence au début de cette
tranche.

Deux plafonds protègent la base et la mémoire. Le pas brut n'accepte qu'une fenêtre de 7 jours
au plus, et aucune réponse ne dépasse 5000 points. Au-delà, la télémétrie répond 400 en
demandant de réduire la fenêtre ou de prendre un pas plus large. Les autres erreurs de
paramètres (manquant, répété, date invalide, grandeur ou pas inconnus, identifiant de plus de 200
caractères) donnent aussi un 400 avec un message en français.

### Des agrégats continus plutôt que des moyennes calculées à la demande

Calculer une moyenne par heure ou par jour sur des mois de mesures brutes à chaque requête serait
lent. Les pas `heure` et `jour` lisent donc deux agrégats continus de TimescaleDB,
`measurements_hourly` et `measurements_daily`, que la base tient à jour toute seule. Ils sont
déclarés en agrégation temps réel : ce qui n'est pas encore calculé est repris à la volée depuis
la table brute, donc une réponse inclut les mesures les plus récentes. Deux politiques de
rafraîchissement les mettent à jour, toutes les 30 minutes pour les heures et toutes les heures
pour les jours, en laissant de côté la dernière heure ou le dernier jour, que le temps réel complète. Elles
reprennent aussi tout l'historique, y compris les mesures qui arrivent en retard.

La migration crée les deux vues sans données, parce que TypeORM joue ses migrations dans une
transaction et que TimescaleDB interdit de remplir un agrégat dans ce cas. Les mesures déjà en
base sont reprises par la première passe des politiques, et d'ici là le temps réel relit la table
brute.

## À l'intérieur du backend

Le backend est un monolithe modulaire, avec un paquet Java par bounded context. Les données n'y
sont pas toutes traitées de la même façon.

- La surveillance est en architecture hexagonale, pour que les règles d'alerte se testent sans
  base ni broker. Les soins quotidiens et le dossier médical ont eux aussi un domaine testé sans
  Spring.
- Les formulaires passent par des contrôleurs qui vérifient les données, puis enregistrent. Ils
  vérifieront aussi le jeton quand l'authentification sera en place.
- Les tableaux de bord ne font que lire et assembler ce que savent les autres modules et la
  télémétrie.

```mermaid
flowchart LR
  emqx(["EMQX"])
  tele(["Service de télémétrie"])
  traefik(["Traefik"])
  pg[("Base du backend")]
  subgraph backend["Backend Spring Boot"]
    ecoute["Écoute des mesures, des mesures suspectes et du battement"]
    api["Contrôleurs REST"]
    surveillance["Surveillance"]
    registre["Registre"]
    soins["Soins quotidiens"]
    medical["Dossier médical"]
    tdb["Tableaux de bord"]
    auth["Authentification"]
    notif["Notifications"]
  end
  emqx --> ecoute
  ecoute -->|"mesure vérifiée, battement"| surveillance
  surveillance -->|"sujets, occupants, capteurs"| registre
  soins -->|"existence de l'animal"| registre
  medical -->|"existence de l'animal"| registre
  registre -.->|"association capteur, topic retenu"| emqx
  traefik --> api
  surveillance -.->|"AlerteDéclenchée"| notif
  soins -.->|"ObservationSignalée"| medical
  api --> registre & surveillance & soins & medical
  api --> auth & tdb
  tdb --> registre & surveillance & soins & medical
  tdb -->|"séries"| tele
  notif -->|"push"| api
  backend --> pg
  classDef avenir stroke-dasharray: 5 5
  class tdb,auth,notif avenir
```

Les flèches pleines sont des appels, les pointillés des événements. Les blocs en pointillés ne
sont pas encore construits. Aujourd'hui, `AlerteDéclenchée` est émis par la surveillance mais son
seul écouteur inscrit l'alerte dans les logs.

Le Registre répond à trois questions des autres modules : un animal ou un enclos existe-t-il,
quels animaux vivent dans un enclos, et quels capteurs sont installés avec leur fréquence
attendue.

Les modules se parlent de deux façons. Pour poser une question, un module appelle le service
que l'autre expose, comme la surveillance qui demande au Registre si un sujet existe et quels
animaux vivent dans un enclos. Pour annoncer un fait, il émet un événement du domaine, sans
savoir qui l'écoute. Un module ne lit jamais les tables d'un autre. C'est ce qui garde les
bounded contexts séparés, et ce qui permettrait d'en sortir un en service à part plus tard,
comme on l'a fait pour la télémétrie.

Le backend s'abonne à `evenements/mesures` et `evenements/mesures-suspectes` avec un compte et
une session persistante, et à `evenements/telemetrie/vie` par une connexion dédiée sans session.
Chaque message est vérifié contre son schéma du dossier `contrats`. Un message illisible ou qui
ne respecte pas son contrat, battement compris, n'est pas perdu : il est gardé avec sa raison
dans une table de la base du backend, `monitoring.rejected_message`.

### La surveillance

Une mesure vérifiée est évaluée contre la plage normale de son sujet, quand il en a une pour
cette grandeur. Trois réglages par plage, modifiables par l'API :

- **le minimum et le maximum** acceptables ;
- **la tolérance** : une alerte s'ouvre dès que la valeur sort de la plage, mais elle ne se
  ferme toute seule que quand la valeur revient d'au moins la tolérance à l'intérieur. Une
  valeur qui oscille autour du seuil ne produit donc pas des alertes en rafale ;
- **la durée minimale** : la valeur doit rester hors plage pendant ce temps avant qu'une alerte
  s'ouvre. Le début du dépassement est gardé en base, un redémarrage ne remet pas le chrono à
  zéro.

L'évaluation se fait à l'arrivée d'une mesure, avec la date portée par la mesure. Un capteur à
événements, comme celui d'une porte, ne renvoie pourtant rien tant que son état ne change pas.
Le dépassement garde donc sa dernière valeur, et une tâche planifiée ouvre l'alerte dès que la
durée minimale est écoulée, même sans nouvelle mesure. C'est ainsi qu'une porte du bassin restée
ouverte plus de 15 minutes déclenche une alerte.

Une mesure suspecte ouvre toujours une alerte « à vérifier sur place », qu'il y ait une plage ou
non, puisqu'on ne sait pas si c'est le capteur qui lâche ou une vraie urgence. Cette alerte ne se
ferme jamais toute seule : quelqu'un doit la résoudre après être passé voir.

Une alerte passe de ouverte à prise en charge, puis à résolue, en gardant le nom de la personne
et la date quand quelqu'un intervient. Le cycle de vie est détaillé dans [les domaines](domaines.md).

### Le silence, télémétrie muette et capteurs muets

Un capteur en panne ou une télémétrie arrêtée ne produisent aucune mesure fausse, simplement plus
de mesures, et aucune règle de seuil ne s'en aperçoit. Une tâche planifiée du backend repasse
toutes les 15 secondes sur deux vérifications indépendantes : l'échec de l'une n'empêche pas
l'autre ni les passes suivantes.

| Alerte | Sujet | Quand elle s'ouvre | Quand elle se ferme |
|---|---|---|---|
| `TELEMETRY_SILENT` | `service` `telemetrie`, grandeur conventionnelle `heartbeat` | aucun battement de cœur depuis plus de 90 secondes, soit trois battements manqués | toute seule, dès que les battements reprennent |
| `SENSOR_SILENT` | `sensor` et l'identifiant du capteur, avec sa grandeur | rien reçu du capteur depuis plus de 3 fois sa fréquence attendue | toute seule, dès que le capteur reparle, ou si le capteur est retiré du Registre |

Les trois réglages sont des propriétés du backend : `monitoring.silence.telemetry-delay-seconds`
(90), `monitoring.silence.sensor-factor` (3) et `monitoring.silence.check-delay-ms` (15000).

- **La fréquence attendue** est une donnée du Registre, `expected_interval_seconds`, réglable à
  l'installation et au déplacement d'un capteur par l'API des capteurs. Elle vaut 300 secondes
  par défaut. Les capteurs de démonstration ont 30 secondes pour la sonde `t7`, 60 pour la balance
  `b12` et 86 400 (un jour) pour le capteur de porte `p3`. Le Registre garde aussi la date
  d'installation, `installed_at`.
- **Le dernier signe de vie d'un capteur** est la date de réception, par le backend, de son
  dernier message valide, mesure ou mesure suspecte. Elle est gardée en base, dans
  `monitoring.sensor_activity`. Un capteur qui n'a jamais rien envoyé est jugé depuis la date de
  son installation.
- **Le dernier battement de la télémétrie** est gardé en mémoire, avec la date de réception et
  pas celle écrite dans le message, puisque l'horloge de la télémétrie peut dériver.
- **Une télémétrie muette masque les capteurs** : tant que `TELEMETRY_SILENT` est active, aucune
  alerte de capteur muet n'est ouverte, puisque tous paraîtraient muets et que la cause est déjà
  signalée. Le décompte des capteurs repart de zéro à la reprise.
- **Un redémarrage du backend ne juge pas le passé** : le silence d'avant son démarrage n'est
  pas compté, ni celui d'une période où la télémétrie était muette.

Les limites sont assumées pour l'instant.

- Le dernier battement n'est pas gardé en base. Après un redémarrage du backend, le silence de
  la télémétrie se compte depuis le démarrage du backend.
- Aucune alerte de capteur muet n'est ouverte tant que la télémétrie est muette.
- Un capteur à événements, comme la porte qui n'envoie qu'un message par changement d'état, n'a
  pas de fréquence : on lui donne une fréquence très longue, ici un jour, et il n'est donc jugé
  muet qu'après trois jours.
- Un capteur dont les messages sont rejetés par la télémétrie, par exemple un format inconnu,
  paraît muet au backend. La cause se lit sur `GET /rejets` de la télémétrie.

Les alertes de silence se listent comme les autres sur `GET /api/alertes`. Le filtre par enclos
y ajoute les alertes des capteurs qui mesurent l'enclos ou ses animaux. L'alerte de la
télémétrie, elle, n'apparaît que dans la liste sans filtre.

### Soins quotidiens et dossier médical

Ces deux modules forment le sous-domaine Santé de l'animal. Chacun a son schéma dans la base du
backend, `care` et `medical`, sans clé étrangère vers le Registre ni de l'un vers l'autre : un
module ne dépend pas des tables d'un autre. Les deux demandent au Registre si l'animal existe.

**Les soins quotidiens** gardent les observations des soigneurs (texte libre, date, auteur) et
les repas (aliment, quantité servie en grammes, ce que l'animal en a mangé : tout, en partie ou
rien). Sans date, on prend l'instant présent, et une date dans le futur est refusée. On liste
par animal, ou par enclos, ce qui prend les animaux qui y vivent aujourd'hui, sur une période
facultative.

**Le dossier médical** est un agrégat par animal. Il regroupe les consultations, les traitements,
les observations signalées et un journal. Un traitement peut être rattaché à une consultation
du même dossier, il reste actif jusqu'à ce qu'on le clôture, et il ne se clôture qu'une fois.
Le domaine écrit une entrée du journal, qui dit qui a fait quoi et quand, dans le même geste que
chaque écriture. Un animal sans rien d'écrit a un dossier vide.

Deux personnes qui écrivent en même temps dans le même dossier ne s'écrasent pas : la racine du
dossier porte un numéro de version, et la seconde écriture reçoit un 409 lui demandant de
recharger le dossier.

#### Le lien par événement entre les deux

Un soigneur peut signaler une observation au vétérinaire en l'écrivant, ou après coup. Le domaine
émet alors `ObservationFlagged`, qui porte tout ce que le dossier doit garder, si bien que le
dossier médical ne lit jamais les tables des soins. L'événement n'est reçu qu'une fois la
transaction des soins validée, et le dossier l'ajoute dans sa propre transaction, avec une entrée
du journal. Un événement reçu deux fois ne change rien au dossier.

Ce lien est volontairement simple : les deux modules vivent dans le même processus, donc un
événement interne suffit et il n'y a pas d'outbox. En contrepartie :

- si le dossier est modifié au même moment par un vétérinaire, l'ajout est retenté, trois essais
  au plus ;
- pour toute autre erreur, ou après trois échecs, l'ajout est abandonné avec une erreur dans les
  logs. L'observation est alors enregistrée et signalée côté soins mais absente du dossier, sans
  rejeu au redémarrage. La requête du soigneur, elle, ne rate pas.

## Le front

Une seule application Angular, servie par nginx derrière Traefik. Elle a trois espaces, un par
persona, et chaque écran assemble lui-même les API des modules dont il a besoin.

| Espace | Ce qu'on y voit | Routes du backend appelées |
|---|---|---|
| Soigneur, `/soigneur` | les alertes de ses enclos à prendre en charge, ses enclos avec leurs dernières mesures posées sur leur plage normale, ses animaux, la saisie d'une observation ou d'un repas | `/api/alertes`, `/api/registre`, `/api/surveillance/profils`, `/api/series/derniere`, `/api/soins` |
| Vétérinaire, `/veterinaire` | la liste des dossiers puis le dossier d'un animal, avec ses alertes, sa courbe de poids sur 30 jours, son journal, ses traitements et ses seuils modifiables | `/api/registre`, `/api/alertes`, `/api/dossier-medical`, `/api/series`, `/api/surveillance/profils` |
| Direction, `/direction` | les enclos et leur occupation, les alertes ouvertes, l'équipe déduite des affectations, l'état de chaque capteur | `/api/registre`, `/api/alertes` |

Les écrans se mettent à jour seuls. Ils écoutent le flux `/api/alertes/flux` et relisent les
alertes à chaque changement, et la chouette Hulotte affichée dans le bandeau suit l'état de la
télémétrie donné par `/api/surveillance/telemetrie`. Elle veille, s'inquiète quand une alerte
attend quelqu'un, et s'endort quand la télémétrie se tait.

En attendant l'authentification, chaque espace utilise une identité de démonstration, celle qui
signe les prises en charge et les saisies.

## Quatre flux en détail

Une eau de bassin trop chaude, avec ce qui existe aujourd'hui :

```mermaid
sequenceDiagram
  participant Sonde as Sonde de bassin
  participant EMQX
  participant Tele as Télémétrie
  participant Base as Base des mesures
  participant Surveillance
  Sonde->>EMQX: publie 24,8 °C sur capteurs/sonde-bassin/t7
  EMQX->>Tele: message brut
  Tele->>Tele: traduit, vérifie, retrouve l'enclos
  Tele->>Base: enregistre la mesure et son message (outbox)
  Tele-->>EMQX: acquitte le message
  Tele->>EMQX: mesure propre sur evenements/mesures (relais de l'outbox)
  EMQX->>Surveillance: mesure vérifiée
  Surveillance->>Surveillance: hors de 18 à 23 °C depuis assez longtemps ?
  Surveillance-)Surveillance: AlerteDéclenchée, écrite dans les logs
```

Une valeur que le capteur ne sait pas mesurer :

```mermaid
sequenceDiagram
  participant Sonde as Sonde de bassin
  participant EMQX
  participant Tele as Télémétrie
  participant Base as Base des mesures
  participant Surveillance
  Sonde->>EMQX: publie 150 °C
  EMQX->>Tele: message brut
  Tele->>Tele: 150 °C hors de la plage de la sonde, de -20 à 100 °C
  Tele->>Base: message rejeté, type out_of_sensor_range, et message à publier (outbox)
  Tele->>EMQX: mesure suspecte sur evenements/mesures-suspectes
  EMQX->>Surveillance: mesure suspecte
  Surveillance->>Surveillance: ouvre une alerte à vérifier sur place
```

La mesure n'entre pas dans les courbes, puisqu'elle n'est pas écrite dans la table des mesures.

La télémétrie s'arrête, puis redémarre :

```mermaid
sequenceDiagram
  participant Tele as Télémétrie
  participant EMQX
  participant Backend
  Tele->>EMQX: battement toutes les 30 s, QoS 0
  EMQX->>Backend: battement
  Backend->>Backend: retient la date de réception
  Note over Tele: la télémétrie s'arrête
  Backend->>Backend: la veille, toutes les 15 s, constate plus de 90 s sans battement
  Backend->>Backend: ouvre l'alerte TELEMETRY_SILENT
  Note over Tele: la télémétrie redémarre
  Tele->>EMQX: battement
  EMQX->>Backend: battement
  Backend->>Backend: la veille voit un battement récent
  Backend->>Backend: résout l'alerte TELEMETRY_SILENT
```

Pendant ce temps, la veille n'ouvre aucune alerte de capteur muet.

Une soigneuse signale une observation au vétérinaire :

```mermaid
sequenceDiagram
  participant S as Soigneuse
  participant Soins as Soins quotidiens
  participant DB as Base du backend
  participant Medical as Dossier médical
  S->>Soins: POST /api/soins/observations, avec flagged à true
  Soins->>DB: enregistre l'observation, signalée
  Soins-)Medical: ObservationFlagged, après validation de la transaction
  Medical->>DB: ajoute l'observation au dossier et une entrée au journal
  Soins-->>S: 201
```

Si l'ajout au dossier échoue, la soigneuse reçoit quand même le 201 et l'observation reste côté
soins seulement.

Une soigneuse se connecte et consulte sa journée. Ce flux est celui visé : la connexion et les
tableaux restent à construire, alors que les observations existent déjà (les appels passent par
Traefik, omis ici) :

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
  Front->>Back: GET /api/registre/enclos et /api/alertes?statut=ACTIVE
  Back->>DB: enclos affectés, alertes en cours
  Back-->>Front: enclos et alertes
  Front->>Back: GET /api/series/derniere pour chaque enclos
  Back->>Tele: GET /series/derniere
  Tele-->>Back: dernières mesures
  Back-->>Front: relayées telles quelles
  S->>Front: note une observation
  Front->>Back: POST /api/soins/observations
  Back->>DB: enregistre
  Back-->>Front: 201
  Back-)Back: ObservationSignalée vers le dossier médical
```

## Stack technique

| Partie | Choix | Pourquoi |
|---|---|---|
| Front | Angular 18 servi par nginx | même langage que la télémétrie, composants autonomes et signaux |
| Temps réel | événements envoyés par le serveur | les alertes poussées sans recharger, sans dépendance de plus côté backend comme côté front |
| Backend | Spring Boot 3, Java 21 | un paquet par bounded context, injection de dépendances pour brancher le domaine de la surveillance sur ses adaptateurs, transactions et événements internes fournis par Spring, tâches planifiées pour la veille du silence |
| Télémétrie | NestJS, TypeScript | un service d'entrées et de sorties, léger, où Node est à l'aise |
| Accès aux données | JPA et Flyway côté backend, TypeORM côté télémétrie | les repositories du modèle tactique, et des migrations versionnées, en SQL pour Flyway et en classes TypeScript pour TypeORM, jouées au démarrage |
| Client MQTT | Spring Integration avec Paho côté backend, mqtt.js côté télémétrie | un client par écosystème, qui gère sessions persistantes et reconnexion |
| Broker | EMQX | MQTT est léger et adapté aux capteurs. EMQX gère les sessions persistantes, les messages retenus, les comptes et les droits par topic dont on se sert |
| Gateway | Traefik | une seule entrée côté web, configurée depuis docker compose |
| Bases | TimescaleDB et PostgreSQL | TimescaleDB pour les mesures dans le temps, avec ses agrégats continus pour les séries, PostgreSQL pour le reste du métier et les comptes |
| Authentification | JWT avec Spring Security (à venir) | standard, pas de serveur d'identité à faire tourner |
| Contrats | JSON Schema et AsyncAPI | le format des messages écrit une seule fois, vérifié des deux côtés, et les topics décrits dans un fichier validé par la CI |
| Tests et CI | JUnit, ArchUnit, Jest, GitHub Actions | tests, règles d'architecture et build des trois applications à chaque push |
| Déploiement | Docker Compose, et nginx pour servir le front | tout se lance avec une commande |

## Nos choix et les alternatives écartées

### Deux langages

Le backend et la télémétrie n'utilisent pas la même stack, et c'est voulu. Le backend porte la
logique métier et le découpage en bounded contexts, et Spring Boot y apporte un cadre solide pour
les transactions, l'injection de dépendances et l'accès aux données. La télémétrie ne fait que
recevoir, vérifier, enregistrer et republier des messages, un travail d'entrées et de sorties pour
lequel Node est léger et efficace. Les deux ne se parlent que par trois messages MQTT et un appel
HTTP pour les séries, relayé par le backend, dont le format est décrit en JSON Schema dans le dossier
`contrats`. Le prix à payer est deux chaînes d'outils, Maven et npm.

### Un seul broker

EMQX sert à la fois pour les capteurs et pour les événements entre la télémétrie et le backend.
Un second broker n'aurait d'intérêt que s'il apportait une fonctionnalité dont on a besoin et
qu'EMQX n'a pas.

| Broker | Ce qu'il apporterait | Pourquoi on ne le prend pas |
|---|---|---|
| Kafka | relire l'historique des messages, de très gros volumes | l'historique est déjà dans TimescaleDB, et notre volume est faible |
| RabbitMQ ou ActiveMQ Artemis | nouveaux essais et file des messages qu'on n'arrive pas à traiter | on obtient la même chose avec la table des messages rejetés et l'outbox de la télémétrie |

Si le refuge grandissait au point d'avoir besoin de relire les messages ou de traiter les règles
d'alerte en continu sur des fenêtres de temps, Kafka deviendrait pertinent.

### Une seule instance de télémétrie

On aurait pu lancer plusieurs instances de la télémétrie qui se partagent les messages avec un
abonnement partagé d'EMQX. On ne le fait pas : quand l'unique instance d'un groupe partagé
s'arrête, EMQX jette le message qu'elle n'avait pas encore acquitté, alors qu'il le garde pour un
abonnement simple en session persistante. Ce serait justement perdre des mesures lors d'un
redémarrage. On a donc un abonnement simple, et une seule instance.

La contrepartie est qu'on ne peut pas répartir la charge entre plusieurs instances, et que la
télémétrie est un point unique de défaillance, qu'on compense par la reprise décrite plus haut.
À notre volume, une instance suffit largement. Passer à plusieurs demanderait de revoir ce point.

### Des migrations plutôt qu'un script d'initialisation

La base des mesures était d'abord créée par un script SQL monté dans le conteneur
PostgreSQL. Ce genre de script ne s'exécute que sur une base vide, à la première création du
volume. Pour changer le schéma sur une base qui existe déjà, il aurait fallu intervenir à la
main. Le schéma est maintenant décrit par des migrations TypeORM, numérotées et jouées au
démarrage de la télémétrie, comme Flyway le fait côté backend.

| Migration | Ce qu'elle fait |
|---|---|
| `MeasurementsTable` | la table des mesures en hypertable TimescaleDB, reprise de l'ancien script |
| `Outbox` | la table de l'outbox |
| `RejectedMessages` | la table des messages rejetés |
| `OutOfSensorRange` | ajoute le type de rejet pour une valeur hors de la plage du capteur |

La première migration est écrite pour passer sans rien changer sur une base créée par l'ancien
script. La synchronisation automatique de TypeORM est désactivée, pour que le schéma ne change
que par une migration relue.

### Une outbox plutôt qu'une publication directe

Publier juste après l'enregistrement est plus court à écrire, mais laisse un trou si la
télémétrie s'arrête entre les deux. Garder le message dans la même transaction que la mesure
l'évite. Le prix est une table de plus, des doublons possibles quand un arrêt tombe entre la
publication et le marquage, et un décalage d'une seconde au plus quand le relais doit rattraper
un retard. Les doublons sont déjà absorbés par le backend.

### Des bornes par plage de mesure du capteur

La télémétrie ne juge pas si une valeur est plausible pour le milieu. Elle sait seulement ce que
chaque capteur peut mesurer, d'après la fiche de son fabricant : de -20 à 100 °C pour la sonde de
bassin, de 0 à 300 kg pour la balance, 0 ou 1 pour la porte. Ce qui est plausible ou non pour un
bassin ou pour un animal se règle dans la surveillance, avec les plages normales que le
vétérinaire ajuste pour chaque sujet. Une règle métier ne vit ainsi qu'à un endroit.

### Des mesures suspectes plutôt que des mesures rejetées

Une valeur que le capteur ne sait pas mesurer, par exemple 150 °C pour une sonde de bassin,
peut aussi bien être une panne qu'une vraie urgence, comme un incendie près du bassin. Se
contenter de la rejeter dans un log n'est pas acceptable. La télémétrie la garde donc hors des
courbes, avec sa raison, et la publie sur `evenements/mesures-suspectes`. Le backend ouvre une
alerte « à vérifier sur place », une seule à la fois par sujet et par grandeur, et quelqu'un doit
aller voir et la résoudre.

### Un battement de cœur plutôt que le seul contrôle de santé

Le contrôle de santé Docker de la télémétrie répond à la machine, qui peut redémarrer un
conteneur arrêté mais ne prévient personne. Le battement de cœur passe par le bus et arrive
jusqu'à la surveillance, qui le traite comme le reste : une alerte, avec une personne qui la
prend en charge. Il coûte un message toutes les 30 secondes, sans outbox ni rejeu.

### Un silence mesuré à la fréquence de chaque capteur

Un délai unique pour tous les capteurs serait faux pour la plupart : une sonde qui envoie toutes
les 30 secondes et une balance qui pèse rarement n'ont pas le même silence normal. Chaque capteur
a donc sa fréquence attendue dans le Registre, et il est muet au-delà de trois fois cette
fréquence. Le facteur de 3 laisse passer un ou deux messages perdus, ce que le QoS 0 permet
déjà. Les capteurs à événements, comme la porte, restent mal servis : voir les limites de
[la surveillance du silence](#le-silence-télémétrie-muette-et-capteurs-muets).

### Des comptes et des droits sur le broker

Au départ, n'importe quel client pouvait se connecter au broker et publier n'importe où, par
exemple un faux message sur `evenements/mesures` ou une association détournée. EMQX demande
maintenant un compte, déclaré dans `emqx/utilisateurs.csv` : un par capteur, nommé comme son
identifiant, et un par service, `telemetry` et `backend`. Les droits de chaque compte sont dans
`emqx/droits.conf` : le fichier est lu dans l'ordre, tout ce qui n'est pas autorisé est refusé,
et une publication refusée est ignorée sans déconnecter le client.

| Compte | Peut publier | Peut s'abonner |
|---|---|---|
| un capteur | `capteurs/+/<son identifiant>` | rien |
| `telemetry` | `evenements/mesures`, `evenements/mesures-suspectes` | `capteurs/#`, `evenements/capteurs/+` |
| `backend` | `evenements/capteurs/+` | `evenements/mesures`, `evenements/mesures-suspectes` |

Les comptes du dépôt sont des comptes de démonstration, avec des mots de passe qui ne doivent pas
servir ailleurs. On a gardé l'authentification par mot de passe intégrée à EMQX, sans service
d'identité en plus. Des certificats clients seraient plus solides mais demandent de gérer des clés
pour chaque capteur. Le port MQTT, lui, n'est pas chiffré : voir [l'analyse des
risques](risques.md).

### Ce qui est exposé sur le réseau

Dans `docker-compose.yml`, seuls Traefik (port 80) et le port MQTT d'EMQX (1883) sont ouverts à
toute la machine, puisque les capteurs et le web viennent du réseau. Le dashboard d'EMQX, la
télémétrie et les deux bases sont liés à `127.0.0.1` : on n'y accède que depuis la machine qui
fait tourner Docker. Le backend n'a pas de port publié, on ne le joint que par Traefik, et
Traefik n'expose plus son propre dashboard.

### Deux bases

Toutes nos données sont des données métier, mesures comprises. On les range dans deux bases
parce qu'elles n'ont pas le même profil.

| Base | Ce qu'elle contient | Appartient à |
|---|---|---|
| Base des mesures (TimescaleDB) | les mesures dans le temps, écrites en continu, l'outbox et les messages rejetés | la télémétrie |
| Base du backend (`backend-db`, PostgreSQL) | registre, surveillance, soins et dossier médical, avec un schéma par module (`registry`, `monitoring`, `care`, `medical`). Les comptes viendront avec leur module | le backend |

Les comptes ne seront donc jamais dans la même base que les mesures. Si la base du backend
tombe, les mesures continuent d'être enregistrées.

On avait d'abord pensé à SQLite. On l'a abandonné : il n'accepte qu'une écriture à la fois alors
que les capteurs écrivent en continu, et il n'a rien de prévu pour les séries temporelles. On a
aussi regardé InfluxDB, mais c'est un autre moteur avec son propre langage de requête, alors que
TimescaleDB reste du PostgreSQL, avec le même SQL et les mêmes outils pour nos deux bases.

### Un monolithe modulaire en paquets

Les modules du backend sont des paquets d'un seul projet Maven, plutôt qu'un projet Maven par
module. C'est plus simple à construire et suffisant pour notre taille. La contrepartie est que
rien n'empêche un module d'en importer un autre. Un test ArchUnit le vérifie à chaque build. Il
échoue si un domaine dépend de Spring ou de la base, si un cas d'usage dépend d'un contrôleur ou
d'un adaptateur, si un module touche à l'intérieur du Registre au lieu de passer par ses services,
si le Dossier médical connaît des Soins autre chose que l'événement d'une observation signalée, ou
s'il apparaît un cycle entre modules. Le Registre, sous-domaine support en couches simples, échappe
aux règles hexagonales.

### Pas de serveur d'identité

Les comptes et les rôles seront gérés par le module Authentification avec Spring Security et des
jetons JWT, qui reste à construire. Un serveur comme Keycloak apporterait la connexion unique et
la double authentification, mais c'est un service de plus à faire tourner pour trois rôles et un
système interne. En attendant, l'API du backend n'a aucune authentification.

### Des tableaux assemblés à la demande

Chaque vue est assemblée au moment où on l'ouvre, à partir des API des modules et de la
télémétrie. Une
séparation complète entre écriture et lecture, avec des vues tenues à jour par les événements,
serait plus rapide à grande échelle. À notre taille, l'assemblage à la demande reste rapide et bien
plus simple. Une route de tableau par vue côté backend reste possible si un écran devient trop
bavard. Les tendances sur plusieurs mois sont déjà précalculées par les agrégats continus de TimescaleDB.

### Un flux d'événements plutôt que WebSocket

Les alertes ne vont que du backend vers le front. Un flux d'événements envoyés par le serveur, une
simple réponse HTTP qui reste ouverte, suffit donc. Il passe tel quel par Traefik, le navigateur
le rouvre seul s'il se coupe, et il ne demande aucune bibliothèque de plus. WebSocket avec STOMP
servirait si le front devait aussi envoyer des messages en continu, ce qui n'est pas le cas. Le
flux ne porte que l'identifiant et le statut de l'alerte, et l'écran relit ensuite les données par
les routes habituelles, ce qui garde une seule source de vérité.

### Le backend relaie les séries

Le front ne parle qu'au backend, qui relaie à la télémétrie les demandes d'historique sans les
transformer. La télémétrie reste seule propriétaire des mesures et de leurs agrégats, elle n'est
pas exposée sur le réseau, et le front garde une seule porte d'entrée. Quand la télémétrie ne
répond pas, le backend renvoie une erreur 503 claire et l'écran affiche « pas de mesure » au lieu
de planter.

