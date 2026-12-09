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

![Conteneurs Docker Desktop - restaurant_project](screans/img.png)

Cette capture d'ecran montre la stack `restaurant_project` en cours d'execution dans **Docker Desktop**, regroupant les cinq conteneurs principaux de l'architecture microservices :
- **`postgres`** (`postgres:17-alpine`, port `5433:5432`) : la base de donnees PostgreSQL, qui heberge les bases `restaurant_menu` et `restaurant_order`.
- **`discovery-service`** (port `8761:8761`) : le serveur Eureka assurant l'enregistrement et la decouverte dynamique des services.
- **`menu-service`** : le microservice Spring Boot charge de la gestion des plats du menu.
- **`order-service`** : le microservice Spring Boot charge de la gestion des commandes, qui appelle `menu-service` via OpenFeign.
- **`gateway-service`** (port `8085:8080`) : l'API Gateway centralisant et routant les requetes entrantes vers les microservices concernes.

## Realise par :
EZ-ZAHRAOUI El-Mehdi
BOUICHNAD Hanae

## groupe :
5 DDSI G:2