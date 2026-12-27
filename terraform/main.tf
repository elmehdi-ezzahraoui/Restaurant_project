terraform {
  required_providers {
    local = {
      source  = "hashicorp/local"
      version = "~> 2.4"
    }
  }
}

provider "local" {}

# Génère à la racine du projet un fichier contenant la configuration de l'application.
resource "local_file" "app_config" {
  filename = "${path.module}/../${var.output_file}"
  content  = <<-EOT
    APP_ENV=${var.environment}
    APP_PORT=${var.app_port}
  EOT
}
