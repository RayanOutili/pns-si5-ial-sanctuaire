# ADR 0002, Un seul broker, EMQX, pour les capteurs et les événements

Statut : acceptée

## Contexte

Les capteurs parlent MQTT. La télémétrie et le backend doivent aussi s'échanger des mesures
vérifiées, des mesures suspectes, un battement de cœur et les associations des capteurs, avec
des garanties de livraison et une reprise après un arrêt.

## Décision

EMQX sert à la fois aux capteurs et aux événements entre la télémétrie et le backend. On s'appuie
sur ses sessions persistantes, ses messages retenus, ses comptes et ses droits par topic.

## Alternatives écartées

| Broker | Ce qu'il apporterait | Pourquoi on ne le prend pas |
|---|---|---|
| Kafka | relire l'historique des messages, de très gros volumes | l'historique est déjà dans TimescaleDB, et notre volume est faible |
| RabbitMQ ou ActiveMQ Artemis | nouveaux essais et file des messages qu'on n'arrive pas à traiter | on obtient la même chose avec la table des messages rejetés et l'outbox de la télémétrie |
| Mosquitto | plus léger | il ferait aussi l'affaire. EMQX a été retenu pour son dashboard, qui montre les clients, les sessions et les messages retenus pendant les essais |

## Conséquences

- Un seul système à exploiter et à sécuriser.
- Si le refuge grandissait au point de devoir relire les messages ou de calculer des règles sur
  des fenêtres de temps en continu, Kafka deviendrait pertinent.
