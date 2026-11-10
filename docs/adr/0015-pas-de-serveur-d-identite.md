# ADR 0015, Pas de serveur d'identité

Statut : acceptée, pas développée

## Contexte

Trois rôles, soigneur, vétérinaire et direction, utilisent un système interne au refuge.

## Décision

Les comptes et les rôles devaient être gérés par un module Authentification du backend, avec
Spring Security et des jetons JWT qui portent le rôle. Ce module n'est pas développé : chaque
espace du front prend une identité de démonstration.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Keycloak ou un autre serveur d'identité | connexion unique et double authentification, mais un service de plus à faire tourner pour trois rôles |

## Conséquences

- L'API du backend n'a aucune authentification, dossier médical compris.
- Les noms qui signent une prise en charge ou une saisie sont déclarés, pas vérifiés (voir la
  [FMEA](../risques.md)).
