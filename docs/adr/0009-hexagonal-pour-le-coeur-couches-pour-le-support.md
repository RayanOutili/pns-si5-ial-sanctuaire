# ADR 0009 - Une architecture hexagonale pour le cœur et des couches simples pour le support vérifiées par ArchUnit

Décision acceptée.

## Contexte

Les sous-domaines n'ont pas la même valeur. La surveillance et la santé de l'animal portent les
règles qui font la différence, le Registre est nécessaire mais simple. Les modules du backend sont
des paquets d'un seul projet Maven, donc rien n'empêche un module d'en importer un autre.

## Décision

La surveillance est en architecture hexagonale. Son domaine ne connaît ni Spring ni la base, et
ses règles se testent seules. Les soins et le dossier médical ont aussi un domaine sans Spring. Le
Registre reste en couches simples. Un test ArchUnit vérifie à chaque build qu'aucun domaine ne
dépend de Spring ou de la base, qu'aucun cas d'usage ne dépend d'un contrôleur, qu'aucun module ne
touche à l'intérieur du Registre, que le dossier médical ne connaît des soins que l'événement
`ObservationFlagged`, et qu'il n'y a pas de cycle entre modules.

## Alternatives écartées

| Alternative | Pourquoi on ne la prend pas |
|---|---|
| Hexagonal partout | de la cérémonie pour un registre fait de fiches |
| Un projet Maven par module | des frontières vérifiées par le compilateur, mais un build plus lourd pour notre taille |
| Des frontières tenues par convention | elles finissent par céder sans que personne le voie |

## Conséquences

- L'effort suit la valeur du sous-domaine.
- Une dépendance interdite casse le build, la CI la voit tout de suite.
- Un module pourrait sortir en service à part, comme la télémétrie, sans tout réécrire.
