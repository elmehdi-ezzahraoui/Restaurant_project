# Démonstration Terraform locale

Cette configuration utilise le provider officiel `hashicorp/local` : aucun compte
ni accès à un cloud AWS, Azure ou GCP n'est nécessaire. Elle crée
`.env.terraform` à la racine du projet avec les variables `APP_ENV` et `APP_PORT`.
Ce fichier et les fichiers d'état Terraform sont ignorés par Git.

Depuis ce dossier (`terraform/`), exécutez :

```sh
terraform init
terraform plan
terraform apply -auto-approve
```

La valeur de sortie `config_file_path` indique le chemin du fichier généré.
Les valeurs par défaut sont `environment = "dev"` et `app_port = 8080`.
