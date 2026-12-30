variable "name" {
  description = "Nome do cluster"
  type        = string
}

variable "driver" {
  description = "Driver do Minikube"
  type        = string
}

variable "cpus" {
  description = "CPUs do nó"
  type        = number
}

variable "memory" {
  description = "Memória do nó"
  type        = string
}
