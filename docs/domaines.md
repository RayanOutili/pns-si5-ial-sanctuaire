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
| Température et humidité de l'air d'un enclos | station climat | MQTT, les deux dans un même message | toutes les minutes | oui, le relevé suivant arrive une minute après | Télémétrie |
| Température de l'eau du bassin | sonde de bassin | MQTT | toutes les 5 min | oui, pour la même raison | Télémétrie |
| Poids | balance ou mangeoire connectée | MQTT | à chaque pesée | non, une pesée est rare | Télémétrie |
| Température corporelle | puce thermique implantée, lue à l'entrée de l'abri | MQTT | à chaque passage de l'animal | non, c'est la santé d'un animal | Télémétrie |
| Position GPS | collier de l'animal | MQTT, latitude et longitude dans un même message | toutes les 30 s | oui, le point suivant remplace celui qui manque | Télémétrie |
| Présence d'un animal dans son enclos | balise portée par l'animal, captée par la passerelle de l'enclos | MQTT | toutes les 30 s | oui, une absence ne compte qu'au bout de 10 min | Télémétrie |
| Porte ou clôture | capteur de porte | MQTT | à chaque ouverture ou fermeture | non, un « fermée » perdu donne une fausse alerte | Télémétrie |
| Silence d'un capteur | calculé par le système | | quand un capteur n'a rien envoyé depuis plus de trois fois sa fréquence attendue | non | Surveillance |
| Battement de cœur de la télémétrie | télémétrie | MQTT | toutes les 30 s | oui, le suivant arrive 30 s après | Télémétrie |
| Silence de la télémétrie | calculé par le système | | quand plus aucun battement n'arrive depuis 90 s | non | Surveillance |
| Observations, repas | soigneur | formulaire | au fil de la journée | non | Soins quotidiens |
| Consultations, traitements | vétérinaire | formulaire | à la demande | non | Dossier médical |
| Seuils d'alerte | vétérinaire | formulaire | rarement | non | Surveillance |
| Animaux, enclos, capteurs installés avec leur fréquence attendue, affectations | direction | formulaire | rarement | non | Registre |
| Comptes et rôles (pas développés) | direction | formulaire | rarement | non | Authentification |
| Alertes | calculées par le système | | dès qu'une règle est dépassée | non | Surveillance |
| Indicateurs et tendances (pas développés) | calculés par le système | | à l'ouverture du tableau de bord | recalculés à chaque fois | Tableaux de bord |
| Historique des mesures | agrégats de la base des mesures | API HTTP de la télémétrie | à la demande | recalculé à chaque fois | Télémétrie |

Les fréquences sont celles de la démonstration, à ajuster avec les vrais capteurs.

La télémétrie sait traduire sept modèles de capteur : la sonde de bassin, la balance, le capteur
de porte, la station climat, la puce thermique, la balise de présence et le collier GPS.

## Fonctionnalités du système

Pour le soigneur : voir l'état du jour de ses enclos et les alertes en cours, prendre en charge
une alerte, noter une observation ou un repas. Une alerte « à vérifier sur place » lui demande de
se déplacer, parce qu'un capteur donne une valeur qu'il ne sait pas mesurer.

Pour le vétérinaire : consulter l'historique de santé d'un animal, être prévenu si une mesure
sort de la normale, noter une consultation ou un traitement, régler lui-même les seuils d'alerte.

Pour la direction : voir tous les enclos d'un coup d'œil, suivre les tendances d'occupation et
d'incidents dans le temps, repérer les capteurs muets, gérer les animaux, les enclos et les
comptes.

Un point important à respecter : pouvoir ajouter un nouvel enclos ou un nouvel animal sans avoir
à retoucher le code des tableaux de bord existants.

