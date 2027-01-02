output "host" {
  description = "Endereço do banco no cluster"
  value       = "${kubernetes_service_v1.postgres.metadata[0].name}.${var.namespace}.svc.cluster.local:5432"
}

output "secret_name" {
  description = "Secret com as credenciais do banco"
  value       = kubernetes_secret_v1.postgres.metadata[0].name
}

output "password" {
  description = "Senha do banco"
  value       = local.password
  sensitive   = true
}
