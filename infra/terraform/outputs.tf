output "front_name" {
  description = "Nom du conteneur frontal."
  value       = module.front.container_name
}

output "front_url" {
  description = "URL locale du conteneur frontal."
  value       = module.front.url
}

output "demo_name" {
  description = "Nom du conteneur de démonstration."
  value       = module.demo.container_name
}

output "demo_url" {
  description = "URL locale du conteneur de démonstration."
  value       = module.demo.url
}
