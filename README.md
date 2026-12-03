# Restaurant project

## Demarrage local

Prerequis : Docker Desktop, Java 21 et Maven.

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


Realise par : 
EZ-ZAHRAOUI El-Mehdi
BOUICHNAD Hanae
