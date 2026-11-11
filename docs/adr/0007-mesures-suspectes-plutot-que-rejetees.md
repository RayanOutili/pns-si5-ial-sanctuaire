# ADR 0007 - Des mesures suspectes plutôt que rejetées

Décision acceptée.

## Contexte

Une valeur que le capteur ne sait pas mesurer, comme 150 °C pour une sonde de bassin, peut être
une panne comme une vraie urgence, par exemple un incendie près du bassin. La jeter dans un
journal reviendrait à ignorer peut-être la seconde.

## Décision

La télémétrie connaît seulement ce que chaque capteur peut mesurer d'après la fiche de son
fabricant. Une valeur au-dehors n'entre pas dans les courbes, elle est gardée avec sa raison et
publiée sur `evenements/mesures-suspectes`. Le backend ouvre alors une alerte « à vérifier sur
place », qui ne se ferme qu'à la main. Ce qui est normal ou non pour un bassin ou un animal se
règle uniquement dans la surveillance, avec les plages normales.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Rejeter la valeur | une urgence réelle passerait inaperçue |
| L'enregistrer comme une mesure normale | une panne fausserait les courbes et les moyennes |
| Juger la plausibilité dans la télémétrie | la règle métier vivrait à deux endroits |

## Conséquences

- Une règle métier ne vit qu'à un endroit.
- Une seule alerte « à vérifier sur place » par sujet et grandeur. Tant qu'elle n'est pas
  résolue, les mesures suspectes suivantes sont seulement journalisées.
