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
et celles que l'équipe saisit. S'y ajoutent celles que le système calcule lui-même.

| Donnée | D'où elle vient | Comment elle arrive | Fréquence prévue |
|---|---|---|---|
| Température et humidité de l'enclos | capteur d'enclos | MQTT | toutes les 5 min |
| Température de l'eau du bassin | sonde de bassin | MQTT | toutes les 5 min |
| Poids | balance ou mangeoire connectée | MQTT | à chaque pesée |
| Température corporelle | capteur individuel | MQTT | toutes les 15 min |
| Position GPS | balise de l'animal | on interroge l'API du fabricant | toutes les 15 min |
| Présence dans un enclos collectif | compteur de passage | MQTT | à chaque passage |
| Porte ou clôture | capteur de porte | MQTT | à chaque ouverture ou fermeture |
| État des capteurs | broker MQTT | message envoyé quand un capteur se déconnecte | quand un capteur tombe |
| Observations, repas | soigneur | formulaire | au fil de la journée |
| Consultations, traitements | vétérinaire | formulaire | à la demande |
| Seuils d'alerte | vétérinaire | formulaire | rarement |
| Animaux, enclos, capteurs installés, affectations | direction | formulaire | rarement |
| Comptes et rôles | direction | formulaire | rarement |
| Alertes | calculées par le système | | dès qu'une règle est dépassée |
| Indicateurs et tendances | calculés par le système | | à l'ouverture du tableau de bord |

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

## Architecture


## Analyse des risques


## Stack technique
