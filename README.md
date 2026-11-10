# Refuge de réhabilitation animalière

Un refuge recueille des animaux, souvent d'espèces menacées, le temps qu'ils se rétablissent. Notre
application suit leur santé et l'état de leurs enclos à partir de capteurs, laisse l'équipe noter ce
qu'elle voit et soigne, et prévient quand quelque chose ne va pas.

## Le besoin

| Persona | Ce qu'il attend de l'application |
|---|---|
| Soigneur | savoir ce qui l'attend dans ses enclos aujourd'hui, prendre en charge une alerte, noter une observation ou un repas |
| Vétérinaire | voir l'historique complet d'un animal, être prévenu quand une mesure de santé sort de la normale, noter consultations et traitements, régler les seuils |
| Direction | voir tout le refuge d'un coup d'œil : enclos, alertes, équipe, où sont les animaux, capteurs qui ne répondent plus |

En entrée, on a sept modèles de capteurs qui demandent chacun un traitement différent : sonde de
bassin, balance, porte, station climat, puce thermique, balise de présence et collier GPS. S'y
ajoutent les saisies de l'équipe. En sortie, chaque persona a son propre espace dans le front. Le
détail du besoin et son découpage DDD sont dans [les domaines](docs/domaines.md).

## Lancer le projet

Il ne faut que Docker. Les ports 80, 1883, 3000, 5432, 5433 et 18083 doivent être libres.

```bash
docker compose up --build
```

Le premier lancement prend quelques minutes. Une fois le backend démarré, le service `simulateurs`
fait vivre tous les capteurs du bassin des loutres et les écrans se remplissent seuls.

| Quoi | Où |
|---|---|
| Le front | http://localhost, qui ouvre l'écran de connexion |
| L'API du backend | http://localhost/api, par exemple http://localhost/api/alertes |
| La télémétrie, pour l'équipe | http://localhost:3000/sante et http://localhost:3000/rejets |
| Le dashboard d'EMQX | http://localhost:18083, avec admin et public |

Pour repartir de zéro, `docker compose down -v` efface les bases. Elles sont recréées avec les
données de démonstration au lancement suivant.

## Se connecter

Au premier lancement, il n'y a aucun compte. On en crée un par persona sur
http://localhost/register en choisissant son rôle : soigneur, vétérinaire ou direction. Chaque
compte ouvre l'espace de son rôle. Un compte soigneur nommé `camille` reprend la soigneuse du
registre de démonstration. La direction peut changer le rôle d'un compte depuis « Gérer les
comptes et les rôles ».

En ligne de commande, l'API demande aussi d'être connecté. On crée un compte direction et on garde
son cookie dans un fichier, que les commandes suivantes renvoient avec `-b direction.txt` :

```bash
curl -X POST http://localhost/api/auth/register -H 'Content-Type: application/json' -d '{"username":"direction","password":"refuge","role":"DIRECTION"}'
curl -c direction.txt -X POST http://localhost/api/auth/login -H 'Content-Type: application/json' -d '{"username":"direction","password":"refuge"}'
```

Le jeton dure 15 minutes. Une fois expiré, les routes répondent 401 et il suffit de relancer la
seconde commande.

## Vérifier les choix d'architecture

Chaque décision importante se voit sur la pile lancée.

