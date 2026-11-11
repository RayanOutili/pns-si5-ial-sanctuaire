# ADR 0006 - Deux bases avec TimescaleDB pour les mesures et PostgreSQL pour le métier

Décision acceptée.

## Contexte

Les mesures s'écrivent en continu et se lisent en séries sur des jours ou des mois. Le reste du
métier est fait de peu d'écritures et de requêtes variées. Une panne de la base du métier ne doit
pas empêcher d'enregistrer les mesures.

## Décision

Une base TimescaleDB appartient à la télémétrie, avec les mesures, l'outbox, les messages rejetés
et deux agrégats continus par heure et par jour. Une base PostgreSQL appartient au backend, avec
un schéma par module (`registry`, `monitoring`, `care`, `medical`). Les deux schémas évoluent par
migrations versionnées, Flyway côté backend et TypeORM côté télémétrie, jouées au démarrage.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| SQLite | une seule écriture à la fois alors que les capteurs écrivent en continu, rien pour les séries temporelles |
| InfluxDB pour les mesures | un autre moteur avec son propre langage de requête, alors que TimescaleDB reste du PostgreSQL |
| Une seule base pour tout | une rafale de mesures pèserait sur le métier, et une panne arrêterait tout |
| Un script SQL d'initialisation | ne s'exécute que sur une base vide, chaque changement de schéma demanderait d'intervenir à la main |

## Conséquences

- Les courbes sur plusieurs mois lisent des agrégats déjà calculés, et le temps réel complète la
  dernière tranche.
- Un module du backend ne lit jamais les tables d'un autre, même dans la même base.
- Deux bases à sauvegarder.
