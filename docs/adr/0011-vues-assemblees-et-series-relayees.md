# ADR 0011 - Des vues assemblées à la demande et des séries relayées par le backend

Décision acceptée.

## Contexte

Chaque persona a son écran, qui croise plusieurs modules et l'historique des mesures. La
télémétrie possède les mesures et ne doit pas être exposée sur le réseau.

## Décision

Chaque écran assemble à l'ouverture les API des modules dont il a besoin. Le backend relaie sans
les transformer les demandes de séries à la télémétrie, sur `/api/series` et
`/api/series/derniere`. Quand la télémétrie ne répond pas, il renvoie une erreur 503 claire et
l'écran affiche « pas de mesure ». Les tendances longues lisent les agrégats continus de
TimescaleDB.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Séparer écriture et lecture (CQRS) avec des vues tenues à jour par événements | plus rapide à grande échelle, mais bien plus de code et de synchronisation pour notre taille |
| Le front appelle la télémétrie directement | une seconde porte d'entrée, et la télémétrie exposée sur le réseau |

## Conséquences

- Ajouter un enclos ou un animal ne demande pas de toucher aux écrans.
- Une route de vue côté backend reste possible si un écran devient trop bavard.
