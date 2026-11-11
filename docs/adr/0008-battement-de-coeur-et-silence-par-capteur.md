# ADR 0008 - Un battement de cœur et un silence jugé à la fréquence de chaque capteur

Décision acceptée.

## Contexte

Un capteur en panne ou une télémétrie arrêtée ne produisent aucune mesure fausse, seulement plus
de mesures, et aucune règle de seuil ne s'en aperçoit. Le contrôle de santé de Docker peut
redémarrer un conteneur mais ne prévient personne.

## Décision

La télémétrie publie un battement de cœur toutes les 30 secondes, en QoS 0, sans outbox ni rejeu.
Le backend ouvre une alerte « télémétrie muette » après 90 secondes sans battement. Chaque capteur
a une fréquence attendue dans le Registre, et il est déclaré muet au-delà de trois fois cette
fréquence. Tant que la télémétrie est muette, aucune alerte de capteur muet ne s'ouvre.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Le seul contrôle de santé Docker | il parle à la machine, pas à l'équipe |
| Un délai unique pour tous les capteurs | une sonde qui envoie toutes les 30 secondes et une balance qui pèse rarement n'ont pas le même silence normal |
| Rejouer les battements perdus | une rafale de vieux battements masquerait le silence qui vient d'arriver |

## Conséquences

- Le silence devient une alerte comme les autres, avec quelqu'un qui la prend en charge.
- Un capteur à événements comme une porte n'a pas de fréquence naturelle, on lui donne un jour,
  il n'est donc déclaré muet qu'après trois jours.
- Le dernier battement est en mémoire, donc après un redémarrage du backend, le silence se compte
  depuis ce redémarrage.
