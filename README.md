# Restaurant project

## Demarrage local

Prerequis : Docker Desktop, Java 21 et Maven.

### Tout lancer dans Docker

Depuis la racine du projet, construisez les images et demarrez tous les services :

```powershell
docker compose up --build -d
```

Cette commande lance PostgreSQL, Eureka, `menu-service`, `order-service` et la Gateway. L'API est
accessible via `http://localhost:8085/api/v1/menu-items` et `http://localhost:8085/api/v1/orders`,
et le tableau Eureka via `http://localhost:8761`. Le port hote `8085` est utilise pour eviter le
conflit local sur le port `8080`. PostgreSQL est accessible sur `localhost:5433`.

Voir l'etat des conteneurs et leurs journaux :

```powershell
docker compose ps
docker compose logs -f gateway-service menu-service order-service discovery-service
```

Arreter les conteneurs sans supprimer les donnees PostgreSQL :

```powershell
docker compose down
```

Pour repartir de zero et supprimer aussi le volume PostgreSQL :

```powershell
docker compose down -v
```

### Lancement hors Docker

Demarrez PostgreSQL depuis la racine du projet :

```powershell
docker compose up -d postgres
```

La base `restaurant_menu` est exposee sur `localhost:5433`. Les identifiants
locaux sont `menu_user` / `menu_password` et les donnees persistent dans le
volume Docker `postgres_data`.

Ouvrez trois terminaux a la racine et lancez les services dans cet ordre :

```powershell
mvn -pl Discovery-service spring-boot:run
```

```powershell
mvn -pl menu-service spring-boot:run
```

```powershell
mvn -pl Gatway-service spring-boot:run
```

Eureka est disponible sur `http://localhost:8761`. La Gateway ecoute sur
`http://localhost:8080` et route les appels menu vers le microservice enregistre
dans Eureka :

```text
http://localhost:8080/api/v1/menu-items
```

Si le port 8080 est deja utilise, lancez la Gateway sur un autre port :

```powershell
$env:SERVER_PORT = "8085"
mvn -pl Gatway-service spring-boot:run
```

Dans ce cas, utilisez `http://localhost:8085/api/v1/menu-items`.

Le service menu ecoute directement sur `http://localhost:8082/api/v1/menu-items`.
Les ports et l'URL Eureka peuvent etre ajustes avec `SERVER_PORT` et
`EUREKA_SERVER_URL`. Les parametres PostgreSQL peuvent etre ajustes avec
`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` et `DB_PASSWORD`.

Pour arreter PostgreSQL sans effacer ses donnees :

```powershell
docker compose stop postgres
```

Pour supprimer aussi le volume de donnees :

```powershell
docker compose down -v
```

## order-service

Microservice de gestion des commandes, base `restaurant_order` (meme conteneur
PostgreSQL, creee par `docker/postgres/01-create-order-db.sql`). Port direct :
`8083`. Via la Gateway : `http://localhost:8085/api/v1/orders` (Docker).

> Le script d'init ne s'execute que sur un volume vide : la premiere fois,
> lancer `docker compose down -v` puis `docker compose up --build -d`.

Hors Docker (apres Discovery-service et menu-service) :

```powershell
mvn -pl order-service spring-boot:run
```

| Methode | URL | Role |
|---|---|---|
| GET | `/api/v1/orders?status=PENDING` | Liste (filtre optionnel) |
| GET | `/api/v1/orders/{id}` | Detail |
| POST | `/api/v1/orders` | Creer une commande |
| PUT | `/api/v1/orders/{id}` | Modifier (seulement si `PENDING`) |
| PATCH | `/api/v1/orders/{id}/status` | Changer le statut |
| DELETE | `/api/v1/orders/{id}` | Supprimer |

Exemple de creation :

```json
{
  "customerName": "Client 1",
  "items": [
    { "menuItemId": 1, "quantity": 2 },
    { "menuItemId": 2, "quantity": 1 }
  ]
}
```

