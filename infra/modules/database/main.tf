# PostgreSQL (dentro do cluster)

terraform {
  required_providers {
    kubernetes = {
      source = "hashicorp/kubernetes"
    }
    random = {
      source = "hashicorp/random"
    }
  }
}

locals {
  password = coalesce(var.password, random_password.postgres.result)

  selector = {
    "app.kubernetes.io/name" = "postgres"
  }

  labels = merge(local.selector, {
    "app.kubernetes.io/component" = "database"
    "app.kubernetes.io/part-of"   = "oficina"
  })
}

resource "random_password" "postgres" {
  length  = 24
  special = false
}

# Credenciais usadas pelo banco (POSTGRES) e pela API (SPRING_DATASOURCE).
resource "kubernetes_secret_v1" "postgres" {
  metadata {
    name      = "postgres-secret"
    namespace = var.namespace
    labels    = local.labels
  }

  data = {
    POSTGRES_DB                = var.db_name
    POSTGRES_USER              = var.db_user
    POSTGRES_PASSWORD          = local.password
    SPRING_DATASOURCE_USERNAME = var.db_user
    SPRING_DATASOURCE_PASSWORD = local.password
  }
}

resource "kubernetes_service_v1" "postgres" {
  metadata {
    name      = "postgres"
    namespace = var.namespace
    labels    = local.labels
  }

  spec {
    type     = "ClusterIP"
    selector = local.selector

    port {
      name        = "postgres"
      port        = 5432
      target_port = 5432
    }
  }
}

resource "kubernetes_stateful_set_v1" "postgres" {
  metadata {
    name      = "postgres"
    namespace = var.namespace
    labels    = local.labels
  }

  spec {
    service_name = kubernetes_service_v1.postgres.metadata[0].name
    replicas     = 1

    selector {
      match_labels = local.selector
    }

    template {
      metadata {
        labels = local.labels
      }

      spec {
        security_context {
          fs_group = 70 # grupo "postgres" na imagem
        }

        container {
          name              = "postgres"
          image             = "postgres:17-alpine"
          image_pull_policy = "IfNotPresent"

          port {
            name           = "postgres"
            container_port = 5432
          }

          dynamic "env" {
            for_each = toset(["POSTGRES_DB", "POSTGRES_USER", "POSTGRES_PASSWORD"])

            content {
              name = env.value
              value_from {
                secret_key_ref {
                  name = kubernetes_secret_v1.postgres.metadata[0].name
                  key  = env.value
                }
              }
            }
          }

          env {
            name  = "PGDATA"
            value = "/var/lib/postgresql/data/pgdata"
          }

          resources {
            requests = {
              cpu    = "250m"
              memory = "256Mi"
            }
            limits = {
              cpu    = "1"
              memory = "1Gi"
            }
          }

          readiness_probe {
            exec {
              command = ["sh", "-c", "pg_isready -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""]
            }
            initial_delay_seconds = 5
            period_seconds        = 10
            timeout_seconds       = 5
            failure_threshold     = 6
          }

          liveness_probe {
            exec {
              command = ["sh", "-c", "pg_isready -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""]
            }
            initial_delay_seconds = 30
            period_seconds        = 15
            timeout_seconds       = 5
            failure_threshold     = 3
          }

          volume_mount {
            name       = "postgres-data"
            mount_path = "/var/lib/postgresql/data"
          }
        }
      }
    }

    volume_claim_template {
      metadata {
        name   = "postgres-data"
        labels = local.labels
      }

      spec {
        access_modes = ["ReadWriteOnce"]

        resources {
          requests = {
            storage = var.storage
          }
        }
      }
    }
  }
}
