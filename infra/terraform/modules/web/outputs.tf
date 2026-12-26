output "container_name" {
  description = "Nom du conteneur Nginx."
  value       = docker_container.web.name
}

output "url" {
  description = "URL HTTP publiée sur la machine Docker."
  value       = "http://${one(docker_container.web.ports).ip}:${one(docker_container.web.ports).external}"
}
