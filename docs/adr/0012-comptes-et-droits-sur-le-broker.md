# ADR 0012 - Des comptes et des droits par topic sur le broker

Décision acceptée.

## Contexte

Au départ, n'importe quel client pouvait se connecter au broker et publier n'importe où, par
exemple un faux message sur `evenements/mesures` ou une association détournée vers un autre
animal.

## Décision

EMQX demande un compte, déclaré dans `emqx/utilisateurs.csv`, un par capteur, nommé comme son
identifiant, et un par service. Les droits sont dans `emqx/droits.conf`, et un capteur ne publie que
sous `capteurs/+/<son identifiant>`, seule la télémétrie publie les mesures et son battement,
seul le backend publie les associations, et tout le reste est refusé. Seuls Traefik et le port
MQTT sont ouverts au réseau, le reste n'est joignable que depuis la machine.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Certificats clients | plus solides, mais une clé à gérer pour chaque capteur |
| Un service d'identité pour le broker | un service de plus pour une liste de comptes connue |

## Conséquences

- Un message publié hors de ses droits est ignoré, et le backend vérifie en plus chaque message
  contre son schéma.
- Les mots de passe du dépôt sont ceux de la démonstration, et le port MQTT n'est pas chiffré
  (voir la [FMEA](../risques.md)).
