# ADR 0001 - La télémétrie en service à part et le reste en monolithe modulaire

Décision acceptée.

## Contexte

Les mesures des capteurs arrivent en flux continu, dans le format de chaque fabricant, et
forment des séries temporelles. Le reste du métier (registre, surveillance, soins, dossier
médical) est fait de formulaires, de règles et de lectures, avec peu d'écritures. Une rafale de
messages ne doit pas ralentir les écrans, et les mesures doivent continuer d'être enregistrées
pendant un redémarrage du backend.

## Décision

La télémétrie est un microservice NestJS à part, avec sa propre base. Elle traduit, vérifie,
enregistre et republie des mesures propres. Tout le reste vit dans un backend Spring Boot, un
monolithe modulaire avec un paquet par bounded context. Le backend s'abonne aux mesures
vérifiées, jamais aux messages bruts.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Tout dans le backend | une rafale de capteurs pèserait sur les écrans, et la logique de traduction se mêlerait aux règles métier |
| Un microservice par bounded context | cinq services, cinq bases et autant de contrats pour une petite équipe et un faible volume. Les contextes du backend se parlent surtout par appels simples dans le même processus |

## Conséquences

- La télémétrie est la couche anticorruption, et un nouveau modèle de capteur ne touche qu'elle.
- Deux langages et deux chaînes d'outils, Maven et npm. Les deux côtés ne partagent que des
  contrats JSON Schema, vérifiés par les tests des deux applications.
- Un service de plus à déployer, et les écrans passent par le backend pour lire les séries
  (voir l'[ADR 0011](0011-vues-assemblees-et-series-relayees.md)).
