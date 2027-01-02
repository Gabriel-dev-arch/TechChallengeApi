output "name" {
  description = "Nome do cluster"
  value       = minikube_cluster.this.cluster_name
}

output "host" {
  description = "Endereço da API do Kubernetes"
  value       = minikube_cluster.this.host
}

output "client_certificate" {
  description = "Certificado do cliente"
  value       = minikube_cluster.this.client_certificate
  sensitive   = true
}

output "client_key" {
  description = "Chave privada do cliente"
  value       = minikube_cluster.this.client_key
  sensitive   = true
}

output "cluster_ca_certificate" {
  description = "Certificado do cluster"
  value       = minikube_cluster.this.cluster_ca_certificate
  sensitive   = true
}
