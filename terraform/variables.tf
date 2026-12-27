# Environnement de l'application, par exemple « dev » ou « prod ».
variable "environment" {
  description = "Nom de l'environnement de l'application."
  type        = string
  default     = "dev"
}

# Port sur lequel l'application écoute.
variable "app_port" {
  description = "Port d'écoute de l'application."
  type        = number
  default     = 8080
}

# Nom du fichier de configuration généré à la racine du projet.
variable "output_file" {
  description = "Chemin du fichier .env généré, relatif à la racine du projet."
  type        = string
  default     = ".env.terraform"
}
