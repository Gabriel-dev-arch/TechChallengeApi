terraform {
  required_providers {
    minikube = {
      source = "scott-the-programmer/minikube"
    }
  }
}

resource "minikube_cluster" "this" {
  cluster_name = var.name
  driver       = var.driver
  cpus         = var.cpus
  memory       = var.memory

  addons = [
    "default-storageclass",
    "metrics-server",
    "storage-provisioner",
  ]
}
