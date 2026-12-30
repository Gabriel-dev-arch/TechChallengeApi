# Todas as variáveis têm valor padrão mas podem ser redefinidas em terraform.tfvars ou via linha de comando

# Cluster

variable "cluster_name" {
  description = "Nome do cluster (profile do Minikube e contexto do kubectl)"
  type        = string
  default     = "oficina"
}

variable "cluster_driver" {
  description = "Driver do Minikube."
  type        = string
  default     = "docker"
}

variable "cluster_cpus" {
  description = "CPUs do cluster"
  type        = number
  default     = 4
}

variable "cluster_memory" {
  description = "Memória do cluster (precisa ser menor que a do Docker)"
  type        = string
  default     = "8192mb"
}

# Banco de dados

variable "namespace" {
  description = "Namespace do projeto (deve ser igual ao namespace dos manifestos do Kubernetes)"
  type        = string
  default     = "oficina"
}

variable "db_name" {
  description = "Nome do banco (deve ser igual ao nome do banco nos manifestos do Kubernetes)"
  type        = string
  default     = "oficina"
}

variable "db_user" {
  description = "Usuário do banco"
  type        = string
  default     = "oficina"
}

variable "db_password" {
  description = "Senha do banco (se for null, o Terraform gera uma aleatória)"
  type        = string
  default     = null
  sensitive   = true
}

variable "db_storage" {
  description = "Tamanho do volume persistente do banco"
  type        = string
  default     = "5Gi"
}