`order-service` appelle `menu-service` via OpenFeign (`GET /api/v1/menu-items/{id}`,
resolu par Eureka) pour recuperer le nom et le prix. Le prix unitaire est copie
dans la ligne de commande, le total est calcule. Plat inexistant ou indisponible :
`400`. menu-service injoignable : `503`.

Cycle de vie du statut : `PENDING -> CONFIRMED -> PREPARING -> READY -> DELIVERED`,
annulation (`CANCELLED`) possible depuis `PENDING` ou `CONFIRMED`.

## Apercu du deploiement Docker

![Conteneurs Docker Desktop - restaurant_project](screenshots/img.png)

Cette capture d'ecran montre la stack `restaurant_project` en cours d'execution dans **Docker Desktop**, regroupant les cinq conteneurs principaux de l'architecture microservices :
- **`postgres`** (`postgres:17-alpine`, port `5433:5432`) : la base de donnees PostgreSQL, qui heberge les bases `restaurant_menu` et `restaurant_order`.
- **`discovery-service`** (port `8761:8761`) : le serveur Eureka assurant l'enregistrement et la decouverte dynamique des services.
- **`menu-service`** : le microservice Spring Boot charge de la gestion des plats du menu.
- **`order-service`** : le microservice Spring Boot charge de la gestion des commandes, qui appelle `menu-service` via OpenFeign.
- **`gateway-service`** (port `8085:8080`) : l'API Gateway centralisant et routant les requetes entrantes vers les microservices concernes.

## Architecture

```mermaid
flowchart LR
    client([Client / Postman]) -->|"HTTP :8085"| gateway

    subgraph docker["docker compose"]
        gateway["gateway-service<br/>Spring Cloud Gateway<br/>:8080 (hote 8085)"]
        discovery["discovery-service<br/>Eureka<br/>:8761"]
        menu["menu-service<br/>:8082"]
        order["order-service<br/>:8083"]
        postgres[("PostgreSQL 17<br/>restaurant_menu<br/>restaurant_order<br/>:5432 (hote 5433)")]
    end

    gateway -->|"/api/v1/menu-items/**<br/>lb://menu-service"| menu
    gateway -->|"/api/v1/orders/**<br/>lb://order-service"| order
    order -->|"OpenFeign<br/>GET /api/v1/menu-items/{id}"| menu
    menu -->|JPA| postgres
    order -->|JPA| postgres

    menu -. "enregistrement" .-> discovery
    order -. "enregistrement" .-> discovery
    gateway -. "resolution des services" .-> discovery
```

| Service | Responsable | Port | Base de donnees |
|---|---|---|---|
| `discovery-service` (Eureka) | EZ-ZAHRAOUI El-Mehdi | 8761 | - |
| `gateway-service` | EZ-ZAHRAOUI El-Mehdi | 8080 (hote 8085) | - |
| `menu-service` | EZ-ZAHRAOUI El-Mehdi | 8082 | `restaurant_menu` |
| `order-service` | BOUICHNAD Hanae | 8083 | `restaurant_order` |
| `postgres` | commun | 5432 (hote 5433) | les deux bases |

## Organisation et tracabilite du projet

### Outils

| Outil | Usage |
|---|---|
| **Jira** (projet Scrum `Restaurant Microservices`, cle `RM`) | Backlog, epics, user stories, bugs, sprints |
| **Confluence** | Documentation et retrospectives de sprint |
| **Git / GitHub** | Branches par ticket, commits, Pull Requests avec revue croisee |
| **GitHub Actions** | Integration continue : build, tests, couverture, image Docker |
| **Docker / Docker Compose / Docker Hub** | Conteneurisation et deploiement de la stack |

### Chaine de tracabilite

Chaque fonctionnalite peut etre suivie du ticket Jira jusqu'a l'image Docker :

```mermaid
flowchart LR
    A["Ticket Jira<br/>RM-15"] --> B["Branche<br/>feature/RM-3-order-service"]
    B --> C["Commits<br/>RM-15: appel de menu-service<br/>via OpenFeign..."]
    C --> D["Pull Request #2<br/>revue par le binome"]
    D --> E["Merge dans main"]
    E --> F["GitHub Actions<br/>build + tests + JaCoCo"]
    F --> G["Image Docker<br/>Docker Hub"]
    G --> H["Deploiement<br/>docker compose up"]
```

