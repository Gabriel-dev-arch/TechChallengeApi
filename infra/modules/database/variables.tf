variable "namespace" {
  description = "Namespace onde o banco é criado"
  type        = string
}

variable "db_name" {
  description = "Nome do banco"
  type        = string
}

variable "db_user" {
  description = "Usuário do banco"
  type        = string
}

variable "password" {
  description = "Senha do banco, valor nulo gera uma aleatória"
  type        = string
  default     = null
  sensitive   = true
}

variable "storage" {
  description = "Tamanho do volume persistente"
  type        = string
}
