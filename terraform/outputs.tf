# Chemin absolu du fichier de configuration généré.
output "config_file_path" {
  description = "Chemin absolu du fichier .env généré."
  value       = abspath(local_file.app_config.filename)
}