Conventions utilisees :

| Element | Format | Exemple |
|---|---|---|
| Branche | `feature/RM-<n>-description` ou `bugfix/RM-<n>-description` | `bugfix/RM-24-date-modification-commande` |
| Commit | `RM-<n>: message` | `RM-18: Dockerfile de order-service` |
| Pull Request | revue et merge par l'autre membre du binome | PR #2, #3 |

### Workflow Git

```mermaid
gitGraph
    commit id: "first commit"
    commit id: "menu-service + PostgreSQL"
    commit id: "discovery + gateway"
    commit id: "Dockerfiles"
    branch branch3
    commit id: "modif readme"
    checkout main
    merge branch3 id: "PR #1"
    branch feature/RM-3-order-service
    commit id: "RM-11"
    commit id: "RM-12"
    commit id: "RM-13"
    commit id: "RM-15"
    commit id: "RM-16"
    commit id: "RM-18"
    commit id: "RM-20"
    branch bugfix/RM-24-date-modification-commande
    commit id: "RM-24"
    checkout main
    merge feature/RM-3-order-service id: "PR #2"
    merge bugfix/RM-24-date-modification-commande id: "PR #3"
    branch feat/github_action
    commit id: "workflow CI"
    commit id: "fix workflow CI"
    checkout main
    merge feat/github_action id: "PR #4"
    checkout feat/github_action
    commit id: "terraform"
    checkout main
    merge feat/github_action id: "PR #5"
```

| Pull Request | Branche | Contenu | Mergee par |
|---|---|---|---|
| #1 | `branch3` | README | BOUICHNAD Hanae |
| #2 | `feature/RM-3-order-service` | order-service complet (RM-11 a RM-20) | EZ-ZAHRAOUI El-Mehdi |
| #3 | `bugfix/RM-24-date-modification-commande` | Correction du bug RM-24 | EZ-ZAHRAOUI El-Mehdi |
| #4 | `feat/github_action` | Workflow GitHub Actions (RM-22) | BOUICHNAD Hanae |
| #5 | `feat/github_action` | Configuration Terraform | EZ-ZAHRAOUI El-Mehdi |

### Sprints Jira

| Sprint | Dates prevues | Objectif | Tickets |
|---|---|---|---|
| **RM Sprint 1 - Fondations** | 03/12/2026 - 10/12/2026 | Repo, menu-service, order-service, PostgreSQL, Dockerfiles, docker-compose | RM-6 a RM-13, RM-15 a RM-20, RM-24 |
| **RM Sprint 2 - Livraison** | 01/01/2027 - 08/01/2027 | CI GitHub Actions, Docker Hub, validation menu, documentation | RM-14, RM-21, RM-22, RM-23 (RM-25, RM-26) |

Epics : RM-1 Setup & Organisation, RM-2 Menu Service, RM-3 Order Service,
RM-4 Dockerisation & Deploiement, RM-5 Documentation.

