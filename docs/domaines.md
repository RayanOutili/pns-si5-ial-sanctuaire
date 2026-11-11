# Les domaines

On part du besoin et des données, puis on découpe le problème avec le Domain-Driven Design. On passe par le
vocabulaire, les domain stories, les sous-domaines, bounded contexts, context map, et enfin le modèle à
l'intérieur de chaque contexte.

## Le besoin

Le refuge veut repérer tôt qu'un animal ou un enclos va mal, et réunir au même endroit ce que
mesurent les capteurs, ce que note le soigneur et ce que fait le vétérinaire.

| Persona | Fonctionnalités | Ce qu'il y gagne |
|---|---|---|
| Soigneur | voir sa journée et les alertes de ses enclos, prendre en charge une alerte, noter une observation ou un repas, signaler une observation au vétérinaire | il sait où aller en premier, et ce qu'il remarque arrive dans le dossier médical |
| Vétérinaire | consulter le dossier d'un animal avec ses courbes, noter consultations et traitements, régler les seuils d'alerte de chaque animal | toute la santé d'un animal sur une page, et des alertes réglées pour lui |
| Direction | voir tous les enclos, les alertes, l'équipe, où sont les animaux et les capteurs qui ne répondent plus | une vue d'ensemble sans aller sur le terrain |

Ajouter un enclos ou un animal ne doit pas demander de toucher aux écrans.

## Les données

| Donnée | D'où elle vient | Fréquence | Peut-elle manquer ? |
|---|---|---|---|
| température de l'eau | sonde de bassin | toutes les 15 s dans la démo | oui, la suivante la remplace |
| température et humidité de l'air | station climat, les deux dans un message | toutes les 30 s | oui |
| poids | balance de la mangeoire | à chaque pesée | non, une pesée est rare |
| température corporelle | puce implantée, lue à l'entrée de l'abri | à chaque passage | non, c'est la santé d'un animal |
| présence dans l'enclos | balise de l'animal, captée par la passerelle | toutes les 30 s | oui, une absence ne compte qu'au bout de 10 min |
| position GPS | collier de l'animal | toutes les 30 s | oui |
| porte | capteur de porte | à chaque ouverture ou fermeture | non, un « fermée » perdu donne une fausse alerte |
| observations, repas | soigneur | au fil de la journée | non |
| consultations, traitements, seuils | vétérinaire | à la demande | non |
| animaux, enclos, capteurs, affectations | direction, par l'API | rarement | non |
| alertes, silence des capteurs | calculées par le système | dès qu'une règle est dépassée | non |

