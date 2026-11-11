# Analyse des risques

## Méthode

On suit une FMEA. Pour chaque composant, on liste comment il peut défaillir, ce que ça provoque
et pourquoi ça arrive. Chaque mode de défaillance reçoit trois notes de 1 à 10.

| Note | Ce qu'elle mesure |
|---|---|
| Gravité (G) | l'effet le plus grave crédible, sans tenir compte de la fréquence |
| Occurrence (O) | la probabilité que la cause se produise |
| Détection (D) | la chance de s'en rendre compte à temps. L'échelle est inversée, 1 veut dire toujours détecté et 10 jamais |

La priorité est le produit **G × O × D**. On agit sur les priorités les plus hautes, et sur toute
gravité de 9 ou 10 même si la priorité reste basse. Pour baisser une priorité, on peut réduire la
gravité, l'occurrence ou améliorer la détection.

Les échelles sont fixées avant de noter, pour que tout le groupe note de la même façon.

| Note | Gravité | Occurrence | Détection |
|---|---|---|---|
| 1 | aucun effet visible | quasi impossible | toujours détecté tout de suite, automatiquement |
| 3 | une valeur de confort manque | rare, une fois par an | détecté par une alerte ou un contrôle de santé |
| 5 | une donnée fausse ou en retard, sans risque pour un animal | une fois par mois | visible dans les logs ou un dashboard, si on regarde |
| 7 | une alerte arrive en retard | chaque semaine | découvert par hasard |
| 9 | une alerte sur la santé d'un animal est manquée | plusieurs fois par semaine | presque jamais détecté |
| 10 | un animal est en danger sans que personne le sache | permanent | indétectable |

## Les risques retenus

On garde les risques qui changent quelque chose pour un animal ou pour l'équipe, notés avec les
échelles ci-dessus et classés par priorité. Le « contrôle actuel » ne cite que ce qui existe
vraiment dans le code. Les risques que l'architecture a déjà ramenés à une priorité basse sont
regroupés plus bas, pour montrer d'où on part.

| # | Composant | Défaillance | Effet | Cause | Contrôle actuel | G | O | D | Priorité | Action |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Surveillance | personne ne voit une alerte | un animal n'est pas pris en charge, la nuit par exemple | l'alerte n'arrive que sur les écrans ouverts | alerte enregistrée et poussée en direct aux écrans ouverts, Hulotte s'inquiète dans le bandeau | 10 | 5 | 7 | **350** | prévenir l'équipe de garde par SMS ou courriel, depuis un écouteur de `AlertRaised` qui existe déjà |
| 2 | Capteur | il dérive en restant vraisemblable | une alerte de santé manquée, ou une fausse alerte | usure, étalonnage | une valeur hors de la plage du capteur devient suspecte, une valeur hors de la plage normale ouvre une alerte. Une dérive qui reste dans la plage normale n'est pas vue | 9 | 3 | 9 | **243** | comparer les capteurs voisins, par exemple la sonde du bassin et la station climat, et planifier l'étalonnage |
| 3 | Backend | accès non autorisé ou identité inventée | dossier médical lu ou modifié par quelqu'un qui n'en a pas le droit, journal qui dit qui a été déclaré et pas qui a agi | l'inscription est ouverte et chacun y choisit son rôle, le nom qui signe une saisie vient de la requête | comptes avec mot de passe, jeton JWT dans un cookie `httpOnly`, routes réservées par rôle | 7 | 4 | 8 | **224** | inscription réservée à la direction, nom du journal pris dans le jeton |
| 4 | Surveillance | une grandeur n'a pas de plage normale | aucune alerte de seuil pour elle, sans le moindre signal | les plages se règlent une à une | toutes les grandeurs de démonstration ont une plage, sauf la position GPS. Une mesure suspecte ouvre une alerte même sans plage | 9 | 3 | 8 | **216** | montrer dans la vue direction les capteurs dont la grandeur n'a pas de plage |
| 5 | Surveillance | une alerte « à vérifier sur place » n'est jamais résolue | les mesures suspectes suivantes du même sujet et de la même grandeur sont seulement journalisées | elle ne se ferme qu'à la main, et une seule est active à la fois | l'alerte reste affichée sur les écrans, avec son âge dans la vue direction | 8 | 4 | 6 | **192** | relancer l'équipe au-delà d'une heure |
| 6 | Télémétrie | deux mesures du même capteur dans la même seconde | la seconde est prise pour un doublon et jetée | la clé de la table est l'instant, le capteur et la grandeur, et plusieurs capteurs datent à la seconde | aucun | 5 | 4 | 9 | **180** | dater à la milliseconde ou ajouter un numéro de séquence |
| 7 | EMQX | il redémarre avec des messages en attente | les mesures mises de côté pour la télémétrie ou le backend sont perdues | les sessions sont en mémoire, seuls les messages retenus sont sur disque | contrôle de santé et redémarrage automatique, alerte « télémétrie muette » si plus rien ne circule | 7 | 3 | 8 | **168** | persister les sessions d'EMQX sur disque |
| 8 | EMQX | un faux message est publié sur le broker | fausse alerte, ou alerte masquée par une fausse mesure normale | mots de passe de démonstration dans le dépôt et port MQTT non chiffré | comptes et droits par topic, schéma vérifié par le backend ([ADR 0012](adr/0012-comptes-et-droits-sur-le-broker.md)) | 9 | 2 | 9 | **162** | mots de passe générés au déploiement, TLS sur le port MQTT |
| 9 | Surveillance | un capteur muet est vu trop tard | un trou dans le suivi pendant des heures | un capteur à événements comme la porte n'a pas de fréquence naturelle (un jour, donc muet après trois jours), ou une fréquence attendue mal réglée | fréquence attendue réglable par capteur, alerte « capteur muet » | 7 | 3 | 7 | **147** | un message de vie périodique pour les capteurs à événements, et la fréquence reprise de la fiche du fabricant |
| 10 | Soins quotidiens | une observation signalée n'arrive pas dans le dossier médical | le vétérinaire ne la voit pas, le soigneur la croit transmise | événement interne sans outbox, abandon après trois essais | une erreur dans les logs, l'observation reste signalée côté soins | 7 | 2 | 8 | **112** | rejouer au démarrage les observations signalées absentes du dossier |
| 11 | Télémétrie | le relais de l'outbox ne publie plus | les mesures sont en base mais aucune alerte ne s'ouvre, alors que la télémétrie paraît vivante | broker indisponible pour la publication, droit retiré | le relais réessaie chaque seconde, les capteurs finissent par être déclarés muets | 8 | 2 | 6 | **96** | un battement qui dépend aussi de l'âge du plus ancien message de l'outbox |
| 12 | Hébergement | la machine tombe | tout s'arrête | une seule machine | aucun, les données sont dans des volumes Docker de cette machine | 10 | 2 | 3 | **60** | sauvegardes des deux bases, puis une seconde machine |
| 13 | Télémétrie | elle s'arrête | plus aucune mesure ni alerte | plantage, mise à jour, base des mesures indisponible | voir le Bowtie plus bas | 9 | 3 | 2 | **54** | garder le dernier battement en base |

