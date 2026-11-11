<p align="center">
  <img src="docs/images/hulotte.svg" alt="Hulotte, la chouette qui veille sur le refuge" width="420">
</p>

<h1 align="center">Le refuge veille</h1>

<p align="center">
  Le suivi d'un refuge de réhabilitation animalière, des capteurs des enclos jusqu'aux écrans de l'équipe
</p>

<p align="center">
  <a href="https://github.com/RayanOutili/pns-si5-ial-sanctuaire/actions/workflows/ci.yml"><img src="https://github.com/RayanOutili/pns-si5-ial-sanctuaire/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
</p>

Un refuge recueille des animaux, souvent d'espèces menacées, le temps qu'ils se rétablissent. Notre
application suit leur santé et l'état de leurs enclos grâce à sept modèles de capteurs, laisse
l'équipe noter ce qu'elle voit et soigne, et prévient quand quelque chose ne va pas. Le soigneur, le
vétérinaire et la direction l'utilisent, chacun avec son propre espace.

Sur chaque écran, Hulotte résume l'état du refuge. Elle veille quand tout va bien, s'inquiète
quand une alerte attend quelqu'un et s'endort si les mesures n'arrivent plus.

<p align="center">
  <img src="docs/images/ecran-soigneur.png" alt="L'espace soigneur, avec les alertes, les enclos et la saisie d'une observation" width="800">
  <br>
  <sub>La journée de Camille dans l'espace soigneur</sub>
</p>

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

Sur la page de connexion, un clic sur l'un des trois comptes de démonstration ouvre son espace.

| Compte | Espace | Mot de passe |
|---|---|---|
| `camille` | soigneur | `refuge` |
| `martin` | vétérinaire | `refuge` |
| `claire` | direction | `refuge` |

Pour repartir de zéro, `docker compose down -v` efface les bases.

Pour provoquer une alerte et vérifier les choix d'architecture sur la pile lancée, voir
[Essais et API](docs/essais-et-api.md).

## Ce qui n'est pas développé ou pas comme prévu

| Partie | Ce qu'il y a à la place |
|---|---|
| Authentification | des comptes gardés par le backend, sans serveur d'identité, dont trois de démonstration. L'inscription est ouverte et chacun y choisit son rôle |
| Notifications par SMS ou courriel | les alertes n'arrivent que sur les écrans ouverts, c'est le premier risque de la [FMEA](docs/risques.md) |
| Indicateurs de la direction sur plusieurs mois | la vue direction montre l'état du jour, les séries par jour existent sur `/api/series` |
| Saisie du Registre depuis le front | enclos, animaux et capteurs se gèrent par l'API `/api/registre` |
| Position GPS et compteur de passage | le collier publie lui-même en MQTT ([ADR 0014](docs/adr/0014-position-gps-poussee-par-le-collier.md)) et une balise par animal dit s'il est dans son enclos |
| Mise à jour des écrans | en plus du flux en direct, deux écrans relisent les données toutes les 5 secondes |
| Historique des mesures | 30 jours de mesures de démonstration écrits directement en base au premier lancement |
| Capteurs réels | des simulateurs qui publient au format de chaque fabricant |
| Tests d'intégration et du front | tests unitaires et de contrats, règles ArchUnit et build du front |
| Déploiement sécurisé | pas de TLS, mots de passe de démonstration dans le dépôt |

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