Tout cela est construit, avec un espace du front par persona, sauf la gestion des comptes et les
tendances sur plusieurs mois. Le README liste ce qui n'est pas développé.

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
| Tolérance | l'écart par lequel une valeur doit rentrer dans la plage normale pour qu'une alerte se ferme toute seule, afin qu'une valeur qui oscille autour d'un seuil ne déclenche pas des alertes en rafale |
| Durée minimale | le temps pendant lequel une valeur doit rester hors de la plage normale avant qu'une alerte s'ouvre |
| Plage de mesure du capteur | ce que le capteur sait mesurer d'après son fabricant, par exemple de -20 à 100 °C pour une sonde de bassin |
| Mesure suspecte | une valeur en dehors de la plage de mesure du capteur, soit une panne soit une urgence réelle. Elle n'entre pas dans les courbes |
| Message rejeté | un message de capteur qu'on ne peut pas transformer en mesure, gardé avec la raison du rejet |
| Canal | une grandeur d'un capteur qui en mesure plusieurs, avec son propre identifiant, par exemple `h5-t` pour la température de la station climat `h5` |
| Présence | le fait qu'un animal soit capté dans son enclos par la passerelle, grâce à la balise qu'il porte |
| Règle de tendance (pas développée) | une variation maximale sur une période, par exemple -5 % de poids en 14 jours |
| Profil de surveillance (MonitoringProfile) | l'ensemble des règles qui s'appliquent à un sujet |
| Alerte (Alert) | le constat qu'une règle n'est pas respectée |
| Alerte « à vérifier sur place » | l'alerte ouverte par une mesure suspecte, qu'une personne ferme après être passée voir |
| Prise en charge | le moment où quelqu'un de l'équipe s'occupe d'une alerte |
| Fréquence attendue | l'intervalle auquel un capteur envoie normalement un message, réglé pour chaque capteur dans le Registre |
| Capteur muet | un capteur dont on n'a rien reçu depuis plus de trois fois sa fréquence attendue |
| Battement de cœur | le petit message que la télémétrie publie à intervalle régulier pour montrer qu'elle tourne |
| Télémétrie muette | la télémétrie dont on n'a plus de battement depuis trop longtemps, donc plus aucune mesure ne peut arriver |
| Affectation | le fait qu'un animal vive dans un enclos, ou qu'un soigneur s'en occupe, entre deux dates |
| Observation | ce qu'un soigneur remarque sur un animal, avec ses mots |
| Signalement | le geste par lequel un soigneur dit qu'une observation doit être lue par le vétérinaire. L'observation signalée entre dans le dossier médical |
| Repas | ce qu'un soigneur a servi à un animal, avec la quantité en grammes et ce que l'animal en a mangé |
| Consultation | l'examen d'un animal par le vétérinaire, avec son diagnostic |
| Traitement | ce que le vétérinaire prescrit, de sa date de début à sa clôture |
| Dossier médical | tout ce qui concerne la santé d'un animal : consultations, traitements, observations signalées et journal |
| Journal | la trace de qui a modifié le dossier médical, quoi et quand |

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
| Notifications | générique | Notifications | flux en direct des alertes dans le module Surveillance, par événements envoyés par le serveur |

Aujourd'hui, la Télémétrie, le Registre, la Surveillance, les Soins quotidiens et le Dossier
médical sont construits. Les Tableaux de bord sont les trois espaces du front, qui assemblent les
API des modules. Les Notifications se limitent au flux en direct des alertes. L'Authentification
n'est pas développée.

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
  registre -->|"association, contrat JSON Schema"| telemetrie
  telemetrie -->|"MesureEnregistrée, contrat JSON Schema"| surveillance
  telemetrie -->|"mesure suspecte, contrat JSON Schema"| surveillance
  telemetrie -->|"battement de cœur, contrat JSON Schema"| surveillance
  telemetrie -->|"séries de mesures, API HTTP relayée par le backend"| tdb
  registre -->|"sujets connus, occupants d'un enclos, capteurs"| surveillance
  registre -->|"existence de l'animal"| soins
  registre -->|"existence de l'animal"| medical
  surveillance -->|"AlerteDéclenchée"| notif
  soins -->|"ObservationSignalée, événement"| medical
  registre --> tdb
  surveillance --> tdb
  soins --> tdb
  medical --> tdb
  auth -.->|"rôle de l'utilisateur"| tdb
