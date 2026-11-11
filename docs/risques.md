# Analyse des risques

## Méthode

On suit une FMEA. Chaque défaillance reçoit trois notes de 1 à 10, la gravité (G), l'occurrence
(O) et la détection (D, où 10 veut dire jamais détectée). La priorité vaut G × O × D. On traite
les plus hautes, et toute gravité de 9 ou plus même si sa priorité reste basse.

| Note | Gravité | Occurrence | Détection |
|---|---|---|---|
| 1 | aucun effet visible | quasi impossible | toujours détecté tout de suite |
| 3 | une valeur de confort manque | une fois par an | détecté par une alerte |
| 5 | une donnée fausse ou en retard sans risque pour un animal | une fois par mois | visible dans les logs si on regarde |
| 7 | une alerte arrive en retard | chaque semaine | découvert par hasard |
| 9 | une alerte sur la santé d'un animal est manquée | plusieurs fois par semaine | presque jamais détecté |
| 10 | un animal est en danger sans que personne le sache | permanent | indétectable |

## Les risques

| # | Composant | Défaillance | Effet | Cause | Contrôle actuel | G | O | D | Priorité | Action |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Surveillance | personne ne voit une alerte | un animal n'est pas pris en charge la nuit | l'alerte n'arrive que sur les écrans ouverts | alerte en direct sur les écrans, Hulotte s'inquiète | 10 | 5 | 7 | **350** | prévenir l'équipe de garde par SMS ou courriel |
| 2 | Capteur | il dérive en restant vraisemblable | alerte de santé manquée ou fausse alerte | usure, étalonnage | rien tant que la valeur reste dans la plage normale | 9 | 3 | 9 | **243** | comparer les capteurs voisins et planifier l'étalonnage |
| 3 | Backend | accès non autorisé | dossier médical lu ou modifié sans droit | inscription ouverte où chacun choisit son rôle | comptes, jeton JWT en cookie, routes réservées par rôle | 7 | 4 | 8 | **224** | réserver l'inscription à la direction |
| 4 | Surveillance | une grandeur n'a pas de plage normale | aucune alerte de seuil pour elle | les plages se règlent une à une | toutes les grandeurs de démo en ont une sauf le GPS | 9 | 3 | 8 | **216** | montrer à la direction les capteurs sans plage |
| 5 | Surveillance | une alerte « à vérifier sur place » n'est jamais résolue | les mesures suspectes suivantes sont seulement journalisées | elle ne se ferme qu'à la main | l'alerte reste affichée avec son âge | 8 | 4 | 6 | **192** | relancer l'équipe au-delà d'une heure |
| 6 | Télémétrie | deux mesures du même capteur dans la même seconde | la seconde est jetée comme doublon | la clé de la table est datée à la seconde | aucun | 5 | 4 | 9 | **180** | dater à la milliseconde |
| 7 | EMQX | il redémarre avec des messages en attente | ces mesures sont perdues | les sessions sont en mémoire | redémarrage automatique, alerte « télémétrie muette » | 7 | 3 | 8 | **168** | persister les sessions sur disque |
| 8 | EMQX | un faux message est publié | fausse alerte ou alerte masquée | mots de passe de démo, MQTT sans TLS | comptes et droits par topic | 9 | 2 | 9 | **162** | mots de passe générés et TLS |
| 9 | Surveillance | un capteur muet est vu trop tard | un trou de plusieurs heures dans le suivi | fréquence attendue mal réglée | alerte « capteur muet » réglable par capteur | 7 | 3 | 7 | **147** | un message de vie pour les capteurs à événements |
| 10 | Télémétrie | elle s'arrête | plus aucune mesure ni alerte | plantage, base des mesures indisponible | voir le Bowtie | 9 | 3 | 2 | **54** | garder le dernier battement en base |

Les pertes de messages au redémarrage, l'arrêt entre l'enregistrement et la publication ou une
valeur impossible jetée ne figurent plus ici. L'architecture les a déjà traitées, voir les ADR
[0003](adr/0003-outbox-pour-publier-les-mesures.md), [0005](adr/0005-une-seule-instance-de-telemetrie.md)
et [0007](adr/0007-mesures-suspectes-plutot-que-rejetees.md).

## Bowtie quand plus aucune mesure n'est évaluée

Les capteurs envoient toujours mais rien n'arrive plus aux règles d'alerte. À gauche les causes
et ce qui les empêche, à droite ce qui limite les dégâts. La case en pointillés est une barrière
prévue mais pas développée.

```mermaid
flowchart LR
  c1["La télémétrie plante"] --> b1["Redémarrage automatique"]
  c2["La base des mesures tombe"] --> b2["Pause sans acquitter puis reprise"]
  c3["Le broker redémarre"] --> b3["Session persistante"]

  b1 & b2 & b3 --> e(("Plus aucune mesure n'est évaluée"))

  e --> r1["Alerte « télémétrie muette » en 90 s"]
  e --> r2["La chouette du bandeau s'endort sur les écrans"]
  e --> r3["Prévenir l'équipe hors des écrans"]

  r1 & r2 --> q1["Une alerte de santé arrive en retard"]
  r3 --> q2["Personne ne réagit la nuit"]

  classDef absente stroke-dasharray: 5 5
  class r3 absente
```

Sans cette barrière, la panne se voit en moins de deux minutes, mais seulement sur un écran
ouvert. C'est l'action du risque 1.
