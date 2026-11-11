# ADR 0005 - Une seule instance de télémétrie

Décision acceptée.

## Contexte

On aurait pu répartir la charge entre plusieurs instances de la télémétrie avec un abonnement
partagé d'EMQX. Mais quand l'unique instance d'un groupe partagé s'arrête, EMQX jette le message
qu'elle n'avait pas encore acquitté, alors qu'il le garde pour un abonnement simple en session
persistante.

## Décision

Une seule instance, avec un abonnement simple en session persistante d'un jour, un accusé envoyé
après l'enregistrement, et un annuaire des capteurs chargé avant d'ouvrir la connexion des
capteurs.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Plusieurs instances en abonnement partagé | perte de mesures au redémarrage, justement le cas qu'on veut couvrir |

## Conséquences

- Pas de répartition de charge, et la télémétrie est un point unique de défaillance, compensé par
  la reprise après un arrêt et par le battement de cœur (voir l'[ADR 0008](0008-battement-de-coeur-et-silence-par-capteur.md)).
- À notre volume, une instance suffit largement. Passer à plusieurs demanderait de revoir ce
  choix.
