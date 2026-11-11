# ADR 0013 - Un canal par grandeur pour les capteurs qui en mesurent plusieurs

Décision acceptée.

## Contexte

La station climat envoie la température et l'humidité de l'air dans un seul message, et le
collier GPS la latitude et la longitude. Or une association du Registre lie un capteur à une seule
grandeur, et toute la chaîne, du silence d'un capteur à la plage normale, raisonne par grandeur.

## Décision

Le traducteur d'un capteur peut rendre plusieurs mesures. Chaque grandeur devient un canal du
boîtier, avec son propre identifiant dans le Registre (`h5-t` et `h5-h` pour la station `h5`,
`g8-lat` et `g8-lon` pour le collier `g8`). Le boîtier publie toujours sous son propre identifiant,
et la télémétrie vérifie que le message vient bien du boîtier du topic. Si un seul canal est
inconnu du Registre, tout le message est rejeté.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Une association avec plusieurs grandeurs | change le contrat d'association, le Registre, le silence et les écrans, alors que le reste raisonne par grandeur |
| Une mesure à plusieurs valeurs | toutes les règles et toutes les courbes devraient savoir lire plusieurs valeurs |
| Demander au fabricant un message par grandeur | on subit le format du fabricant, c'est le rôle de la couche anticorruption |

## Conséquences

- Le backend n'a pas changé, car un canal est un capteur comme un autre.
- Un canal peut se taire, être réglé ou déplacé sans toucher à l'autre.
- Une position se lit en deux mesures, que l'écran recompose.
