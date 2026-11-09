# Décisions d'architecture

Chaque décision qui engage l'architecture est écrite en ADR (Architecture Decision Record) : le
contexte qui l'a rendue nécessaire, la décision, les alternatives écartées et ses conséquences.
Une décision remplacée n'est pas effacée, sa nouvelle version dit ce qu'elle remplace.

| ADR | Décision | Statut |
|---|---|---|
| [0001](0001-telemetrie-en-service-a-part.md) | La télémétrie en service à part, le reste en monolithe modulaire | acceptée |
| [0002](0002-un-seul-broker-emqx.md) | Un seul broker, EMQX, pour les capteurs et les événements | acceptée |
| [0003](0003-outbox-pour-publier-les-mesures.md) | Une outbox pour publier les mesures enregistrées | acceptée |
| [0004](0004-au-moins-une-fois-et-doublons-absorbes.md) | Une garantie par donnée, au moins une fois avec des doublons absorbés | acceptée |
| [0005](0005-une-seule-instance-de-telemetrie.md) | Une seule instance de télémétrie | acceptée |
| [0006](0006-deux-bases-timescaledb-et-postgresql.md) | Deux bases, TimescaleDB pour les mesures et PostgreSQL pour le métier | acceptée |
| [0007](0007-mesures-suspectes-plutot-que-rejetees.md) | Des mesures suspectes plutôt que rejetées | acceptée |
| [0008](0008-battement-de-coeur-et-silence-par-capteur.md) | Un battement de cœur et un silence jugé à la fréquence de chaque capteur | acceptée |
| [0009](0009-hexagonal-pour-le-coeur-couches-pour-le-support.md) | Une architecture hexagonale pour le cœur, des couches simples pour le support, vérifiées par ArchUnit | acceptée |
| [0010](0010-flux-sse-plutot-que-websocket.md) | Un flux d'événements envoyés par le serveur plutôt que WebSocket | acceptée |
| [0011](0011-vues-assemblees-et-series-relayees.md) | Des vues assemblées à la demande et des séries relayées par le backend | acceptée |
| [0012](0012-comptes-et-droits-sur-le-broker.md) | Des comptes et des droits par topic sur le broker | acceptée |
| [0013](0013-capteurs-a-plusieurs-grandeurs.md) | Un canal par grandeur pour les capteurs qui en mesurent plusieurs | acceptée |
| [0014](0014-position-gps-poussee-par-le-collier.md) | Une position GPS poussée par le collier en MQTT | acceptée, remplace l'interrogation de l'API du fabricant |
| [0015](0015-pas-de-serveur-d-identite.md) | Pas de serveur d'identité | acceptée, pas développée |