| Ticket | Titre | Assigne |
|---|---|---|
| RM-6 | Creer le repo GitHub, la structure et les branches | El-Mehdi |
| RM-7 | Configurer Jira et Confluence et lier GitHub | Hanae |
| RM-8 | Initialiser le projet Spring Boot menu-service | El-Mehdi |
| RM-9 | Configurer PostgreSQL pour menu-service | El-Mehdi |
| RM-10 | Entite MenuItem + CRUD REST `/api/v1/menu-items` | El-Mehdi |
| RM-11 | Initialiser le projet Spring Boot order-service | Hanae |
| RM-12 | Configurer PostgreSQL (`restaurant_order`) pour order-service | Hanae |
| RM-13 | Entites CustomerOrder / OrderItem + CRUD `/api/v1/orders` | Hanae |
| RM-14 | Validation des donnees et gestion des erreurs (menu) | El-Mehdi |
| RM-15 | Appel a menu-service via OpenFeign pour recuperer le prix des plats | Hanae |
| RM-16 | Calcul du total et gestion du statut de commande | Hanae |
| RM-17 | Dockerfile menu-service | El-Mehdi |
| RM-18 | Dockerfile order-service | Hanae |
| RM-19 | `docker-compose.yml` (PostgreSQL + services + Eureka + Gateway) | El-Mehdi |
| RM-20 | Script d'init PostgreSQL (creation des 2 bases) | Hanae |
| RM-21 | Push des images sur Docker Hub + deploiement avec compose | Hanae |
| RM-22 | Pipeline CI GitHub Actions (build + tests + image) | El-Mehdi |
| RM-23 | README + schemas de tracabilite (sous-taches RM-25 Hanae, RM-26 El-Mehdi) | Les deux |
| RM-24 | Bug : date de mise a jour incorrecte d'une commande | Hanae |

### Integration continue (GitHub Actions)

Le workflow `.github/workflows/ci.yml` se declenche sur chaque push et Pull Request vers `main` :

| Job | Role |
|---|---|
| `build` | `mvn clean verify` sur Ubuntu et Windows, Java 17 et 21, rapports Surefire |
| `package` | Build, couverture JaCoCo, archive du JAR de `menu-service` |
| `deploy-recette` | Demarrage de `menu-service` avec une base PostgreSQL de recette (sur `main`) |
| `docker` | Build et push des images `restaurant-menu-service` et `restaurant-order-service` sur Docker Hub (matrix, sur `main`) |
| `release` | Release GitHub avec le JAR (sur un tag `v*`) |

### Captures Jira

**Sprint 1**

![Sprint 1 planifie dans le backlog](screenshots/jira/sprint1-backlog.png)
![Tableau au debut du sprint 1](screenshots/jira/sprint1-debut.png)
![Tableau en cours de sprint 1](screenshots/jira/sprint1-tableau.png)
![Fin du sprint 1](screenshots/jira/sprint1-fin.png)

**Sprint 2**

![Backlog du sprint 2](screenshots/jira/sprint2-backlog.png)
![Tableau au debut du sprint 2](screenshots/jira/sprint2-debut.png)
![Tableau en cours de sprint 2](screenshots/jira/sprint2-tableau.png)
![Fin du sprint 2](screenshots/jira/sprint2-fin.png)

### Documentation Confluence

La documentation du projet est dans l'espace Confluence **Restaurant Microservices** (cle `RM`) : architecture, backlog, sprints et retrospectives, tracabilite, CI/CD et guide d'installation.

**Accueil de l'espace Confluence**

![Accueil de l'espace Confluence](screenshots/confluence/01-accueil.png)

**Architecture**

![Architecture](screenshots/confluence/02-architecture.png)

**Backlog et user stories**

![Backlog et user stories](screenshots/confluence/03-backlog-user-stories.png)

**Sprints**

![Sprints](screenshots/confluence/04-sprints.png)

**Sprint 1 - Fondations**

![Sprint 1 - Fondations](screenshots/confluence/05-sprint1.png)

**Retrospective du sprint 1**

![Retrospective du sprint 1](screenshots/confluence/06-sprint1-retrospective.png)

**Sprint 2 - Livraison**

![Sprint 2 - Livraison](screenshots/confluence/07-sprint2.png)

**Retrospective du sprint 2**

![Retrospective du sprint 2](screenshots/confluence/08-sprint2-retrospective.png)

**Tracabilite et workflow Git**

![Tracabilite et workflow Git](screenshots/confluence/09-tracabilite-workflow-git.png)

**CI/CD et deploiement Docker**

![CI/CD et deploiement Docker](screenshots/confluence/10-cicd-docker.png)

**Guide d'installation**

![Guide d'installation](screenshots/confluence/11-guide-installation.png)


## Realise par :
EZ-ZAHRAOUI El-Mehdi
BOUICHNAD Hanae

## groupe :
5 DDSI G:2