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

Les données arrivent de deux façons différentes :

- les capteurs envoient des mesures automatiquement, certains en continu à intervalle régulier,
  d'autres seulement quand quelque chose se passe (une porte qui s'ouvre, par exemple) ;
- les formulaires remplis par les soigneurs et le vétérinaire, eux, ne se déclenchent pas tout
  seuls : on va les chercher quand quelqu'un les remplit.

Capteurs envisagés pour l'instant :

- température et humidité de l'enclos (temp du bassin également)
- poids (balance ou mangeoire connectée)
- température corporelle
- comptage de présence dans un enclos collectif
- capteur de porte / clôture

Chaque animal a sa propre fiche (poids, température, alimentation) dès son arrivée. 
Pour les enclos : température, humidité, nombre d'individus présents

## Fonctionnalités du système

Pour le soigneur : voir l'état du jour de son enclos et les alertes en cours, pouvoir noter une observation sur un animal.

Pour le vétérinaire : consulter l'historique de santé d'un animal, être prévenu si une mesure sort de la normale, régler lui-même les seuils d'alerte.

Pour la direction : voir tous les enclos d'un coup d'œil, suivre les tendances d'occupation et d'incidents dans le temps.

Un point important à respecter : pouvoir ajouter un nouvel enclos ou un nouvel animal sans avoir à retoucher le code des tableaux de bord existants.

## Architecture


## Analyse des risques


## Stack technique
