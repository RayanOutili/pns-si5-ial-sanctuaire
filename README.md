# Refuge de réhabilitation animalière

Un refuge recueille des animaux, souvent d'espèces menacées, le temps qu'ils se rétablissent. Notre
application suit leur santé et l'état de leurs enclos grâce à sept modèles de capteurs, laisse
l'équipe noter ce qu'elle voit et soigne, et prévient quand quelque chose ne va pas. Trois personas
l'utilisent, chacun avec son espace : le soigneur, le vétérinaire et la direction.

## Lancer le projet

Il ne faut que Docker. Les ports 80, 1883, 3000, 5432, 5433 et 18083 doivent être libres.

```bash
docker compose up --build
```

Le premier lancement prend quelques minutes. Une fois le backend démarré, des simulateurs font vivre
les capteurs du bassin des loutres et les écrans se remplissent seuls.

| Quoi | Où |
|---|---|
| Le front | http://localhost |
| L'API du backend | http://localhost/api |
| La télémétrie | http://localhost:3000/sante et http://localhost:3000/rejets |
| Le dashboard d'EMQX | http://localhost:18083, avec admin et public |

Au premier lancement il n'y a aucun compte : on en crée un par persona sur
http://localhost/register, en choisissant son rôle. Pour repartir de zéro, `docker compose down -v`
efface les bases.

Pour provoquer une alerte et vérifier les choix d'architecture sur la pile lancée, voir
[Essais et API](docs/essais-et-api.md).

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
| Tests d'intégration et tests du front | pas développés | tests unitaires et de contrats, règles ArchUnit, build du front, et les [essais](docs/essais-et-api.md) |
| Déploiement sécurisé | pas développé | pas de TLS, mots de passe et secret des jetons de démonstration dans le dépôt, mais comptes et droits par topic sur le broker |

## La documentation

| Document | Ce qu'on y trouve |
|---|---|
| [Domaines](docs/domaines.md) | le besoin, les données, le vocabulaire, les domain stories, les bounded contexts, la context map et le modèle de chaque contexte |
| [Architecture](docs/architecture.md) | les vues C4, la collecte, les échanges et leurs garanties, le stockage, le traitement et les choix techniques |
| [Décisions](docs/adr/README.md) | les ADR, avec les alternatives écartées |
| [Risques](docs/risques.md) | la FMEA et un Bowtie |
| [Essais et API](docs/essais-et-api.md) | vérifier les choix d'architecture, provoquer une alerte, les réglages et les routes |
| [Structure du code](docs/structure-code.md) et [CI](docs/ci-cd.md) | l'organisation du dépôt, les tests et la façon de travailler |
| [AsyncAPI](contrats/asyncapi.yaml) | les topics MQTT, leurs messages et leurs garanties |
