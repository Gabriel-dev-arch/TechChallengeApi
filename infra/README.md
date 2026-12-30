# Infraestrutura com Terraform

Provisiona o ambiente local da oficina: um cluster **Kubernetes (Minikube)** e o **PostgreSQL** dentro dele. A API é aplicada com `kubectl`.

```mermaid
flowchart LR
    dev([Você]) -->|1. terraform apply| tf[Terraform<br/>infra]
    dev -->|2. kubectl apply -k k8s| k8s[Manifestos YAML<br/>k8s]

    subgraph mk[Cluster Minikube 'oficina']
        subgraph ns[Namespace oficina]
            db[(PostgreSQL<br/>StatefulSet + volume)]
            sec[postgres-secret]
            api[API<br/>Deployment + Service]
            hpa[HPA<br/>2 a 10 réplicas]
        end
        ms[metrics-server]
    end

    tf ==> mk
    tf ==> ns
    tf ==> db
    tf ==> sec
    k8s --> api
    k8s --> hpa
    api -->|postgres:5432| db
    api -.lê a senha.-> sec
    hpa -.consulta CPU.-> ms
    hpa -.escala.-> api
```

## Recursos criados

| Recurso                                               | Definição                                      | Função                                   |
|-------------------------------------------------------|------------------------------------------------|------------------------------------------|
| `module.cluster.minikube_cluster.this`                | Cluster Minikube `oficina`, com 4 CPUs e 8 GB  | Orquestrar toda a aplicação              |
| Addon `metrics-server`                                | Coletor de CPU e memória                       | Métricas do HPA                          |
| Addons `storage-provisioner` e `default-storageclass` | Armazenamento                                  | Volume do banco                          |
| `kubernetes_namespace_v1.oficina`                     | Namespace `oficina`                            | Agrupar os recursos da solução           |
| `module.database.random_password.postgres`            | Senha aleatória de 24 caracteres               | Fallback se `db_password` não for definida |
| `module.database.kubernetes_secret_v1.postgres`       | Secret `postgres-secret`                       | Entregar as credenciais ao banco e à API |
| `module.database.kubernetes_service_v1.postgres`      | Service `postgres`                             | Endereço fixo do banco (`postgres:5432`) |
| `module.database.kubernetes_stateful_set_v1.postgres` | StatefulSet com PostgreSQL 17 e volume de 5 GB | Banco de dados                           |

## Arquivos

```
infra/
├── .terraform.lock.hcl       criado no init, trava as versões dos providers
├── main.tf                   junta cluster, namespace e banco
├── outputs.tf                valores exibidos ao final
├── providers.tf              como conectar no Minikube e no Kubernetes
├── terraform.tfstate         memória do Terraform, não versionado
├── terraform.tfvars          implementação dos parâmetros, não versionado
├── terraform.tfvars.example  modelo base de arquivo de parâmetros
├── variables.tf              parâmetros, todos com valor padrão
├── versions.tf               versões do Terraform e dos providers
└── modules/
    ├── cluster/              cluster Minikube
    └── database/             PostgreSQL
```

## Pré-requisitos

Docker em execução, com pelo menos 4 CPUs e mais de 8 GB de memória, [Terraform](https://developer.hashicorp.com/terraform/install) 1.9 ou superior e `kubectl`. Opcional: Minikube CLI para inspecionar o cluster.

## Parâmetros

Copie `terraform.tfvars.example` para `terraform.tfvars` (não versionado):

```bash
cp infra/terraform.tfvars.example infra/terraform.tfvars
```

### Senha do banco

Defina a senha em `infra/terraform.tfvars`, descomentando a linha `db_password`:

```hcl
db_password = "sua-senha"
```

Se ela não for definida, o Terraform gera uma senha aleatória como fallback. Para consultar a senha em uso, veja [Consulta](#consulta).

> Defina a senha **antes do primeiro `apply`**. O PostgreSQL só lê `POSTGRES_PASSWORD` ao criar o volume: depois disso, mudar o valor altera o Secret, mas não a senha do banco, e a API deixa de conectar.

## Fluxo

Todos os comandos partem da raiz do repositório.

1. Baixar os providers:

```bash
terraform -chdir=infra init
```

2. Visualizar o que será criado:

```bash
terraform -chdir=infra plan
```

3. Criar o cluster e o banco:

```bash
terraform -chdir=infra apply
```

4. Apontar `kubectl` para o cluster criado:

```bash
kubectl config use-context oficina
```

5. Subir a API ([guia do Kubernetes](../k8s/README.md), a partir do passo 4)

> O `terraform apply` precisa vir antes do `kubectl apply` porque o namespace, o banco e o `postgres-secret`, que a API usa, só existem no Terraform.

## Consulta

```bash
kubectl get pods,svc,pvc,hpa -n oficina
```

```bash
terraform -chdir=infra state list
```

Senha gerada/definida para o banco:

```bash
terraform -chdir=infra output -raw db_password
```

## Remover tudo

Apaga o cluster inteiro, **inclusive os dados do banco**:

```bash
terraform -chdir=infra destroy
```