La colonne « Peut-elle manquer ? » décide de la garantie de livraison de chaque capteur (voir
[l'architecture](architecture.md#les-échanges-et-leurs-garanties)).

## Le vocabulaire

Ces mots ont le même sens dans nos échanges, dans la doc et dans le code (entre parenthèses).

| Terme | Sens |
|---|---|
| Sujet (Subject) | ce à quoi se rapporte une mesure, un animal ou un enclos |
| Mesure (Measurement) | une valeur datée, avec son unité, pour un sujet |
| Message brut | ce qu'envoie un capteur, dans le format de son fabricant |
| Association | le lien entre un capteur et le sujet qu'il mesure |
| Canal | une grandeur d'un capteur qui en mesure plusieurs, avec son propre identifiant, comme `h5-t` |
| Plage normale (NormalRange) | le minimum et le maximum acceptables pour un sujet, avec une tolérance et une durée minimale |
| Plage du capteur | ce que le capteur sait mesurer d'après son fabricant |
| Mesure suspecte | une valeur hors de la plage du capteur, panne ou vraie urgence |
| Profil de surveillance (MonitoringProfile) | l'ensemble des plages normales d'un sujet |
| Alerte (Alert) | le constat qu'une règle n'est pas respectée |
| Prise en charge | le moment où quelqu'un s'occupe d'une alerte |
| Capteur muet | un capteur dont on n'a rien reçu depuis plus de trois fois sa fréquence attendue |
| Battement de cœur | le message régulier par lequel la télémétrie montre qu'elle tourne |
| Présence | le fait qu'un animal soit capté dans son enclos grâce à sa balise |
| Affectation | un animal dans un enclos, ou un soigneur sur un enclos, entre deux dates |
| Observation | ce qu'un soigneur remarque sur un animal, avec ses mots |
| Signalement | le geste qui envoie une observation au vétérinaire |
| Consultation, Traitement | l'examen d'un animal et ce que le vétérinaire prescrit, jusqu'à sa clôture |
| Dossier médical | consultations, traitements, observations signalées et journal d'un animal |

## Les domain stories

Un scénario par persona, avec ses mots à lui.

### Le soigneur

```mermaid
flowchart LR
  soigneuse(["Soigneuse"])
  journee["Ses enclos du jour"]
  alerte["Eau du bassin trop chaude"]
  observation["Observation « Nayla a peu mangé »"]
  veto(["Vétérinaire"])

  soigneuse -->|"1. ouvre sa journée"| journee
  journee -->|"2. montre"| alerte
  soigneuse -->|"3. prend en charge et règle le problème"| alerte
  soigneuse -->|"4. note et signale"| observation
  observation -->|"5. arrive dans le dossier de Nayla"| veto
```

Ce qui compte pour lui tout de suite, c'est une eau trop chaude, une porte restée ouverte, une valeur
impossible. Les tendances sur plusieurs mois ne le concernent pas.

### Le vétérinaire

```mermaid
flowchart LR
  veto(["Vétérinaire"])
  alerte["Nayla ne pèse plus que 7,4 kg"]
  fiche["Dossier de Nayla"]
  courbes["Courbes du poids et de la température"]
  notes["Observations des soigneurs"]
  consultation["Consultation et traitement"]
  plage["Plage normale du poids"]

  alerte -->|"1. prévient"| veto
  veto -->|"2. ouvre"| fiche
  fiche -->|"3. montre côte à côte"| courbes
  fiche -->|"3. montre côte à côte"| notes
  veto -->|"4. examine et note"| consultation
  veto -->|"5. ajuste pour cet animal"| plage
```

Ce qui compte pour lui, c'est qu'une pesée ou une température ne se perde jamais, et qu'un capteur qui
se tait soit signalé, pour qu'un trou dans une courbe ne passe pas inaperçu.

### La direction

```mermaid
flowchart LR
  direction(["Directrice"])
  indicateurs["Indicateurs du refuge"]
  incidents["Incidents par semaine"]
  occupation["Occupation sur 12 mois"]
  muet["Capteur muet dans l'enclos des lynx"]
  registre["Registre avec un nouvel animal et un nouveau compte"]

  direction -->|"1. consulte chaque semaine"| indicateurs
  indicateurs -->|"2. détaille"| incidents
  indicateurs -->|"2. détaille"| occupation
  indicateurs -->|"3. signale"| muet
  direction -->|"4. fait remplacer"| muet
  direction -->|"5. enregistre une arrivée et crée un compte"| registre
```

Ce qui compte pour elle, c'est l'état d'ensemble semaine après semaine et pas chaque mesure une
par une. Elle veut aussi savoir tout de suite qu'un animal n'est plus capté dans son enclos, avec
sa dernière position GPS.

## Sous-domaines et bounded contexts

| Sous-domaine | Type | Bounded context | Où il vit |
|---|---|---|---|
| Surveillance | cœur | Surveillance | module du backend |
| Santé de l'animal | cœur | Soins quotidiens et Dossier médical | deux modules du backend |
| Télémétrie | support | Télémétrie | microservice à part |
| Registre | support | Registre | module du backend |
| Pilotage | support | les trois espaces du front | front, qui assemble les API |
| Identité et accès | générique | Authentification | module du backend, en couches simples |
| Notifications | générique | flux en direct des alertes | module Surveillance |

Les deux sous-domaines cœur sont notre valeur ajoutée. Des logiciels de dossier médical pour les
zoos existent déjà, notre différence est de les croiser avec un suivi automatique et des règles
propres à chaque animal. C'est là qu'on a mis le plus de soin, avec un modèle riche, une architecture
hexagonale et des tests sur les règles. Les contextes support restent simples.

La Santé de l'animal a deux contextes parce que les deux métiers ne parlent pas la même langue. Le
soigneur écrit « Nayla boite et a peu mangé », le vétérinaire « boiterie antérieure gauche,
anti-inflammatoire pendant 5 jours ». Un seul modèle serait flou pour les deux.

Un même mot change de sens d'un contexte à l'autre. Pour le Registre, un animal est une fiche avec
une espèce et un enclos. Pour la Surveillance, c'est un sujet avec des règles. Pour le Dossier
médical, c'est un patient. Chaque contexte garde son modèle, et ils ne partagent que l'identifiant.

## La context map

```mermaid
flowchart LR
  capteurs(["Capteurs des fabricants"])
  subgraph ms["Microservice"]
    telemetrie["Télémétrie"]
  end
  subgraph backend["Backend"]
    auth["Authentification"]
    registre["Registre"]
    surveillance["Surveillance"]
    soins["Soins quotidiens"]
    medical["Dossier médical"]
  end
  front["Espaces du front"]

  capteurs -->|"formats des fabricants"| telemetrie
  registre -->|"associations, JSON Schema"| telemetrie
  telemetrie -->|"mesures, mesures suspectes, battement, JSON Schema"| surveillance
  registre -->|"sujets, occupants, capteurs"| surveillance
  registre -->|"l'animal existe ?"| soins
  registre -->|"l'animal existe ?"| medical
  soins -->|"ObservationFlagged"| medical
  auth -->|"affecte le soigneur"| registre
  registre & surveillance & soins & medical --> front
  telemetrie -->|"séries, relayées par le backend"| front
```

| Relation | Type | Ce qui protège le contexte en aval |
|---|---|---|
| Capteurs → Télémétrie | on subit le format de chaque fabricant | la Télémétrie est une couche anticorruption, les formats ne sortent jamais d'elle |
| Registre → Télémétrie | client et fournisseur, par contrat publié | message vérifié contre `association-capteur.schema.json` |
| Télémétrie → Surveillance | langage publié | messages vérifiés contre les schémas du dossier `contrats` |
| Registre → Surveillance, Soins, Dossier | client et fournisseur, dans le processus | un service exposé par le Registre, jamais ses tables |
| Authentification → Registre | client et fournisseur, dans le processus | le service d'affectation du Registre, l'Authentification ne connaît ni enclos ni animaux |
| Soins → Dossier médical | événement du domaine | l'événement porte tout le contenu, le dossier ne lit pas les tables des soins |
| Modules → front | lecture par les API | le front ne parle qu'au backend |

Entre la Télémétrie et le backend, aucun code n'est partagé, seulement les contrats JSON Schema
du dossier `contrats`, vérifiés par les tests des deux côtés.

## Le modèle dans chaque contexte

### Surveillance

| Notion | Chez nous |
|---|---|
| Value objects | Mesure, PlageNormale, Sujet, Dépassement (une grandeur hors plage depuis tel instant) |
| Agrégats | ProfilDeSurveillance, par qui passe toute modification d'une plage, et Alerte, qui gère son cycle de vie |
| Repositories | AlertRepository, MonitoringProfileRepository, BreachRepository, des interfaces du domaine, JPA derrière |
| Services du domaine | l'Évaluateur, qui croise profil, alerte et dépassement en cours, et l'évaluateur de silence, qui reçoit l'horloge en paramètre pour se tester sans attendre |
| Événements | AlertChanged et AlertRaised |

| Type d'alerte | Quand elle s'ouvre | Comment elle se ferme |
|---|---|---|
| hors plage normale | une valeur sort de la plage et y reste la durée minimale | seule, au retour dans la plage moins la tolérance |
| à vérifier sur place | une mesure suspecte arrive | à la main, après être allé voir |
| capteur muet | rien depuis trois fois la fréquence attendue | seule, quand le capteur reparle |
| télémétrie muette | plus de battement depuis 90 s | seule, quand les battements reprennent |

```mermaid
stateDiagram-v2
  state "Ouverte" as Ouverte
  state "Prise en charge" as PriseEnCharge
  state "Résolue" as Resolue
  [*] --> Ouverte : règle dépassée, mesure suspecte ou silence
  Ouverte --> PriseEnCharge : quelqu'un s'en occupe
  PriseEnCharge --> Resolue : retour à la normale ou à la main
  Ouverte --> Resolue : retour à la normale ou à la main
  Resolue --> [*]
```

Il n'y a jamais plus d'une alerte active par sujet, grandeur et type. La règle est dans le domaine,
et un index unique la garantit aussi en base.

### Télémétrie

| Notion | Chez nous |
|---|---|
| Value objects | Message brut, Mesure, Mesure rattachée à son sujet, Association |
| Traducteurs | un par modèle de capteur, c'est la couche anticorruption |
| Annuaire | la copie locale des associations publiées par le Registre |
| Événements | MesureEnregistrée et MesureSuspecte, publiés par l'outbox |

| Capteur | Message brut | Mesures produites | Plage du capteur |
|---|---|---|---|
| sonde de bassin | `dev`, `v` en centièmes de degré, `ts` | température de l'eau | -20 à 100 °C |
| balance | `dev`, `w` en grammes, `ts` | poids en kg | 0 à 300 kg |
| porte | `id`, `etat` (`ouverte` ou `fermee`), `horodatage` | état, 1 ouverte et 0 fermée | 0 à 1 |
| station climat | `sn`, `temp`, `hum`, `time` | air sur `<id>-t`, humidité sur `<id>-h` | -40 à 80 °C, 0 à 100 % |
| puce thermique | `chip`, `dC` en dixièmes de degré, `ts` | température corporelle | 25 à 45 °C |
| balise | `beacon`, `inRange`, `rssi`, `at` | présence, 1 captée et 0 absente | 0 à 1 |
| collier GPS | `dev`, `lat`, `lon`, `sat`, `utc` | latitude sur `<id>-lat`, longitude sur `<id>-lon` | -90 à 90°, -180 à 180° |

Le sujet d'une mesure est fixé à son arrivée. Si un animal change d'enclos, son historique reste
juste.

### Santé de l'animal

| Notion | Soins quotidiens | Dossier médical |
|---|---|---|
| Entités | Observation, Repas | Consultation, Traitement |
| Value objects | Période | Observation signalée, Entrée du journal |
| Agrégats | l'observation et le repas, chacun sa racine | le DossierMédical d'un animal, avec ses consultations, traitements, observations signalées et journal |
| Repositories | ObservationRepository, MealRepository | MedicalRecordRepository, qui enregistre le dossier entier |
| Événements | ObservationFlagged, quand une observation est signalée | il écoute ObservationFlagged |

Le domaine porte quelques règles. Rien n'est daté du futur, une observation ne se signale
qu'une fois, un traitement ne se clôture qu'une fois, chaque écriture dans le dossier ajoute une
entrée au journal, et deux écritures simultanées dans le même dossier ne s'écrasent pas, la seconde
reçoit un 409.

### Registre

Animal, Enclos, Capteur et Affectation sont des entités simples, enregistrées directement. Un
animal n'est que dans un enclos à la fois, un enclos plein refuse un animal de plus, et un capteur
se rattache à un sujet qui existe. Le Registre publie chaque association capteur et sujet pour la
télémétrie, au démarrage puis à chaque changement, et la republie tant que le broker n'a pas
confirmé.
