# Restaurant project

## PostgreSQL local avec Docker

Prérequis : Docker Desktop, Java 21 et Maven.

Depuis la racine du projet, démarrez PostgreSQL :

```powershell
docker compose up -d postgres
```

La base `restaurant_menu` est disponible sur `localhost:5433` (port hôte 5433,
port PostgreSQL 5432 dans le conteneur). Les identifiants
de développement sont `menu_user` / `menu_password`. Les données sont conservées
dans le volume Docker `postgres_data`.

Démarrez ensuite le microservice menu depuis la racine :

```powershell
mvn -pl menu-service spring-boot:run
```

L'API écoute sur `http://localhost:8080/api/v1/menu-items`.

Pour arrêter PostgreSQL sans supprimer les données :

```powershell
docker compose stop postgres
```

Pour supprimer aussi les données locales :

```powershell
docker compose down -v
```

Les paramètres de connexion peuvent être remplacés avec `DB_HOST`, `DB_PORT`,
`DB_NAME`, `DB_USERNAME` et `DB_PASSWORD`.
