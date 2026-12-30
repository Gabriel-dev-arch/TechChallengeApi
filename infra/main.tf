# Cluster Kubernetes local
module "cluster" {
  source = "./modules/cluster"

  name   = var.cluster_name
  driver = var.cluster_driver
  cpus   = var.cluster_cpus
  memory = var.cluster_memory
}

# Namespace agrupador de recursos
resource "kubernetes_namespace_v1" "oficina" {
  metadata {
    name = var.namespace
    labels = {
      "app.kubernetes.io/part-of" = "oficina"
    }
  }
}

# Banco de dados
module "database" {
  source = "./modules/database"

  namespace = kubernetes_namespace_v1.oficina.metadata[0].name
  db_name   = var.db_name
  db_user   = var.db_user
  password  = var.db_password
  storage   = var.db_storage
}
