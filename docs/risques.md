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

La liste vient de la relecture de l'architecture et du code. Les colonnes « Contrôle actuel » et
« Action prévue » reflètent ce qui est réellement dans le code : un contrôle n'y figure que s'il
existe. Les notes sont à poser ensemble avant de calculer les priorités.

### Défaillances de départ

| # | Composant | Défaillance | Effet | Cause | Contrôle actuel | Action prévue |
|---|---|---|---|---|---|---|
| 1 | Télémétrie | elle s'arrête | plus aucune mesure ni alerte | plantage, mise à jour | redémarrage automatique par Docker après un plantage. Le contrôle de santé marque le conteneur en échec mais ne le redémarre pas. EMQX garde les mesures pendant l'arrêt, jusqu'à un jour. La télémétrie publie un battement de cœur toutes les 30 secondes et le backend ouvre une alerte « télémétrie muette » après 90 secondes sans battement, qui se ferme toute seule à la reprise | prévenir quelqu'un (aujourd'hui l'alerte est seulement listée et écrite dans les logs), garder le dernier battement en base (voir #33) |
| 2 | Télémétrie | messages perdus pendant un redémarrage | trou dans les mesures, alerte manquée | session non persistante, accusé envoyé avant l'enregistrement | session persistante d'un jour, accusé envoyé après l'enregistrement, abonnement simple, file de 50 000 messages dans EMQX, tests unitaires du comportement | test d'intégration avec un vrai EMQX et un arrêt provoqué. Reste le cas où le broker redémarre aussi (voir #20) |
| 3 | Base des mesures | elle est indisponible | mesures perdues | panne, disque plein | la télémétrie n'acquitte pas, coupe sa connexion, teste la base toutes les 5 secondes et reprend quand elle répond. EMQX garde les messages en attendant. `/sante` répond 503 pendant la pause, et la télémétrie ne publie plus de battement : l'alerte « télémétrie muette » s'ouvre | sauvegardes de la base, surveillance du disque |
| 4 | Télémétrie | arrêt entre l'enregistrement et la republication | mesure en base mais jamais évaluée | deux écritures séparées | outbox : la mesure et son message sont écrits dans la même transaction, un relais publie chaque seconde et rattrape après un arrêt. Un arrêt juste avant le marquage produit un doublon que le backend absorbe | test d'intégration avec un arrêt provoqué à cet endroit, alerte sur l'âge du plus ancien message de l'outbox (voir #31) |
| 5 | EMQX | il s'arrête | plus rien ne circule | plantage, machine | contrôle de santé et redémarrage automatique par Docker. Les messages retenus sont sur disque, les sessions non (voir #20). Le silence se voit aussi par l'alerte « télémétrie muette », puisque plus aucun battement n'arrive | alerte, cluster en évolution |
| 6 | EMQX | un faux message sur `evenements/mesures` | fausse alerte ou alerte masquée | broker sans authentification | comptes obligatoires et droits par topic : seul `telemetry` publie sur `evenements/mesures` et `evenements/mesures-suspectes`. Le backend vérifie aussi chaque message contre son schéma. Limites : mots de passe de démonstration dans le dépôt (#23), MQTT non chiffré (#22) | mots de passe réels hors du dépôt, TLS |
| 7 | EMQX | une association détournée | mesures rattachées au mauvais animal | broker sans authentification | seul le compte `backend` publie sur `evenements/capteurs/+`, et la télémétrie ignore une association qui ne respecte pas le schéma. Mêmes limites que #6 | mots de passe réels hors du dépôt, TLS |
| 8 | Registre | associations non publiées | mesures rejetées comme « capteur inconnu » | EMQX absent au démarrage du backend | la publication est retentée toutes les 10 secondes jusqu'à confirmation du broker, au démarrage comme à chaque changement de capteur. Log d'avertissement à chaque échec. Les associations sont des messages retenus écrits sur disque | exposer la liste des associations en attente, que le code connaît mais que rien n'affiche |
| 9 | Télémétrie | mesures reçues avant les associations au démarrage | mesures rejetées | ordre des abonnements | l'annuaire est chargé par une connexion à part avant d'ouvrir celle des capteurs. Il est prêt après une demi-seconde sans nouvelle association, ou au bout de 5 secondes. Un message rejeté reste consultable sur `GET /rejets` | rejouer les messages rejetés pour capteur inconnu une fois l'association arrivée (voir #25) |
| 10 | Capteur | il se tait | valeurs manquantes, problème non vu | batterie, réseau | alerte « capteur muet » : chaque capteur a une fréquence attendue dans le Registre (300 secondes par défaut) et est déclaré muet après plus de trois fois cette fréquence, avec une alerte qui se ferme toute seule quand il reparle. Voir les limites en #33 à #36 | une alerte propre aux capteurs à événements comme la porte (voir #35), prévenir quelqu'un |
| 11 | Capteur | il dérive, valeur fausse mais vraisemblable | fausse alerte ou alerte manquée | usure, étalonnage | une valeur en dehors de la plage de mesure du capteur devient une mesure suspecte et ouvre une alerte « à vérifier sur place ». Une valeur dans cette plage mais hors de la plage normale du sujet ouvre une alerte de seuil. Une dérive qui reste dans la plage normale n'est pas vue | comparaison avec les capteurs voisins en évolution |
| 12 | Capteur | horloge fausse | mesure mal datée ou prise pour un doublon | horloge du capteur | une date plus de 5 min dans le futur est rejetée. La durée minimale d'une alerte se compte avec la date des mesures, donc une horloge fausse la fausse aussi | rejeter aussi une date trop ancienne |
| 13 | Surveillance | valeur qui oscille autour d'un seuil | alertes en rafale, que l'équipe finit par ignorer | aucune tolérance autour du seuil | tolérance de retour à la normale et durée minimale hors plage, réglables par plage sur `/api/surveillance/profils`. Une seule alerte active par sujet, grandeur et type. Les plages de démonstration ont une tolérance mais une durée minimale de zéro | choisir avec le vétérinaire les valeurs de chaque grandeur, et traiter #28 |
| 14 | Backend | il s'arrête | alertes évaluées en retard | plantage, mise à jour | redémarrage automatique par Docker, session persistante : EMQX garde les mesures et les mesures suspectes jusqu'à un jour. Pas de contrôle de santé Docker sur le backend, seulement `/api/sante` | contrôle de santé Docker, alerte |
| 15 | Base du backend | elle est indisponible | alertes, formulaires et vues indisponibles | panne | contrôle de santé de la base et redémarrage automatique. Le backend attend sa base au démarrage | sauvegardes, réplica en évolution, test du comportement du backend quand la base tombe (voir #27) |
| 16 | Notifications | personne ne voit l'alerte | animal pas pris en charge | personne de connecté, la nuit | l'alerte est enregistrée et consultable sur `GET /api/alertes`. Rien ne prévient quelqu'un : l'alerte est seulement écrite dans les logs du backend | notifications en direct, relance par SMS en évolution |
| 17 | Authentification | accès non autorisé | dossier médical lu ou modifié | compte volé, droits trop larges | aucun : l'API du backend n'a pas d'authentification, dossier médical compris (lecture, consultations, traitements). Les noms de la personne qui prend en charge une alerte, qui écrit une observation ou qui modifie le dossier sont des textes libres non vérifiés : le journal du dossier dit qui a été déclaré, pas qui a agi | jetons et rôles, et prendre l'identité dans le jeton pour le journal |
| 18 | Hébergement | la machine tombe | tout s'arrête | une seule machine | aucun : les données sont dans des volumes Docker de cette machine | sauvegardes, plusieurs machines en évolution |

### Défaillances ajoutées en relisant le code

| # | Composant | Défaillance | Effet | Cause | Contrôle actuel | Action prévue |
|---|---|---|---|---|---|---|
| 19 | Télémétrie | deux mesures du même capteur dans la même seconde | la seconde est prise pour un doublon et jetée. Le log annonce pourtant une mesure enregistrée | la clé primaire est l'instant, le capteur et la grandeur, et la sonde comme la balance datent à la seconde | aucun | dater plus finement ou ajouter un numéro de séquence, et ne plus journaliser « enregistrée » quand la mesure existait déjà |
| 20 | EMQX | les sessions et les files d'attente sont en mémoire | si le broker redémarre, les messages mis de côté pour la télémétrie ou le backend sont perdus. Les messages retenus, eux, sont sur disque | les sessions ne sont pas persistées sur disque dans la configuration | les messages retenus sont écrits sur disque | étudier la persistance des sessions d'EMQX, ou accepter ce cas et le documenter |
| 21 | EMQX | le compte d'administration du dashboard est celui par défaut | quelqu'un qui atteint le dashboard peut changer comptes et droits | aucun mot de passe d'administration n'est défini dans la configuration | le port du dashboard n'est ouvert que sur la machine locale | changer le mot de passe au premier lancement |
| 22 | EMQX | le port MQTT est ouvert à tout le réseau sans chiffrement | les mots de passe des capteurs et des services passent en clair | pas d'écouteur TLS configuré | comptes et droits par topic | TLS sur le port MQTT |
| 23 | EMQX | les comptes de démonstration sont dans le dépôt | quiconque lit le dépôt connaît les mots de passe de `telemetry`, `backend` et des capteurs | `emqx/utilisateurs.csv` et `.env.example` | aucun | générer les mots de passe au déploiement, sans les enregistrer dans le dépôt |
| 24 | Capteur | sa publication est refusée par le broker | le capteur croit publier, rien n'arrive et personne n'est prévenu | un compte sans le droit ou un identifiant différent du compte : en QoS 0 la publication refusée est jetée sans aucune réponse, en QoS 1 le broker répond par un refus que le firmware d'un capteur peut ignorer | l'alerte « capteur muet » finit par le signaler, après plus de trois fois sa fréquence attendue (voir #10) | prévenir quelqu'un de l'alerte (voir #16) |
| 25 | Télémétrie | un message est rejeté (illisible, capteur inconnu, incohérent) | la mesure n'existe pas pour le suivi. Elle n'est jamais rejouée, même si le capteur est enregistré ensuite | le rejet est définitif | le message brut et la raison sont gardés dans `rejected_messages`, consultables sur `GET /rejets`, route interne. Aucune purge de cette table. Un capteur dont les messages sont rejetés paraît muet au backend (voir #10) | alerte quand le nombre de rejets monte, rejeu des messages de capteurs devenus connus, purge |
| 26 | Backend | un message reçu est illisible ou ne respecte pas son contrat | la mesure n'est pas évaluée, donc une alerte peut manquer | version différente entre télémétrie et backend, message publié par un autre client | le message brut et la raison sont gardés dans `monitoring.rejected_message`, avec un log. Aucune route pour les consulter, ni de purge | route de consultation, alerte quand ils s'accumulent |
| 27 | Base du backend | elle tombe pendant que le backend reçoit des mesures | des mesures peuvent ne pas être évaluées, ou leur rejet ne pas être gardé | le comportement de l'écoute MQTT quand l'enregistrement échoue n'est pas testé | session persistante côté backend | tester ce cas, puis décider de ne pas acquitter le message tant qu'il n'est pas traité |
| 28 | Surveillance | l'évaluation n'a lieu qu'à l'arrivée d'une mesure | un capteur qui se tait après une première mesure hors plage n'ouvre jamais d'alerte. Une porte, qui n'envoie qu'un message par changement d'état, ne peut pas déclencher une alerte « ouverte depuis trop longtemps » | rien ne réévalue sans nouvelle mesure | aucun contrôle de seuil. Un capteur qui se tait est repéré par l'alerte « capteur muet », mais pas une porte (voir #35) | tâche régulière qui réévalue les dépassements en cours |
| 29 | Surveillance | un sujet n'a pas de plage normale pour une grandeur | aucune alerte de seuil pour cette grandeur, sans le moindre signal | les plages se règlent une à une. Aujourd'hui seules l'eau du bassin des loutres et le poids de Nayla en ont une, et la porte n'en a aucune | une mesure suspecte ouvre quand même une alerte, avec ou sans plage | lister les capteurs dont la grandeur n'a pas de plage normale |
| 30 | Surveillance | une alerte « à vérifier sur place » n'est jamais résolue | elle reste active et les mesures suspectes suivantes du même sujet et de la même grandeur sont ignorées, avec un simple log | elle ne se ferme qu'à la main, et il n'y en a qu'une active à la fois | aucun | afficher l'âge des alertes actives et relancer |
| 31 | Télémétrie | le relais de l'outbox n'arrive plus à publier | les mesures sont en base mais le backend ne les voit pas, donc les alertes arrivent en retard | EMQX indisponible, droit de publication retiré | le relais réessaie chaque seconde et conserve les messages en ordre. Log d'avertissement. Le battement continue pendant ce temps, donc la télémétrie n'est pas dite muette (voir #40) | alerte sur l'âge du plus ancien message non publié |
| 32 | Traefik | il monte la socket Docker | si Traefik est compromis, quelqu'un peut lire la configuration de tous les conteneurs | découverte automatique des services par Docker | la socket est montée en lecture seule | proxy de socket ou configuration statique |

### Défaillances ajoutées avec les séries, le silence et la santé de l'animal

| # | Composant | Défaillance | Effet | Cause | Contrôle actuel | Action prévue |
|---|---|---|---|---|---|---|
| 33 | Surveillance | le dernier battement de la télémétrie n'est pas gardé en base | après un redémarrage du backend, le silence de la télémétrie se compte depuis le démarrage du backend. Une télémétrie déjà arrêtée n'est signalée qu'après 90 secondes de plus | le dernier battement est tenu en mémoire | l'alerte déjà ouverte est en base | garder le dernier battement en base |
| 34 | Surveillance | aucune alerte de capteur muet tant que la télémétrie est muette, et le décompte repart de zéro à la reprise | un capteur tombé pendant l'arrêt de la télémétrie n'est signalé que longtemps après la reprise | si la télémétrie est muette tous les capteurs le paraissent, la cause est déjà signalée | l'alerte « télémétrie muette » | accepter, ou comparer avec la dernière réception connue des capteurs |
| 35 | Surveillance | un capteur à événements comme la porte | une porte en panne n'est signalée qu'après trois jours, puisqu'elle n'envoie un message qu'à chaque changement d'état | pas de fréquence naturelle, la fréquence attendue du capteur de démonstration est d'un jour | fréquence attendue réglable par capteur | un message périodique propre à ces capteurs, ou un contrôle différent |
| 36 | Registre | la fréquence attendue d'un capteur est mal réglée | trop longue, un capteur muet n'est pas vu. Trop courte, fausses alertes. Un capteur installé sans fréquence prend 300 secondes, soit plus de 15 minutes avant d'être jugé muet, même s'il envoie toutes les 30 secondes | réglage à la main, valeur par défaut | réglable à l'installation et au déplacement par l'API des capteurs | reprendre la fréquence de la fiche du fabricant |
| 37 | Soins quotidiens | une observation signalée n'arrive pas dans le dossier médical | le vétérinaire ne la voit pas, alors que le soigneur la croit transmise. On ne peut pas la signaler une seconde fois, la route répond 409 | lien par événement interne sans outbox : trois essais en cas d'écriture simultanée, abandon immédiat pour toute autre erreur | une erreur dans les logs, l'observation reste enregistrée et signalée côté soins | rejouer les observations signalées absentes du dossier, ou passer par une outbox |
| 38 | Dossier médical | deux écritures en même temps dans le même dossier | la seconde est refusée avec un 409 et demande de recharger le dossier | verrou optimiste sur la version du dossier | message d'erreur lisible | informer clairement l'utilisateur dans le front |
| 39 | Télémétrie | les routes internes `/rejets` et `/series` n'ont pas d'authentification | quiconque atteint le port lit les messages rejetés et tout l'historique des mesures | routes pensées pour le backend et l'équipe | jamais exposées par Traefik, port lié à la machine locale | authentification entre services si la télémétrie est déployée ailleurs |
| 40 | Télémétrie | le battement continue alors que le traitement des mesures est bloqué | la télémétrie paraît vivante sans rien traiter, par exemple si le relais de l'outbox ne publie plus | le battement a son propre minuteur, seule la pause de la base le coupe | tous les capteurs finissent par être déclarés muets | un battement qui dépend aussi de l'état du relais |
| 41 | Télémétrie | les agrégats des séries sont lents ou en retard | courbes lentes, ou historique long à apparaître après la première migration | politique de rafraîchissement bloquée, grosse quantité de mesures avant la première passe | agrégation en temps réel, plafonds de 7 jours pour le pas brut et de 5000 points, erreur 400 explicite | surveiller l'exécution des politiques de rafraîchissement |
| 42 | Backend | la tâche de veille du silence échoue ou s'arrête | plus d'alerte de silence, et personne ne le voit | base du backend indisponible, bogue | chaque vérification est isolée, l'échec est écrit dans les logs et la passe suivante réessaie | surveiller que la veille s'exécute |

## Bowtie

Le risque le plus grave est que la télémétrie se taise sans que personne le sache. Il sera
détaillé en Bowtie, avec ses causes, ses conséquences, et les barrières de chaque côté. Le
battement de cœur et l'alerte « télémétrie muette » en sont déjà une barrière. Reste que personne
n'est prévenu de cette alerte tant que les notifications ne sont pas construites (voir #16).
