output "cluster_name" {
  description = "Nome do cluster e do contexto do kubectl"
  value       = module.cluster.name
}

output "namespace" {
  description = "Namespace do projeto"
  value       = kubernetes_namespace_v1.oficina.metadata[0].name
}

output "db_host" {
  description = "Endereço do banco dentro do cluster"
  value       = module.database.host
}

output "db_secret_name" {
  description = "Secret com as credenciais do banco, lido pela API"
  value       = module.database.secret_name
}

output "db_password" {
  description = "Senha do banco (terraform output -raw db_password)"
  value       = module.database.password
  sensitive   = true
}
