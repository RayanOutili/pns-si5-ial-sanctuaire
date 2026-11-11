# ADR 0003 - Une outbox pour publier les mesures enregistrées

Décision acceptée.

## Contexte

Enregistrer une mesure puis la publier sont deux écritures vers deux systèmes. Si la télémétrie
s'arrête entre les deux, la mesure est en base mais le backend ne la verra jamais, et aucune
alerte ne s'ouvrira.

## Décision

La mesure et le message à publier sont écrits dans la même transaction, dans une table `outbox`
de la base des mesures. Un relais publie les messages en attente en QoS 1, du plus ancien au plus
récent, juste après l'enregistrement puis chaque seconde, et les marque une fois confirmés par le
broker. Une mesure suspecte suit le même chemin.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Publier juste après l'enregistrement | plus court à écrire, mais laisse un trou si la télémétrie s'arrête entre les deux |
| Capture des changements de la base (Debezium) | un composant lourd de plus pour une seule table |

## Conséquences

- Une mesure acceptée n'est jamais perdue en route vers le backend.
- Un arrêt entre la publication et le marquage produit un doublon, que le backend absorbe
  (voir l'[ADR 0004](0004-au-moins-une-fois-et-doublons-absorbes.md)).
- Un décalage d'une seconde au plus quand le relais rattrape un retard, et une table de plus,
  purgée au bout d'un jour.