| Choix | Ce qu'on fait | Ce qu'on doit voir |
|---|---|---|
| La télémétrie traduit le format de chaque fabricant ([ADR 0001](docs/adr/0001-telemetrie-en-service-a-part.md)) | `docker compose logs simulateurs`, puis `curl -b direction.txt "http://localhost/api/series/derniere?type=enclosure&id=bassin-loutres"` | sept formats différents en entrée, des mesures toutes au même format en sortie |
| Un capteur qui mesure deux grandeurs donne deux canaux ([ADR 0013](docs/adr/0013-capteurs-a-plusieurs-grandeurs.md)) | `curl -b direction.txt http://localhost/api/registre/capteurs` | `h5-t` et `h5-h` pour la station climat, `g8-lat` et `g8-lon` pour le collier |
| Une mesure acceptée n'est pas perdue si le backend s'arrête ([ADR 0003](docs/adr/0003-outbox-pour-publier-les-mesures.md)) | l'[essai de l'arrêt du backend](docs/essais-et-api.md#essayer-un-arrêt-du-backend) | l'alerte s'ouvre au redémarrage, datée de la pesée |
| Une valeur impossible n'est pas jetée ([ADR 0007](docs/adr/0007-mesures-suspectes-plutot-que-rejetees.md)) | `docker compose run --rm simulateurs node sonde-bassin.js --absurde` | une alerte « à vérifier sur place », et rien dans les courbes |
| Un point GPS douteux est rejeté avec sa raison | `docker compose run --rm simulateurs node collier-gps.js --sans-fix`, puis `curl "http://localhost:3000/rejets?limite=1"` | le message brut, avec « sans point fiable (2 satellites) » |
| Le silence devient une alerte ([ADR 0008](docs/adr/0008-battement-de-coeur-et-silence-par-capteur.md)) | `docker compose stop telemetry`, attendre deux minutes, puis `docker compose start telemetry` | l'alerte « télémétrie muette », et Hulotte endormie sur les trois écrans |
| Un capteur ne publie que sous son identifiant ([ADR 0012](docs/adr/0012-comptes-et-droits-sur-le-broker.md)) | `docker compose run --rm -e MQTT_USERNAME=t7 -e MQTT_PASSWORD=t7-demo simulateurs node balance.js --poids 7.4` | le broker ignore la pesée, aucune alerte |
| Les alertes arrivent en direct ([ADR 0010](docs/adr/0010-flux-sse-plutot-que-websocket.md)) | `curl -N -b direction.txt http://localhost/api/alertes/flux` dans un terminal, puis provoquer une alerte | un événement à chaque changement, et l'écran qui se met à jour sans recharger |
| Les modules restent séparés ([ADR 0009](docs/adr/0009-hexagonal-pour-le-coeur-couches-pour-le-support.md)) | `(cd backend && ./mvnw test -Dtest=ArchitectureTest)`, avec Java 21 | les règles ArchUnit au vert, elles tournent aussi dans la CI |
| Chaque persona n'accède qu'à ce qui le concerne | `curl -b direction.txt -o /dev/null -w '%{http_code}\n' http://localhost/api/registre/capteurs`, puis la même commande sur `/api/dossier-medical/animaux/nayla` | 200 pour le registre, 401 pour le dossier médical, réservé au vétérinaire |
| Le web n'a qu'une porte d'entrée | `curl http://localhost:8080/api/sante` | connexion refusée, le backend ne se joint que par Traefik |

## Provoquer une alerte

Le scénario de démonstration reste dans les plages normales. Pour voir une alerte, on lance un
simulateur à la main dans l'image des simulateurs, sans rien installer :

```bash
docker compose run --rm simulateurs node sonde-bassin.js --pic
```

| Commande, après `docker compose run --rm simulateurs` | Ce qui se passe |
|---|---|
| `node sonde-bassin.js --pic` | l'eau passe à 24,8 °C et une alerte s'ouvre, puis se referme à la mesure normale suivante |
| `node balance.js --poids 7.4` | alerte de poids pour Nayla |
| `node sonde-bassin.js --absurde` | 150 °C, mesure suspecte et alerte « à vérifier sur place », à fermer à la main |
| `node balise.js --absent` | Oscar n'est plus capté, l'alerte s'ouvre au bout de 10 minutes |
| `node puce-thermique.js --temp 40.5` | fièvre de Nayla, l'alerte s'ouvre si elle dure 5 minutes |
| `node porte.js --ouvrir` | la porte du bassin s'ouvre, l'alerte part au bout de 15 minutes |

Comme le scénario continue d'envoyer des valeurs normales, une alerte qui doit durer demande de lui
retirer le capteur, par exemple `SCENARIO_SANS=bl2 docker compose up -d simulateurs`. On remet le
scénario complet avec `docker compose up -d simulateurs`. Les autres essais, les réglages et toutes
les routes de l'API sont dans [Essais et API](docs/essais-et-api.md).

## Ce qui n'est pas développé, ou pas comme prévu

| Partie | Où on en est | Ce qu'il y a à la place |
|---|---|---|
| Authentification et rôles | plus simple que prévu | comptes et rôles gardés par le backend, avec un jeton JWT dans un cookie. L'inscription est ouverte et chacun y choisit son rôle, aucun compte n'est créé d'avance, et un soigneur qui se connecte est affecté à tous les enclos |
| Mise à jour des écrans | pas tout à fait comme prévu | en plus du flux en direct, les écrans soigneur et vétérinaire relisent alertes et mesures toutes les 5 secondes |
| Historique des mesures | complété à la main | au premier lancement, 30 jours de pesées de Nayla et de température de l'eau sont écrits directement dans la base des mesures pour que les courbes ne soient pas vides. Ils ne passent ni par la vérification ni par les alertes |
| Notifications hors des écrans, par SMS ou courriel | pas développées | les alertes arrivent en direct sur les écrans ouverts. C'est le premier risque de la [FMEA](docs/risques.md) |
| Indicateurs de la direction sur plusieurs mois | pas développés | les séries agrégées par jour existent sur `/api/series`, la vue direction montre l'état du jour |
| Saisie du Registre depuis le front | pas développée | enclos, animaux et capteurs se gèrent par l'API `/api/registre` |
| Position GPS | pas comme prévu, le collier publie lui-même en MQTT au lieu d'une interrogation de l'API du fabricant | voir l'[ADR 0014](docs/adr/0014-position-gps-poussee-par-le-collier.md). La présence dans l'enclos vient d'une balise, il n'y a pas de périmètre GPS |
| Compteur de passage d'un enclos collectif | remplacé | une balise par animal, captée par la passerelle de l'enclos |
| Capteurs réels | simulés | chaque simulateur publie au format de son fabricant, avec son propre compte et la garantie de livraison de sa donnée. Le scénario suit l'heure de la journée |
| Tests d'intégration et tests du front | pas développés | tests unitaires et de contrats, règles ArchUnit, build du front, et les essais ci-dessus |
| Déploiement sécurisé | pas développé | pas de TLS, mots de passe et secret des jetons de démonstration dans le dépôt, mais comptes et droits par topic sur le broker |

## La documentation

| Document | Ce qu'on y trouve |
|---|---|
| [Domaines](docs/domaines.md) | le besoin, les données, le vocabulaire, les domain stories, les bounded contexts, la context map et le modèle de chaque contexte |
| [Architecture](docs/architecture.md) | les vues C4, la collecte, les échanges et leurs garanties, le stockage, le traitement et les choix techniques |
| [Décisions](docs/adr/README.md) | les ADR, avec les alternatives écartées |
| [Risques](docs/risques.md) | la FMEA et un Bowtie |
| [Essais et API](docs/essais-et-api.md) | les réglages, les essais pas à pas et les routes |
| [Structure du code](docs/structure-code.md) et [CI](docs/ci-cd.md) | l'organisation du dépôt, les tests et la façon de travailler |
| [AsyncAPI](contrats/asyncapi.yaml) | les topics MQTT, leurs messages et leurs garanties |

## Tests

Hors de Docker, il faut Node 22 et Java 21.

```bash
(cd telemetrie && npm ci && npm test)
(cd backend && ./mvnw test)
(cd frontend && npm ci && npm run build)
npx -y @asyncapi/cli@6.2.0 validate contrats/asyncapi.yaml --fail-severity=warn
```

La CI lance la même chose à chaque push sur `main`.