```

| Upstream | Downstream | Ce qui passe | Contrat | Protection du downstream |
|---|---|---|---|---|
| Capteurs des fabricants | Télémétrie | messages bruts | le format de chaque fabricant, qu'on subit | couche anticorruption |
| Registre | Télémétrie | quel capteur pour quel sujet | `contrats/association-capteur.schema.json` | message vérifié contre le schéma |
| Télémétrie | Surveillance | MesureEnregistrée | `contrats/mesure.schema.json` | message vérifié contre le schéma |
| Télémétrie | Surveillance | mesure suspecte | `contrats/mesure-suspecte.schema.json` | message vérifié contre le schéma |
| Télémétrie | Surveillance | battement de cœur | `contrats/telemetrie-vie.schema.json` | message vérifié contre le schéma |
| Télémétrie | Tableaux de bord | séries de mesures | API HTTP `GET /series`, relayée par le backend sur `/api/series` | le front ne parle qu'au backend |
| Registre | Surveillance | savoir si un sujet existe, quels animaux vivent dans un enclos, quels capteurs sont installés et leur fréquence attendue | service exposé par le Registre | la surveillance ne lit pas les tables du Registre |
| Registre | Soins quotidiens, Dossier médical | savoir si un animal existe | service exposé par le Registre | ces modules ne lisent pas les tables du Registre |
| Registre | Surveillance | AnimalTransféré (prévu, pas encore émis) | événement interne au backend | |
| Surveillance | Notifications | AlerteDéclenchée | événement interne au backend | |
| Soins quotidiens | Dossier médical | ObservationSignalée (`ObservationFlagged` dans le code), avec tout le contenu de l'observation | événement interne au backend | le dossier ne lit jamais les tables des soins |
| Registre, Surveillance, Soins, Dossier médical | Tableaux de bord | ce que chaque vue doit afficher | services exposés par chaque module | |
| Authentification (pas développée) | tous les modules exposés | rôle de l'utilisateur | jeton JWT | |

La Télémétrie joue le rôle de **couche anticorruption** (Anti-Corruption Layer). Chaque
fabricant a son propre format, et la télémétrie le traduit et le vérifie, si bien que ces
formats ne sortent jamais d'elle. Le reste du système ne connaît que des Mesure, et changer de
modèle de capteur ne touche qu'un seul contexte.

Entre la Télémétrie et le backend, les deux côtés ne partagent aucun code. Ils s'appuient sur
des contrats écrits en JSON Schema dans le dossier `contrats`, vérifiés par les tests des deux
applications. Les topics qui les portent sont décrits dans `contrats/asyncapi.yaml`.

## Modèle à l'intérieur des contextes

### Surveillance (cœur)

| Notion | Chez nous |
|---|---|
| Value object | Mesure (valeur, unité, date), PlageNormale (min, max, tolérance, durée minimale), Sujet, Dépassement (une grandeur hors plage depuis tel instant) |
| Agrégat | ProfilDeSurveillance regroupe les règles d'un sujet, et on ne modifie une règle qu'en passant par lui. Alerte gère son propre cycle de vie |
| Repository | AlerteRepository et ProfilDeSurveillanceRepository, plus DépassementRepository qui garde les dépassements trop courts pour avoir ouvert une alerte. Le domaine ne voit que l'interface, JPA est derrière |
| Service du domaine | l'Évaluateur, qui applique les règles d'un profil à une mesure. Il croise le profil, l'alerte en cours et le dépassement en cours, donc il n'appartient à aucun des trois |
| Service du domaine, silence | l'évaluateur de silence (SilenceEvaluator), qui compare le dernier signe de vie d'un émetteur au délai autorisé et décide d'ouvrir, de fermer ou de ne rien faire. Il reçoit l'horloge en paramètre, donc il se teste sans attendre |
| Port du domaine, silence | le dernier battement de la télémétrie (TelemetryHeartbeat), tenu en mémoire, et l'activité des capteurs (SensorActivityRepository), la date de la dernière réception pour chaque capteur, gardée en base |
| Événement du domaine | AlerteDéclenchée |

Une alerte a l'un de ces quatre types.

| Type | Quand elle s'ouvre | Comment elle se ferme |
|---|---|---|
| Hors plage normale | une mesure sort de la plage normale de son sujet, et y reste pendant la durée minimale | toute seule, quand la valeur revient d'au moins la tolérance à l'intérieur de la plage, ou à la main |
| À vérifier sur place | une mesure suspecte arrive, avec ou sans plage normale pour ce sujet | à la main uniquement, après être allé voir |
| Télémétrie muette | plus aucun battement de cœur depuis 90 secondes. Son sujet est le service `telemetrie` | toute seule quand les battements reprennent |
| Capteur muet | rien reçu du capteur depuis plus de trois fois sa fréquence attendue. Son sujet est le capteur lui-même | toute seule quand le capteur reparle, ou s'il est retiré du Registre |

Une alerte de silence peut aussi être prise en charge ou résolue à la main. Si le silence dure
encore, une nouvelle alerte s'ouvre à la prochaine vérification.

Un exemple avec l'eau d'un bassin dont la plage normale est de 18 à 23 °C, avec une tolérance de
0,5 °C. À 23,4 °C, la valeur est hors plage et l'alerte s'ouvre, une fois la durée minimale
écoulée. À 22,8 °C, la valeur est de nouveau dans la plage mais l'alerte reste ouverte. Elle
se ferme à 22,5 °C ou moins. Du côté du minimum, c'est symétrique, avec 18,5 °C.

L'évaluation des plages a lieu à la réception d'une mesure. Celle du silence a lieu toutes les 15
secondes, par une tâche planifiée. La durée minimale se compte avec la date de
chaque mesure, depuis la première mesure hors plage. L'alerte s'ouvre à la première mesure hors
plage dont la date tombe après ce délai. Si la valeur revient dans la plage avant, le compte
repart de zéro.

Le cycle de vie d'une alerte :

```mermaid
stateDiagram-v2
  state "Ouverte" as Ouverte
  state "Prise en charge" as PriseEnCharge
  state "Résolue" as Resolue
  [*] --> Ouverte : une règle est dépassée, une mesure est suspecte ou un émetteur se tait
  Ouverte --> PriseEnCharge : quelqu'un s'en occupe
  PriseEnCharge --> Resolue : retour à la normale ou résolue à la main
  Ouverte --> Resolue : retour à la normale ou résolue à la main
  Resolue --> [*]
