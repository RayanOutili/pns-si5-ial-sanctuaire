# ADR 0014 - Une position GPS poussée par le collier en MQTT

Décision acceptée, elle remplace l'interrogation de l'API du fabricant.

## Contexte

L'architecture prévoyait d'interroger toutes les 15 minutes l'API HTTP du fabricant des balises
GPS. En construisant la présence et la position des animaux, on a préféré un collier qui publie
lui-même ses points, comme les autres capteurs.

## Décision

Le collier publie sa position en MQTT sur `capteurs/collier-gps/<id>`, avec le nombre de
satellites utilisés. Un point pris avec moins de 4 satellites est rejeté comme incohérent. La
présence d'un animal dans son enclos vient d'une balise Bluetooth qu'il porte et que la
passerelle de l'enclos capte ou non, et une absence de plus de 10 minutes ouvre une alerte par
la plage normale de la présence.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Interroger l'API du fabricant | un second mode d'arrivée des mesures, avec sa planification, ses erreurs HTTP et ses clés d'accès, pour une seule donnée |
| Calculer la présence à partir du GPS | il faudrait le périmètre de chaque enclos dans le Registre, et un point GPS à quelques mètres près ne dit pas de quel côté d'un grillage est l'animal |

## Conséquences

- Toutes les mesures arrivent par le même chemin et profitent des mêmes garanties.
- L'alerte d'absence n'a demandé aucun code dans la surveillance, seulement une plage normale.
- Le périmètre GPS des enclos n'existe pas, donc une sortie de zone n'est pas détectée par le
  GPS.
