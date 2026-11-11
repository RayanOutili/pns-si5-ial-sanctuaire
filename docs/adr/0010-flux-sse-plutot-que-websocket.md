# ADR 0010 - Un flux d'événements envoyés par le serveur plutôt que WebSocket

Décision acceptée.

## Contexte

Les écrans doivent montrer une alerte dès qu'elle s'ouvre, est prise en charge ou se ferme, sans
recharger la page. Les messages ne vont que du backend vers le front.

## Décision

Le backend expose `GET /api/alertes/flux`, un flux d'événements envoyés par le serveur (SSE). Il
ne porte que l'identifiant et le statut de l'alerte, et l'écran relit ensuite les données par les
routes habituelles. Un commentaire part toutes les 25 secondes pour garder la connexion ouverte.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| WebSocket avec STOMP | utile si le front envoyait aussi des messages en continu, ce qui n'est pas le cas, et une bibliothèque de plus de chaque côté |
| Relire toutes les alertes à intervalle régulier | du retard et des requêtes pour rien |

## Conséquences

- Le flux passe tel quel par Traefik, et le navigateur le rouvre seul s'il se coupe.
- Une seule source de vérité, les routes REST.
- Les notifications hors des écrans ouverts, par SMS ou courriel, ne sont pas développées.