```

Prendre en charge une alerte, c'est dire qui s'en occupe, et la date est gardée. Résoudre à la
main demande aussi de dire qui. Seule une alerte ouverte peut être prise en charge, et une
alerte résolue ne change plus.

Il n'y a jamais plus d'une alerte active, ouverte ou prise en charge, par sujet, par grandeur et
par type d'alerte. La règle est dans l'Évaluateur et dans le cas d'usage des mesures suspectes, et
la base la garantit aussi.

### Télémétrie (microservice)

La télémétrie est construite comme un pipeline. Chaque message brut passe par une suite
d'étapes, et chaque étape peut le rejeter avec une raison.

```mermaid
flowchart LR
  brut["Message brut"] --> traduction["Traduction, un traducteur par fabricant"]
  traduction --> coherence["Vérification de cohérence"]
  coherence --> rattachement["Rattachement au sujet"]
  rattachement --> plage["Plage de mesure du capteur"]
  plage --> enregistrement["Enregistrement et outbox"]
  enregistrement --> republication["Republication, MesureEnregistrée"]
  traduction -.-> rejet["Rejet gardé avec sa raison"]
  coherence -.-> rejet
  rattachement -.-> rejet
  plage -.-> suspecte["Mesure suspecte, gardée et publiée"]
```

| Notion | Chez nous |
|---|---|
| Value object | Message brut, Mesure, Mesure rattachée (une mesure avec son sujet), Association (un capteur, la grandeur qu'il mesure et son sujet) |
| Annuaire des capteurs | la copie locale des associations publiées par le Registre, gardée en mémoire et chargée avant de traiter les mesures |
| Traducteur | un par modèle de capteur, c'est la couche anticorruption |
| Règles de cohérence | une valeur non numérique, une date invalide ou plus de 5 minutes dans le futur est rejetée |
| Plage de mesure du capteur | portée avec chaque traducteur. Une valeur au-dehors n'est pas une mesure mais une mesure suspecte |
| Message rejeté | gardé avec son contenu brut, sa raison et son type (illisible, capteur inconnu, incohérent, hors plage du capteur) |
| Événement du domaine | MesureEnregistrée, publié une fois la mesure enregistrée, et MesureSuspecte |
| Battement de cœur | publié à part des mesures, en QoS 0, sans outbox. Il ne dit rien du monde, seulement que la télémétrie tourne |
| Séries | l'historique d'un sujet pour une grandeur, brut ou agrégé par heure et par jour (moyenne, minimum, maximum, nombre de mesures), servi par l'API `GET /series` |

Les sept modèles de capteur gérés :

| Modèle | Topic | Message brut | Mesure produite | Plage du capteur | Garantie visée |
|---|---|---|---|---|---|
| Sonde de bassin | `capteurs/sonde-bassin/<id>` | `dev`, `v` en centièmes de degré, `u` valant `cC`, `ts` en secondes | température de l'eau en °C | -20 à 100 °C | au plus une fois |
| Balance | `capteurs/balance/<id>` | `dev`, `w` en grammes, `u` valant `g`, `ts` en secondes | poids en kg | 0 à 300 kg | au moins une fois |
| Capteur de porte | `capteurs/porte/<id>` | `id`, `etat` valant `ouverte` ou `fermee`, `horodatage` en ISO 8601 | état de la porte, 1 ouverte et 0 fermée | 0 à 1 | au moins une fois |
| Station climat | `capteurs/station-climat/<id>` | `sn`, `temp` en °C, `hum` en %, `time` en ISO 8601 | température de l'air sur le canal `<id>-t` et humidité sur le canal `<id>-h` | -40 à 80 °C, 0 à 100 % | au plus une fois |
| Puce thermique | `capteurs/puce-thermique/<id>` | `chip`, `dC` en dixièmes de degré, `ts` en secondes | température corporelle en °C | 25 à 45 °C | au moins une fois |
| Balise de présence | `capteurs/balise/<id>` | `beacon`, `inRange` vrai ou faux, `rssi` en dBm, `at` en ISO 8601 | présence, 1 captée et 0 absente | 0 à 1 | au plus une fois |
| Collier GPS | `capteurs/collier-gps/<id>` | `dev`, `lat` et `lon` en degrés, `sat` le nombre de satellites, `utc` en ISO 8601 | latitude sur le canal `<id>-lat` et longitude sur le canal `<id>-lon`. Un point à moins de 4 satellites est rejeté | -90 à 90°, -180 à 180° | au plus une fois |

Le sujet d'une mesure est fixé au moment où elle arrive. Si un animal change d'enclos plus
tard, son historique reste juste.

### Santé de l'animal (cœur)

| Notion | Soins quotidiens | Dossier médical |
|---|---|---|
| Entité | Observation (animal, auteur, texte, date, et qui l'a signalée et quand), Repas (animal, auteur, date, aliment, quantité en grammes, ce que l'animal en a mangé) | Consultation (vétérinaire, diagnostic, notes), Traitement (nom, dosage, dates de début, de fin prévue et de clôture) |
| Value object | Période, avec des bornes qui peuvent rester ouvertes | Observation signalée (copie de l'observation telle qu'écrite), Entrée du journal |
| Agrégat | l'observation et le repas sont chacun leur propre racine, avec leurs règles | DossierMédical (MedicalRecord), un par animal, qui regroupe ses consultations, ses traitements, ses observations signalées et son journal |
| Repository | ObservationRepository et MealRepository | MedicalRecordRepository, qui enregistre le dossier entier |
| Événement du domaine | ObservationSignalée (`ObservationFlagged`), émis quand une observation est signalée | aucun. Il écoute ObservationSignalée |

Les règles des soins :

- une observation ou un repas n'est pas daté du futur, et sans date on prend l'instant présent ;
- une observation a un auteur et un texte, un repas a un auteur, un aliment et une quantité
  positive ;
- une observation ne se signale qu'une fois ;
- on liste les observations et les repas d'un animal, ou de tous ceux d'un enclos, sur une
  période.

Les règles du dossier médical :

- un animal qui n'a encore rien d'écrit a un dossier vide ;
- une consultation a un vétérinaire et un diagnostic, et n'est pas datée du futur ;
- un traitement ne finit pas avant son début, peut se rattacher à une consultation du même
  dossier, et ne se clôture qu'une fois, en disant qui le clôture ;
- chaque écriture ajoute au journal une entrée qui dit qui a fait quoi et quand, écrite par le
  domaine lui-même, pas par l'API ;
- deux écritures simultanées dans le même dossier ne s'écrasent pas, la seconde échoue et
  demande de recharger.

Le dossier médical reçoit les observations signalées par les soigneurs, grâce à l'événement qui
porte tout leur contenu. Le vétérinaire voit ainsi, sur le même dossier, ce qu'ont noté les
soigneurs et ses propres consultations. Les mesures et les alertes de l'animal restent dans la
télémétrie et la surveillance, et c'est le front qui les rassemble avec le dossier sur la fiche
de l'animal. Si l'ajout au dossier échoue, l'observation reste côté soins seulement.

### Registre (support)

Animal, Enclos, Capteur et Affectation sont des entités simples, enregistrées directement. Une
affectation a une date de début et une date de fin. C'est ce qui permet de calculer
l'occupation d'un enclos sur douze mois et de savoir qui s'occupait d'un animal à une date
donnée. Il y a deux sortes d'affectation, celle d'un animal à un enclos et celle d'un soigneur
à un enclos. Pour un soigneur, le Registre ne garde que l'identifiant de son compte.

Quelques règles du Registre :

- un animal n'est que dans un seul enclos à la fois, et un transfert ferme l'affectation
  précédente avant d'ouvrir la suivante ;
- un enclos plein refuse un animal de plus, et un animal ne peut pas être affecté avant sa date
  d'arrivée ;
- un capteur est rattaché à un sujet qui doit exister, un animal ou un enclos.

Le Registre doit émettre AnimalTransféré quand un animal change d'enclos, ce qui n'est pas encore
fait. Il publie chaque association entre un capteur et son sujet pour la télémétrie, au
démarrage puis à chaque installation, déplacement ou retrait d'un capteur. Un retrait vide le
message retenu. Tant que le broker n'a pas confirmé, la publication est retentée toutes les 10
secondes.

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
  alerte["Alerte : eau du bassin trop chaude"]
  observation["Observation : Nayla a peu mangé"]
  veto(["Vétérinaire"])

  soigneuse -->|"1. ouvre sa journée"| journee
  journee -->|"2. montre"| alerte
  soigneuse -->|"3. prend en charge et règle le problème"| alerte
  soigneuse -->|"4. note"| observation
  observation -->|"5. arrive dans le dossier de Nayla"| veto
```

