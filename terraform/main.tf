terraform {
  backend "local" {}
  required_version = ">= 1.5"
  required_providers {
    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 2.36"
    }
  }
}

variable "context" {
  description = "Explicit kubeconfig context for the demo cluster"
  type        = string
  nullable    = false
  validation {
    condition     = length(trimspace(var.context)) > 0
    error_message = "Choose a kubeconfig context."
  }
}

variable "kubeconfig" {
  type    = string
  default = "~/.kube/config"
}

variable "image" {
  type    = string
  default = "smartcampus:1.0"
}

provider "kubernetes" {
  config_path    = pathexpand(var.kubeconfig)
  config_context = var.context
}

locals {
  documents = split("\n---\n", replace(file("${path.module}/../k8s/smartcampus.yaml"), "\r\n", "\n"))
  resources = { for doc in local.documents :
    "${yamldecode(doc).kind}/${yamldecode(doc).metadata.name}" => yamldecode(replace(doc, "smartcampus:1.0", var.image))
  }
}

resource "kubernetes_config_map_v1" "seed" {
  metadata {
    name      = "smartcampus-init"
    namespace = "smartcampus"
  }
  data = {
    "init.sql"  = file("${path.module}/../docker/init.sql")
    "rooms.sql" = file("${path.module}/../docker/rooms.sql")
  }
}

resource "kubernetes_manifest" "campus" {
  for_each   = local.resources
  manifest   = each.value
  depends_on = [kubernetes_config_map_v1.seed]
}

output "preview" {
  value = "kubectl --context ${var.context} -n smartcampus port-forward svc/smartcampus-api 8080:80"
}
