# Analyse des risques

## Méthode

On suit une FMEA. Pour chaque composant, on liste comment il peut défaillir, ce que ça provoque
et pourquoi ça arrive. Chaque mode de défaillance reçoit trois notes de 1 à 10.

- **Gravité (G)** : l'effet le plus grave crédible, sans tenir compte de la fréquence.
- **Occurrence (O)** : la probabilité que la cause se produise.
- **Détection (D)** : la chance de s'en rendre compte à temps. L'échelle est inversée, 1 veut
  dire toujours détecté et 10 jamais.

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

## Modes de défaillance identifiés

La liste vient de la relecture de l'architecture et du code. Les notes sont à poser ensemble
avant de calculer les priorités.

| # | Composant | Défaillance | Effet | Cause | Contrôle actuel | Action prévue |
|---|---|---|---|---|---|---|
| 1 | Télémétrie | elle s'arrête | plus aucune mesure ni alerte | plantage, mise à jour | contrôle de santé et redémarrage par Docker | battement de cœur et alerte « télémétrie muette » |
| 2 | Télémétrie | messages perdus pendant un redémarrage | trou dans les mesures, alerte manquée | session non persistante, accusé envoyé avant l'enregistrement | aucun | session persistante, accusé après l'enregistrement |
| 3 | Base des mesures | elle est indisponible | mesures perdues | panne, disque plein | contrôle de santé | pause de la consommation, file d'attente d'EMQX dimensionnée |
| 4 | Télémétrie | arrêt entre l'enregistrement et la republication | mesure en base mais jamais évaluée | deux écritures séparées | aucun | envoi fiable par une table d'envoi (outbox) |
| 5 | EMQX | il s'arrête | plus rien ne circule | plantage, machine | contrôle de santé | alerte, cluster en évolution |
| 6 | EMQX | un faux message sur `evenements/mesures` | fausse alerte ou alerte masquée | broker sans authentification | aucun | authentification et droits par topic |
| 7 | EMQX | une association détournée | mesures rattachées au mauvais animal | broker sans authentification | aucun | authentification et droits par topic |
| 8 | Registre | associations non publiées | mesures rejetées comme « capteur inconnu » | EMQX absent au démarrage du backend | log | nouvel essai jusqu'à confirmation |
| 9 | Télémétrie | mesures reçues avant les associations au démarrage | mesures rejetées | ordre des abonnements | log | s'abonner d'abord aux associations, garder les rejets |
| 10 | Capteur | il se tait | valeurs manquantes, problème non vu | batterie, réseau | aucun | alerte « capteur muet » |
| 11 | Capteur | il dérive, valeur fausse mais vraisemblable | fausse alerte ou alerte manquée | usure, étalonnage | seules les valeurs impossibles sont rejetées | comparaison avec les capteurs voisins en évolution |
| 12 | Capteur | horloge fausse | mesure mal datée ou prise pour un doublon | horloge du capteur | une date plus de 5 min dans le futur est rejetée | rejeter aussi une date trop ancienne |
| 13 | Surveillance | valeur qui oscille autour d'un seuil | alertes en rafale, que l'équipe finit par ignorer | aucune tolérance autour du seuil | une seule alerte active à la fois | tolérance autour du seuil et durée minimale |
| 14 | Backend | il s'arrête | alertes évaluées en retard | plantage, mise à jour | session persistante, EMQX garde les mesures | contrôle de santé, alerte |
| 15 | Base du backend | elle est indisponible | alertes, formulaires et vues indisponibles | panne | contrôle de santé | sauvegardes, réplica en évolution |
| 16 | Notifications | personne ne voit l'alerte | animal pas pris en charge | personne de connecté, la nuit | aucun | relance par SMS en évolution |
| 17 | Authentification | accès non autorisé | dossier médical lu ou modifié | compte volé, droits trop larges | aucun | jetons, rôles, journal des modifications |
| 18 | Hébergement | la machine tombe | tout s'arrête | une seule machine | aucun | sauvegardes, plusieurs machines en évolution |

## Bowtie

Le risque le plus grave est que la télémétrie se taise sans que personne le sache. Il sera
détaillé en Bowtie, avec ses causes, ses conséquences, et les barrières de chaque côté.