| Ce qui compte | Pourquoi |
|---|---|
| tout de suite | les alertes de ses enclos, une eau trop chaude ou trop froide, une porte restée ouverte trop longtemps, une valeur que le capteur ne sait pas mesurer |
| à regarder dans la journée | les dernières mesures de ses enclos, eau, air et porte, ses animaux à observer |
| pas pour lui | les tendances sur plusieurs mois, les enclos des autres |

Ce qu'on lui garantit : une porte qui s'ouvre ou se ferme n'est jamais oubliée par le système.
Une température de l'air peut manquer une fois, la suivante arrive une minute après.

### Le vétérinaire

```mermaid
flowchart LR
  veto(["Vétérinaire"])
  alerte["Alerte : Nayla pèse 7,4 kg, sous sa plage normale"]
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
| tout de suite | les alertes sur la santé d'un animal, poids et température corporelle |
| essentiel | l'historique complet d'un animal, mesures, observations et consultations ensemble. Les observations que les soigneurs lui signalent arrivent dans le dossier médical |
| secondaire | le confort des enclos, sauf s'il explique un problème de santé |

Ce qu'on lui garantit : une pesée ou une température corporelle n'est jamais perdue. Si un
capteur se tait, une alerte le signale, donc un trou dans une courbe ne passe pas inaperçu.
La fiche de l'animal montre côte à côte ses alertes, sa courbe de poids, sa température sur 24
heures, les observations signalées et son journal.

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
| quand ça arrive | un animal qui n'est plus capté dans son enclos, avec sa dernière position GPS |
| quand ça arrive | une arrivée d'animal, un nouveau membre de l'équipe |
| pas pour elle | chaque mesure prise une par une |

Ce qu'on lui garantit : les chiffres viennent de mesures enregistrées, et une mesure acceptée
par le système n'est jamais perdue en route. Quelques relevés de confort manquants ne changent
pas une moyenne sur un mois. Sa vue montre déjà les enclos, les alertes, l'équipe, où sont les
animaux et l'état de chaque capteur. Les indicateurs sur plusieurs mois ne sont pas développés.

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
    care["care"]
    medical["medical"]
    autres["tableaux, auth, notifications"]
  end
  pg[("base du backend, PostgreSQL, un schéma par module")]

  capteurs -->|"capteurs/type/id, QoS 0 ou 1"| emqx
  emqx -->|"session persistante"| pipeline
  pipeline -->|"mesure, outbox, messages rejetés"| ts
  ts -->|"relais de l'outbox"| pipeline
  pipeline -->|"evenements/mesures et mesures-suspectes, QoS 1"| emqx
  pipeline -->|"evenements/telemetrie/vie, QoS 0"| emqx
  emqx -->|"session persistante"| surveillance
  emqx -->|"battement, session propre"| surveillance
  registre -->|"evenements/capteurs/id, message retenu"| emqx
  emqx -->|"associations retenues"| pipeline
  care -.->|"ObservationFlagged, événement Spring"| medical
  surveillance -.->|"AlertRaised, événement Spring"| autres
  backend --> pg
```

