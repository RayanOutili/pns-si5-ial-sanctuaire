# ADR 0004, Une garantie par donnée, au moins une fois avec des doublons absorbés

Statut : acceptée

## Contexte

Toutes les données n'ont pas la même importance. Une température d'enclos prise chaque minute
peut manquer une fois, une porte qui s'ouvre ou une pesée non. MQTT propose au plus une fois
(QoS 0), au moins une fois (QoS 1) et exactement une fois (QoS 2), mais seulement entre un client
et le broker, pas de bout en bout jusqu'à la base.

## Décision

Chaque capteur publie avec la garantie de sa donnée : QoS 0 pour les relevés périodiques que le
suivant remplace (eau, air, présence, position), QoS 1 pour les événements et la santé (porte,
poids, température corporelle). Après la télémétrie, tout passe au moins une fois. Les doublons
sont absorbés à chaque étape : la base des mesures refuse une seconde mesure pour le même capteur,
la même grandeur et le même instant, et le backend n'a jamais plus d'une alerte active par sujet,
grandeur et type.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| QoS 1 pour tout | plus de trafic et d'accusés pour des relevés que le suivant remplace |
| Exactement une fois (QoS 2) | ne couvre que le lien client et broker, et coûte quatre échanges par message |

## Conséquences

- Le tableau des garanties par donnée vit dans [les échanges](../architecture.md#au-plus-une-fois-au-moins-une-fois).
- Tous les traitements doivent supporter un message reçu deux fois. La clé de la table des
  mesures et l'index unique des alertes actives le garantissent jusque dans les bases.
- Deux mesures du même capteur dans la même seconde passent pour un doublon (voir la
  [FMEA](../risques.md)).
