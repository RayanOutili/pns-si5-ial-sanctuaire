# Les domaines

Ce document part des données et des besoins, puis découpe le problème métier en suivant le
Domain-Driven Design. Il se termine par un schéma pour chaque persona, chacun écrit dans le
langage de son lecteur.

## Les données

Deux familles de données arrivent dans le système : celles que les capteurs envoient seuls,
et celles que l'équipe saisit. S'y ajoutent celles que le système calcule lui-même. Toutes
sont des données métier, mesures comprises. Elles sont seulement rangées dans deux bases
différentes parce qu'elles ne se traitent pas de la même façon (voir
[l'architecture](architecture.md)).

La colonne « Peut-elle manquer ? » dit si on accepte de perdre de temps en temps une valeur.
Elle décide de la garantie de livraison de chaque capteur, détaillée dans
[les échanges](architecture.md#les-échanges-et-leurs-garanties).

| Donnée | D'où elle vient | Comment elle arrive | Fréquence prévue | Peut-elle manquer ? | Contexte |
|---|---|---|---|---|---|
| Température et humidité de l'enclos | capteur d'enclos | MQTT | toutes les 5 min | oui, la suivante arrive 5 min après | Télémétrie |
| Température de l'eau du bassin | sonde de bassin | MQTT | toutes les 5 min | oui, pour la même raison | Télémétrie |
| Poids | balance ou mangeoire connectée | MQTT | à chaque pesée | non, une pesée est rare | Télémétrie |
| Température corporelle | capteur individuel | MQTT | toutes les 15 min | non, c'est la santé d'un animal | Télémétrie |
| Position GPS | balise de l'animal | on interroge l'API du fabricant | toutes les 15 min | oui, on réinterroge au tour suivant | Télémétrie |
| Présence dans un enclos collectif | compteur de passage | MQTT | à chaque passage | non, un passage perdu fausse le compte | Télémétrie |
| Porte ou clôture | capteur de porte | MQTT | à chaque ouverture ou fermeture | non, un « fermée » perdu donne une fausse alerte | Télémétrie |
| Silence d'un capteur | calculé par le système | | quand un capteur ne donne plus de nouvelles | non | Surveillance |
| Observations, repas | soigneur | formulaire | au fil de la journée | non | Soins quotidiens |
| Consultations, traitements | vétérinaire | formulaire | à la demande | non | Dossier médical |
| Seuils d'alerte | vétérinaire | formulaire | rarement | non | Surveillance |
| Animaux, enclos, capteurs installés, affectations | direction | formulaire | rarement | non | Registre |
| Comptes et rôles | direction | formulaire | rarement | non | Authentification |
| Alertes | calculées par le système | | dès qu'une règle est dépassée | non | Surveillance |
| Indicateurs et tendances | calculés par le système | | à l'ouverture du tableau de bord | recalculés à chaque fois | Tableaux de bord |

Les fréquences sont des hypothèses de départ, à ajuster avec les vrais capteurs.

## Fonctionnalités du système

Pour le soigneur : voir l'état du jour de ses enclos et les alertes en cours, prendre en charge
une alerte, noter une observation ou un repas.

Pour le vétérinaire : consulter l'historique de santé d'un animal, être prévenu si une mesure
sort de la normale, noter une consultation ou un traitement, régler lui-même les seuils d'alerte.

Pour la direction : voir tous les enclos d'un coup d'œil, suivre les tendances d'occupation et
d'incidents dans le temps, repérer les capteurs muets, gérer les animaux, les enclos et les
comptes.

Un point important à respecter : pouvoir ajouter un nouvel enclos ou un nouvel animal sans avoir
à retoucher le code des tableaux de bord existants.

## Langage commun

Ces mots ont le même sens dans nos discussions, dans la documentation et dans le code. Le code
est écrit en anglais, le nom utilisé dans le code est donné entre parenthèses.

| Terme | Sens |
|---|---|
| Sujet (Subject) | ce à quoi une mesure se rapporte, un animal ou un enclos |
| Mesure (Measurement) | une valeur datée, avec son unité, pour un sujet |
| Message brut | ce qu'envoie un capteur, dans le format de son fabricant |
| Association | le lien entre un capteur et le sujet qu'il mesure |
| Plage normale (NormalRange) | le minimum et le maximum acceptables pour une mesure |
| Règle de tendance | une variation maximale sur une période, par exemple -5 % de poids en 14 jours |
| Zone de l'enclos | le périmètre GPS dans lequel un animal doit rester |
| Profil de surveillance (MonitoringProfile) | l'ensemble des règles qui s'appliquent à un sujet |
| Alerte (Alert) | le constat qu'une règle n'est pas respectée |
| Prise en charge | le moment où quelqu'un de l'équipe s'occupe d'une alerte |
| Capteur muet | un capteur dont on n'a plus de nouvelles depuis trop longtemps |
| Affectation | le fait qu'un animal vive dans un enclos, ou qu'un soigneur s'en occupe, entre deux dates |
| Observation | ce qu'un soigneur remarque sur un animal, avec ses mots |
| Consultation | l'examen d'un animal par le vétérinaire, avec son diagnostic |

## Sous-domaines et bounded contexts

On distingue trois types de sous-domaines. Les sous-domaines **cœur** sont notre valeur
ajoutée, ce qui nous démarque d'un logiciel existant. C'est là qu'on met le plus d'effort,
en temps, en tests et en soin de conception. Les sous-domaines **support** sont nécessaires
mais ne font pas la différence. Les sous-domaines **génériques** sont des problèmes déjà
résolus ailleurs, pour lesquels on réutilise des briques standard.

On a deux sous-domaines cœur.

- **Surveillance** : repérer tôt qu'un animal ou un enclos va mal, avec des règles propres à
  chaque individu, et prévenir la bonne personne.
- **Santé de l'animal** : réunir au même endroit ce qu'ont mesuré les capteurs, ce qu'a noté le
  soigneur et ce qu'a fait le vétérinaire. Des logiciels de dossier médical pour les zoos
  existent déjà. Notre différence est de croiser ce dossier avec le suivi automatique.

| Sous-domaine | Type | Bounded context | Où il vit |
|---|---|---|---|
| Surveillance | cœur | Surveillance | module du backend |
| Santé de l'animal | cœur | Soins quotidiens | module du backend |
| | | Dossier médical | module du backend |
| Télémétrie | support | Télémétrie | microservice à part |
| Registre | support | Registre | module du backend |
| Pilotage | support | Tableaux de bord | module du backend et front |
| Identité et accès | générique | Authentification | module du backend, avec Spring Security |
| Notifications | générique | Notifications | module du backend, avec WebSocket |

Un bounded context est une frontière à l'intérieur de laquelle un modèle et son langage restent
cohérents. C'est pour cette raison que le sous-domaine Santé de l'animal a deux contextes. Le
soigneur écrit « Nayla boite et a peu mangé ». Le vétérinaire écrit « boiterie antérieure gauche,
anti-inflammatoire pendant 5 jours ». Ce ne sont pas les mêmes mots ni les mêmes règles, et
mélanger les deux dans un seul modèle le rendrait flou pour tout le monde.

Un bounded context n'est pas forcément un microservice. Il peut être un module d'un monolithe,
un microservice, ou plusieurs microservices. Chez nous, la Télémétrie est un microservice à
part, et tous les autres contextes sont des modules du backend.

L'effort suit le type de sous-domaine. Les contextes cœur ont un modèle riche, une architecture
hexagonale et des tests sur leurs règles. Les contextes support restent simples, avec des
entités enregistrées directement. Pour les contextes génériques, on ne code presque rien et on
s'appuie sur ce que fournit Spring.

Un même mot ne veut pas dire la même chose d'un contexte à l'autre. Pour le Registre, un animal
est une fiche avec un nom, une espèce et un enclos. Pour la Surveillance, c'est un sujet avec des
règles d'alerte. Pour les Soins quotidiens, c'est un animal dont on s'occupe aujourd'hui. Pour le
Dossier médical, c'est un patient avec ses consultations. Chaque contexte garde son propre
modèle, et ils ne partagent que l'identifiant de l'animal.

## Context map

La context map montre qui dépend de qui (upstream, le contexte qui fournit, et downstream, celui
qui utilise), quel modèle est exposé, et quels contrats passent entre les contextes. Elle couvre
toute l'architecture, microservice de télémétrie et systèmes extérieurs compris.

```mermaid
flowchart LR
  capteurs(["Capteurs des fabricants"])
  gpsApi(["API GPS du fabricant"])

  subgraph ms["Microservice de télémétrie"]
    telemetrie["Télémétrie"]
  end

  subgraph backend["Backend"]
    registre["Registre"]
    surveillance["Surveillance"]
    soins["Soins quotidiens"]
    medical["Dossier médical"]
    tdb["Tableaux de bord"]
    notif["Notifications"]
    auth["Authentification"]
  end

  capteurs -->|"format du fabricant, traduit par la télémétrie"| telemetrie
  gpsApi -->|"format du fabricant, traduit par la télémétrie"| telemetrie
  registre -->|"association, contrat JSON Schema"| telemetrie
  telemetrie -->|"MesureEnregistrée, contrat JSON Schema"| surveillance
  telemetrie -->|"séries de mesures, API HTTP"| tdb
  registre -->|"AnimalTransféré"| surveillance
  surveillance -->|"AlerteDéclenchée"| notif
  soins -->|"ObservationSignalée"| medical
  registre --> tdb
  surveillance --> tdb
  soins --> tdb
  medical --> tdb
  auth -.->|"rôle de l'utilisateur"| tdb
```

| Upstream | Downstream | Ce qui passe | Contrat | Protection du downstream |
|---|---|---|---|---|
| Capteurs des fabricants | Télémétrie | messages bruts | le format de chaque fabricant, qu'on subit | couche anticorruption |
| API GPS du fabricant | Télémétrie | positions | le format du fabricant | couche anticorruption |
| Registre | Télémétrie | quel capteur pour quel sujet | `contrats/association-capteur.schema.json` | message vérifié contre le schéma |
| Télémétrie | Surveillance | MesureEnregistrée | `contrats/mesure.schema.json` | message vérifié contre le schéma |
| Télémétrie | Tableaux de bord | séries de mesures | API HTTP | |
| Registre | Surveillance | AnimalTransféré | événement interne au backend | |
| Surveillance | Notifications | AlerteDéclenchée | événement interne au backend | |
| Soins quotidiens | Dossier médical | ObservationSignalée | événement interne au backend | |
| Registre, Surveillance, Soins, Dossier médical | Tableaux de bord | ce que chaque vue doit afficher | services exposés par chaque module | |
| Authentification | tous les modules exposés | rôle de l'utilisateur | jeton JWT | |

La Télémétrie joue le rôle de **couche anticorruption** (Anti-Corruption Layer). Chaque
fabricant a son propre format, et la télémétrie le traduit et le vérifie, si bien que ces
formats ne sortent jamais d'elle. Le reste du système ne connaît que des Mesure, et changer de
modèle de capteur ne touche qu'un seul contexte.

Entre la Télémétrie et le backend, les deux côtés ne partagent aucun code. Ils s'appuient sur
des contrats écrits en JSON Schema dans le dossier `contrats`, vérifiés par les tests des deux
applications.

## Modèle à l'intérieur des contextes

### Surveillance (cœur)

| Notion | Chez nous |
|---|---|
| Value object | Mesure (valeur, unité, date), PlageNormale (min, max), Sujet, ZoneGPS |
| Agrégat | ProfilDeSurveillance regroupe les règles d'un sujet, et on ne modifie une règle qu'en passant par lui. Alerte gère son propre cycle de vie |
| Repository | un par agrégat, AlerteRepository et ProfilDeSurveillanceRepository. Le domaine ne voit que l'interface, JPA est derrière |
| Service du domaine | l'Évaluateur, qui applique les règles d'un profil à une mesure. Il croise le profil et l'alerte en cours, donc il n'appartient à aucun des deux |
| Événement du domaine | AlerteDéclenchée |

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

Il n'y a jamais plus d'une alerte active par sujet et par grandeur. La règle est dans
l'Évaluateur, et la base la garantit aussi.

### Télémétrie (microservice)

La télémétrie est construite comme un pipeline. Chaque message brut passe par une suite
d'étapes, et chaque étape peut le rejeter avec une raison.

```mermaid
flowchart LR
  brut["Message brut"] --> traduction["Traduction, un traducteur par fabricant"]
  traduction --> coherence["Vérification de cohérence"]
  coherence --> rattachement["Rattachement au sujet"]
  rattachement --> enregistrement["Enregistrement"]
  enregistrement --> republication["Republication, MesureEnregistrée"]
  traduction -.-> rejet["Rejet avec sa raison"]
  coherence -.-> rejet
  rattachement -.-> rejet
```

| Notion | Chez nous |
|---|---|
| Value object | Message brut, Mesure, Mesure rattachée (une mesure avec son sujet) |
| Entité | Capteur, identifié par son identifiant de fabricant |
| Annuaire des capteurs | la copie locale des associations publiées par le Registre, gardée en mémoire |
| Traducteur | un par modèle de capteur, c'est la couche anticorruption |
| Règles de cohérence | une valeur physiquement impossible est rejetée, par exemple une eau à 87 °C, tout comme une date dans le futur |
| Événement du domaine | MesureEnregistrée, publié une fois la mesure enregistrée |

Le sujet d'une mesure est fixé au moment où elle arrive. Si un animal change d'enclos plus
tard, son historique reste juste.

### Santé de l'animal (cœur)

| Notion | Soins quotidiens | Dossier médical |
|---|---|---|
| Entité | Observation, Repas | Consultation, Traitement |
| Agrégat | | DossierMédical, un par animal, qui regroupe ses consultations et ses traitements |
| Événement du domaine | ObservationSignalée, quand une observation mérite l'attention du vétérinaire | |

Le dossier médical reçoit les observations signalées par les soigneurs. Le vétérinaire voit
ainsi, sur la même fiche, les mesures, les alertes, ce qu'ont noté les soigneurs et ses propres
consultations.

### Registre (support)

Animal, Enclos, Capteur et Affectation sont des entités simples, enregistrées directement. Une
affectation a une date de début et une date de fin. C'est ce qui permet de calculer
l'occupation d'un enclos sur douze mois et de savoir qui s'occupait d'un animal à une date
donnée. Le Registre émet AnimalTransféré quand un animal change d'enclos, et publie chaque
association entre un capteur et son sujet pour la télémétrie.

## Un schéma par persona

Le même domaine se raconte différemment selon qui le lit. Pour chaque persona, on reprend
le principe des domain stories : un scénario simple, avec les acteurs, les objets qu'ils
manipulent et des étapes numérotées, écrit avec les mots du lecteur. On y ajoute ce qui compte
pour lui et ce qui peut attendre.

### Le soigneur

```mermaid
flowchart LR
  soigneuse(["Soigneuse"])
  journee["Ses enclos du jour"]
  alerte["Alerte : porte du bassin ouverte depuis 15 min"]
  observation["Observation : Nayla a peu mangé"]
  veto(["Vétérinaire"])

  soigneuse -->|"1. ouvre sa journée"| journee
  journee -->|"2. montre"| alerte
  soigneuse -->|"3. prend en charge et ferme la porte"| alerte
  soigneuse -->|"4. note"| observation
  observation -->|"5. arrive dans le dossier de Nayla"| veto
```

| Ce qui compte | Pourquoi |
|---|---|
| tout de suite | les alertes de ses enclos, une porte ouverte, une eau trop chaude ou trop froide |
| à regarder dans la journée | les dernières mesures de ses enclos, ses animaux à observer |
| pas pour lui | les tendances sur plusieurs mois, les enclos des autres |

Ce qu'on lui garantit : une porte qui s'ouvre ou se ferme n'est jamais oubliée par le système.
Une température d'enclos peut manquer une fois, la suivante arrive cinq minutes après.

### Le vétérinaire

```mermaid
flowchart LR
  veto(["Vétérinaire"])
  alerte["Alerte : Nayla a perdu 6 % de son poids en 14 jours"]
  fiche["Fiche de Nayla"]
  courbe["Courbe du poids"]
  notes["Observations des soigneurs"]
  consultation["Consultation et traitement"]
  plage["Plage normale du poids"]

  alerte -->|"1. prévient"| veto
  veto -->|"2. ouvre"| fiche
  fiche -->|"3. montre côte à côte"| courbe
  fiche -->|"3. montre côte à côte"| notes
  veto -->|"4. examine et note"| consultation
  veto -->|"5. ajuste pour cet animal"| plage
```

| Ce qui compte | Pourquoi |
|---|---|
| tout de suite | les alertes sur la santé d'un animal, poids, température corporelle |
| essentiel | l'historique complet d'un animal, mesures, observations et consultations ensemble |
| secondaire | le confort des enclos, sauf s'il explique un problème de santé |

Ce qu'on lui garantit : une pesée ou une température corporelle n'est jamais perdue. Si un
capteur se tait, une alerte le signale, donc un trou dans une courbe ne passe pas inaperçu.

### La direction

```mermaid
flowchart LR
  direction(["Directrice"])
  indicateurs["Indicateurs du refuge"]
  incidents["Incidents par semaine"]
  occupation["Occupation sur 12 mois"]
  muet["Capteur muet dans l'enclos des lynx"]
  registre["Registre : nouvel animal, nouveau compte"]

  direction -->|"1. consulte chaque semaine"| indicateurs
  indicateurs -->|"2. détaille"| incidents
  indicateurs -->|"2. détaille"| occupation
  indicateurs -->|"3. signale"| muet
  direction -->|"4. fait remplacer"| muet
  direction -->|"5. enregistre une arrivée, crée un compte"| registre
```

| Ce qui compte | Pourquoi |
|---|---|
| chaque semaine | les incidents, l'occupation, les capteurs muets |
| quand ça arrive | une arrivée d'animal, un nouveau membre de l'équipe |
| pas pour elle | chaque mesure prise une par une |

Ce qu'on lui garantit : les chiffres viennent de mesures enregistrées, et une mesure acceptée
par le système n'est jamais perdue en route. Quelques relevés de confort manquants ne changent
pas une moyenne sur un mois.

### Le développeur

Le développeur a besoin de savoir où vit chaque contexte, comment ils se parlent et avec quelle
garantie.

```mermaid
flowchart LR
  capteurs(["Capteurs"])
  emqx(["EMQX"])
  subgraph ms["ms télémétrie, NestJS"]
    pipeline["pipeline de traduction et de vérification"]
  end
  ts[("base des mesures, TimescaleDB")]
  subgraph backend["backend, Spring Boot"]
    registre["registry"]
    surveillance["monitoring, hexagonal"]
    autres["soins, dossier médical, tableaux, auth, notifications"]
  end
  pg[("base du backend, PostgreSQL, un schéma par module")]

  capteurs -->|"capteurs/type/id, QoS 0 ou 1"| emqx
  emqx -->|"session persistante"| pipeline
  pipeline --> ts
  pipeline -->|"evenements/mesures, QoS 1, mesure.schema.json"| emqx
  emqx -->|"session persistante"| surveillance
  registre -->|"evenements/capteurs/id, message retenu"| emqx
  emqx -->|"associations retenues"| pipeline
  surveillance -.->|"AlertRaised, événement Spring"| autres
  backend --> pg
```

| Ce qui compte | Où c'est décrit |
|---|---|
| au plus une fois ou au moins une fois selon le capteur | [les échanges](architecture.md#les-échanges-et-leurs-garanties) |
| un module ne lit jamais les tables d'un autre | [le backend](architecture.md#à-lintérieur-du-backend) |
| les contrats des messages | dossier `contrats` |
| l'organisation du code | [la structure du code](structure-code.md) |

### Une même garantie, quatre façons de la dire

| Pour | On dit | Techniquement |
|---|---|---|
| Soigneur | une porte ouverte ou fermée n'est jamais oubliée | QoS 1 entre le capteur de porte et EMQX |
| Vétérinaire | une pesée n'est jamais perdue, un capteur muet est signalé | QoS 1, et une alerte quand un capteur se tait |
| Direction | une mesure acceptée n'est jamais perdue en route | au moins une fois entre la télémétrie et le backend |
| Développeur | au plus une fois pour le confort, au moins une fois pour le reste, doublons absorbés | QoS 0 ou 1, session persistante, clé primaire en base, une seule alerte active |