| Ce qui compte | Où c'est décrit |
|---|---|
| au plus une fois ou au moins une fois selon le capteur | [les échanges](architecture.md#les-échanges-et-leurs-garanties) |
| un module ne lit jamais les tables d'un autre | [le backend](architecture.md#à-lintérieur-du-backend) |
| les contrats des messages | dossier `contrats` |
| l'organisation du code | [la structure du code](structure-code.md) |

### Une même garantie, plusieurs façons de la dire

| Pour | On dit | Techniquement |
|---|---|---|
| Soigneur | une porte ouverte ou fermée n'est jamais oubliée | QoS 1 entre le capteur de porte et EMQX, puis l'outbox de la télémétrie |
| Vétérinaire | une pesée n'est jamais perdue, un capteur muet est signalé | QoS 1 entre la balance et EMQX, puis l'outbox, et une alerte quand un capteur se tait |
| Équipe | si la télémétrie s'arrête, on le sait | un battement de cœur en QoS 0, et une alerte quand il manque |
| Direction | une mesure acceptée n'est jamais perdue en route | au moins une fois entre la télémétrie et le backend, grâce à l'outbox |
| Développeur | au plus une fois pour le confort, au moins une fois pour le reste, doublons absorbés | QoS 0 ou 1, session persistante, accusé après l'enregistrement, outbox, clé primaire en base, une seule alerte active par sujet, grandeur et type |