La priorité la plus haute est celle d'une partie non développée, les notifications hors des
écrans (voir le README). L'accès non autorisé a baissé depuis l'arrivée des comptes, mais reste
haut tant que l'inscription est ouverte. Les risques de gravité 9 ou 10 (2, 4, 8, 12, 13) ont tous
une action, même quand leur priorité reste basse.

## Les risques que l'architecture a déjà fait baisser

Ces défaillances étaient dans la première version de l'analyse. Une décision ou un mécanisme les a
ramenées à une priorité basse, et un test ou un essai du README le vérifie.

| Défaillance de départ | Ce qui la traite |
|---|---|
| messages perdus pendant un redémarrage de la télémétrie | session persistante d'un jour, accusé après l'enregistrement, une seule instance ([ADR 0005](adr/0005-une-seule-instance-de-telemetrie.md)) |
| arrêt entre l'enregistrement et la publication d'une mesure | outbox ([ADR 0003](adr/0003-outbox-pour-publier-les-mesures.md)) |
| mesures reçues avant les associations au démarrage | annuaire chargé par une connexion à part avant celle des capteurs |
| base des mesures indisponible | pause sans acquitter, reprise quand la base répond, plus de battement pendant la pause |
| valeur impossible jetée alors que c'est peut-être une urgence | mesure suspecte et alerte « à vérifier sur place » ([ADR 0007](adr/0007-mesures-suspectes-plutot-que-rejetees.md)) |
| valeur qui oscille autour d'un seuil et alertes en rafale | tolérance de retour et durée minimale par plage |
| porte restée ouverte sans nouvelle mesure | le dépassement garde sa valeur et une tâche planifiée ouvre l'alerte au bout de la durée minimale |
| association détournée ou faux message sur les topics des services | comptes et droits par topic ([ADR 0012](adr/0012-comptes-et-droits-sur-le-broker.md)) |
| écran qui garde des alertes périmées | flux en direct rouvert seul par le navigateur, relecture toutes les 30 secondes côté soigneur |
| historique illisible quand la télémétrie ne répond pas | le backend répond 503 et l'écran affiche « pas de mesure » |

## Bowtie quand plus aucune mesure n'est évaluée

C'est l'événement le plus grave du système. Les capteurs continuent d'envoyer, mais plus rien
n'arrive jusqu'aux règles d'alerte. À gauche, ses causes et les barrières qui l'empêchent. À
droite, ses conséquences et les barrières qui les limitent une fois qu'il s'est produit. Les
barrières en pointillés n'existent pas encore.

```mermaid
flowchart LR
  c1["La télémétrie plante"] --> b1["Redémarrage automatique par Docker"]
  c2["La base des mesures tombe"] --> b2["Pause sans acquitter, reprise quand la base répond"]
  c3["Le broker redémarre"] --> b3["Session persistante et file de 50 000 messages"]
  c4["Le relais de l'outbox est bloqué"] --> b4["Nouvel essai chaque seconde, messages gardés en ordre"]
  c5["Le backend ou sa base s'arrête"] --> b5["Session persistante du backend, EMQX garde les mesures un jour"]

  b1 & b2 & b3 & b4 & b5 --> e(("Plus aucune mesure n'est évaluée"))

  e --> r1["Battement de cœur et alerte « télémétrie muette » en 90 s"]
  e --> r2["Alerte « capteur muet » par capteur"]
  e --> r3["Hulotte s'endort sur les écrans ouverts"]
  e --> r4["Prévenir l'équipe hors des écrans"]
  e --> r5["Battement lié à l'état du relais"]

  r1 & r3 --> q1["Une alerte de santé arrive en retard"]
  r2 --> q2["Un enclos hors normes n'est pas vu à temps"]
  r4 --> q3["Personne n'est là pour réagir, la nuit"]
  r5 --> q4["La télémétrie paraît vivante sans rien traiter"]

  classDef absente stroke-dasharray: 5 5
  class r4,r5 absente
```

Les deux barrières absentes correspondent aux actions des risques 1 et 11. Tant qu'elles
manquent, l'événement est détecté en moins de deux minutes sur un écran ouvert, mais personne
n'est prévenu s'il n'y a personne devant.
