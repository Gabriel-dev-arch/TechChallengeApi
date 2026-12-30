terraform {
  required_version = ">= 1.9"

  required_providers {
    minikube = {
      source  = "scott-the-programmer/minikube"
      version = "~> 0.8"
    }

    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 3.0"
    }

    # Utilizado para gerar a senha aleatória do banco quando houver valor definido
    random = {
      source  = "hashicorp/random"
      version = "~> 3.6"
    }
  }
}
