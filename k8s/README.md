# Deploy da Oficina API no Minikube (Docker + Kubernetes)

Guia completo, passo a passo, para subir a **Oficina API** (Spring Boot 4 / Java 21), o **PostgreSQL 17** e a stack opcional de monitoramento (**Prometheus + Grafana**) em um cluster local com **Minikube** — desde a instalação do Docker até a validação da aplicação e do HPA.

---

## Sumário

- [Estrutura dos manifestos](#estrutura-dos-manifestos)
- [1. Instalar o Docker](#1-instalar-o-docker)
- [2. Instalar o kubectl](#2-instalar-o-kubectl)
- [3. Criar o cluster e o banco com Terraform](#3-criar-o-cluster-e-o-banco-com-terraform)
- [4. Preparar a imagem Docker da aplicação](#4-preparar-a-imagem-docker-da-aplicação)
- [5. Revisar configurações e segredos](#5-revisar-configurações-e-segredos)
- [6. Subir o Minikube Dashboard](#6-subir-o-minikube-dashboard)
- [7. Fazer o deploy no Minikube](#7-fazer-o-deploy-no-minikube)
- [8. Acessar e testar a aplicação](#8-acessar-e-testar-a-aplicação)
- [9. Implantar monitoramento opcional (Prometheus + Grafana)](#9-implantar-monitoramento-opcional-prometheus--grafana)
- [10. Executar testes de carga com JMeter](#10-executar-testes-de-carga-com-jmeter)
- [11. Comandos úteis e solução de problemas](#11-comandos-úteis-e-solução-de-problemas)
- [12. Remover os recursos e encerrar o Minikube](#12-remover-os-recursos-e-encerrar-o-minikube)

---

## Estrutura dos manifestos

Todos os comandos de deploy assumem que você está na raiz do repositório (`TechChallengeApi/`):

```text
TechChallengeApi/
├── infra/                            # Terraform: cluster, namespace e PostgreSQL
├── scripts/
│   ├── oficina-load-test.jmx         # Plano de teste de carga do Apache JMeter
│   ├── test_scenarios.py             # Testes E2E e carga HTTP
│   ├── test-hpa.sh                   # Gerador de carga in-cluster para validar o HPA (Linux/macOS)
│   └── test-hpa.ps1                  # Gerador de carga in-cluster para validar o HPA (Windows/PowerShell)
├── k8s/
│   ├── kustomization.yaml            # Orquestra os manifestos e o bloco images:
│   ├── configmap.yaml                # Configurações não sensíveis (DB, Hikari, JWT TTL, JVM)
│   ├── secret.yaml                   # JWT secret e usuários (dev/local)
│   ├── app-deployment.yaml           # Deployment da API (3 réplicas, initContainer, probes)
│   ├── app-service.yaml              # Service ClusterIP (porta 80 -> 8080)
│   ├── app-hpa.yaml                  # HorizontalPodAutoscaler (2 a 10 réplicas por CPU)
│   └── monitoring/                   # Stack opcional de métricas e dashboards
│       ├── kustomization.yaml
│       ├── prometheus-configmap.yaml
│       ├── prometheus.yaml
│       └── grafana.yaml
└── oficina/
    └── Dockerfile                    # Build multi-stage (Maven + Temurin 21 JRE Alpine)
```

---

## 1. Instalar o Docker

O Minikube usará o Docker como driver para executar o nó do cluster Kubernetes localmente.

### macOS (MacPorts)

Com o [MacPorts](https://www.macports.org/install.php) instalado, você pode instalar o CLI do Docker:

```bash
sudo port selfupdate
sudo port install docker
```

*(Alternativa com interface gráfica: baixe e instale o **Docker Desktop** pelo [site oficial](https://www.docker.com/products/docker-desktop/) e aguarde o daemon iniciar.)*

### Linux (Ubuntu / Debian)

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl gnupg

# Instala o Docker Engine usando o script oficial
curl -fsSL https://get.docker.com | sh

# Permite executar docker sem sudo
sudo usermod -aG docker "$USER"
newgrp docker

# Habilita o serviço no boot
sudo systemctl enable --now docker
```

### Windows

1. Ative o **WSL 2** abrindo o PowerShell como Administrador:
   ```powershell
   wsl --install
   ```
   Reinicie o computador se solicitado.
2. Baixe e instale o **Docker Desktop** em [docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop/) com o backend **WSL 2** habilitado.
3. Abra o Docker Desktop e aguarde o daemon ficar em execução.

### Validar a instalação do Docker

```bash
docker --version
docker info
docker run --rm hello-world
```

---

## 2. Instalar o `kubectl`

O `kubectl` é a CLI usada para aplicar os manifestos e gerenciar os recursos no cluster.

### macOS (MacPorts)

```bash
# Consulte as versões disponíveis do kubectl no MacPorts
port search --name '^kubectl-'

# Instale a versão desejada (ex.: kubectl-1.32) e ative o comando kubectl
sudo port install kubectl-1.32
sudo port select --set kubectl kubectl1.32
```

### Linux

```bash
curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
sudo install -o root -g root -m 0755 kubectl /usr/local/bin/kubectl
rm -f kubectl
```

### Windows (winget)

```powershell
winget install -e --id Kubernetes.kubectl
```

### Validar a instalação

```bash
kubectl version --client
```

---

## 3. Criar o cluster e o banco com Terraform

O Terraform cria o cluster Minikube (com o addon `metrics-server` para o HPA), o namespace `oficina` e o PostgreSQL. Siga o [guia de infraestrutura](../infra/README.md), que inclui a definição da senha do banco, e volte aqui com o cluster criado.

### Instalar a CLI do Minikube (opcional)

Usada para inspecionar o cluster

- **macOS (MacPorts):**
  ```bash
  sudo port install minikube
  ```
- **Linux (x86_64):**
  ```bash
  curl -LO https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64
  sudo install minikube-linux-amd64 /usr/local/bin/minikube
  rm -f minikube-linux-amd64
  ```
- **Windows (winget):**
  ```powershell
  winget install -e --id Kubernetes.minikube
  ```

### Validar o cluster

```bash
kubectl get nodes
kubectl get pods -n kube-system
kubectl get pods -n oficina
```

O nó deve estar `Ready` e o pod `postgres-0`, `Running`.

---

## 4. Preparar a imagem Docker da aplicação

Execute os comandos a partir da raiz do repositório.

Formas de disponibilizar a imagem da API para o Minikube:

Se quiser usar essa versão diretamente, **não é necessário fazer build local** — pule para o [Passo 5](#5-revisar-configurações-e-segredos).

### Construir e publicar em um registry remoto (Docker Hub, GHCR, etc.)

1. Faça login no seu registry:
   ```bash
   docker login
   ```
2. Construa e envie a imagem (substitua `<seu-usuario>` e `<versao>`):
   ```bash
   docker build -t <seu-usuario>/oficina-api:<versao> ./oficina
   docker push <seu-usuario>/oficina-api:<versao>
   ```
---

## 5. Revisar configs e secrets

Antes de aplicar os manifestos, revise:

- **`k8s/configmap.yaml`**: host/porta do banco (`postgres:5432`), pool Hikari, expiração do JWT (`60` min) e `JAVA_TOOL_OPTIONS`
- **`k8s/secret.yaml`**: credenciais de desenvolvimento local da aplicação. As do banco ficam no `postgres-secret`, criado pelo Terraform (veja [Senha do banco](../infra/README.md#senha-do-banco)). Antes de usar em ambiente compartilhado ou produção, substitua os valores (ou utilize External Secrets / Sealed Secrets):
  - `SEGURANCA_JWT_SECRET` (**mínimo de 32 caracteres** exigido para HS256)
  - `SEGURANCA_ADMIN_PASSWORD` (padrão local: `admin123`)
  - `SEGURANCA_CLIENTE_PASSWORD` (padrão local: `cliente123`)

---

## 6. Subir o Minikube Dashboard

O Minikube inclui o **Kubernetes Dashboard**, uma interface web para inspecionar pods, deployments, services, HPAs, logs e consumo de recursos do cluster. Através do dashboard serápossível vizualizar de forma melhor o Scaling up e down dos pods so serviço de oficina.

**Em um terminal separado, inicie o dashboard**:

```bash
minikube -p oficina dashboard
```

O comando habilita o addon automaticamente (caso ainda não esteja ativo), inicia o proxy local e abre a interface no navegador padrão. Se preferir apenas exibir a URL sem abrir o navegador automaticamente:

---

## 7. Fazer o deploy no Minikube

A partir da raiz do repositório, aplique os manifestos da API via Kustomize (o banco e o namespace já foram criados no [Passo 3](#3-criar-o-cluster-e-o-banco-com-terraform)):

```bash
kubectl apply -k k8s/
```

Acompanhe a inicialização da API:

```bash
kubectl rollout status deployment/oficina-api -n oficina
```

Para acompanhar os logs da API em tempo real:

```bash
kubectl logs -n oficina -l app.kubernetes.io/name=oficina-api --tail=100 -f
```

---

## 8. Acessar e testar a aplicação

### Expor a API localmente via `port-forward` 

obs: Executar cada comando em uma aba separada no terminal.

```bash
   # Postgres -> http://localhost:5432 (usuário: oficina | senha: terraform -chdir=infra output -raw db_password)
   kubectl port-forward svc/postgres 5432:5432 -n oficina

   # Posgres -> http://localhost:8080 (usuário: admin | senha: admin123)
   kubectl port-forward svc/oficina-api 8080:80 -n oficina
```

Com o túnel ativo, a API fica disponível nos seguintes endereços:

- **Health check:** http://localhost:8080/actuator/health
- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **Métricas Prometheus:** http://localhost:8080/actuator/prometheus

Teste rápido pelo terminal:

```bash
curl -s http://localhost:8080/actuator/health
```

### Popular massa inicial de dados (opcional)

O arquivo `oficina/src/main/resources/data.sql` carrega funcionários, clientes, veículos, peças e serviços de exemplo. Execute uma única vez após o Flyway concluir a criação das tabelas:

```bash
kubectl exec -i statefulset/postgres -n oficina -- \
  psql -U oficina -d oficina < oficina/src/main/resources/data.sql
```

### Executar testes ponta a ponta (E2E)

Com o `port-forward` ativo em outro terminal (requer apenas Python 3, sem dependências externas):

### Testar o HorizontalPodAutoscaler (HPA)

Os scripts `scripts/test-hpa.sh` (Linux/macOS) e `scripts/test-hpa.ps1` (Windows/PowerShell) criam um pod temporário dentro do cluster que envia carga ao `Service` `oficina-api`, distribuindo o tráfego entre todas as réplicas e acompanhando o escalonamento:

**Linux / macOS:**

```bash
chmod +x scripts/test-hpa.sh
./scripts/test-hpa.sh --workers 24 --duration 180 --wait-scaledown
```

**Windows (PowerShell):**

```powershell
.\scripts\test-hpa.ps1 -Workers 24 -Duration 180 -WaitScaledown
```

Caso o Windows bloqueie a execução de scripts locais pela política de execução do PowerShell, rode com:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\test-hpa.ps1 -Workers 24 -Duration 180 -WaitScaledown
```

---

## 9. Implantar monitoramento opcional (Prometheus + Grafana)

1. Crie o `ConfigMap` com o dashboard pré-configurado do projeto:
   ```bash
   kubectl create configmap grafana-dashboard \
     --from-file=oficina/src/main/resources/grafana/dashboards/dashboard.json \
     -n oficina \
     --dry-run=client -o yaml | kubectl apply -f -
   ```

2. Aplique os manifestos de monitoramento:
   ```bash
   kubectl apply -k k8s/monitoring/
   kubectl rollout status deployment/prometheus -n oficina
   kubectl rollout status deployment/grafana -n oficina
   ```

3. Acesse via `port-forward`:
   ```bash
   # Prometheus -> http://localhost:9090
   kubectl port-forward svc/prometheus 9090:9090 -n oficina

   # Grafana -> http://localhost:3000 (usuário: admin | senha: admin)
   kubectl port-forward svc/grafana 3000:3000 -n oficina
   ```

---

## 10. Executar testes de carga com JMeter

O plano [scripts/oficina-load-test.jmx](../scripts/oficina-load-test.jmx) executa testes de carga automatizados nos principais serviços da API:

- **Setup (JWT):** realiza `POST /autenticacao/login` e compartilha o token entre os grupos de threads.
- **Consultas (Leitura):** `GET` em health check, clientes, veículos, serviços, peças/insumos, funcionários e ordens de serviço.
- **CRUD de Serviços (Escrita):** cria, consulta, atualiza e remove serviços dinamicamente (sem acumular dados no banco).

### Pré-requisitos

- **Apache JMeter 5.6.x** instalado com **Java 17 ou Java 21** (o JMeter 5.6.3 possui incompatibilidade conhecida com Java 25).
- O `port-forward` da API ativo em outro terminal (`kubectl port-forward svc/oficina-api 8080:80 -n oficina`).

### Executar os testes pelo terminal (modo CLI)

A partir da raiz do repositório, execute o plano gerando o arquivo `.jtl` e o relatório HTML:

```bash
jmeter -n -f -t scripts/oficina-load-test.jmx \
  -Jhost=localhost -Jport=8080 \
  -JadminUser=admin -JadminPass=admin123 \
  -Jduration=300 \
  -l ./oficina-results.jtl -e -o ./oficina-jmeter-report
```

*(Ajuste `-JadminPass` para corresponder ao valor de `SEGURANCA_ADMIN_PASSWORD` configurado em `k8s/secret.yaml`.)*

Principais parâmetros opcionais que podem ser sobrescritos via `-J`:

- `-Jduration=600`: duração total do teste em segundos (padrão: `300`).
- `-Jthreads=30` / `-JcrudThreads=30`: número de usuários virtuais (threads) para leitura e CRUD.
- `-JrampUp=30`: tempo de rampUp em segundos para subir todas as threads.
- `-JthinkTimeMs=0`: intervalo em milissegundos entre requisições.

Ao finalizar, abra o relatório HTML gerado em `./oficina-jmeter-report/index.html` no navegador.

---

## 11. Comandos úteis e solução de problemas

### Comandos operacionais

```bash
# Verificar status do HPA e consumo de CPU/memória
kubectl get hpa -n oficina
kubectl top pods -n oficina

# Verificar PersistentVolumeClaim do PostgreSQL
kubectl get pvc -n oficina

# Reiniciar os pods da API após alterar ConfigMap ou Secret
kubectl rollout restart deployment/oficina-api -n oficina

# Inspecionar eventos recentes do namespace
kubectl get events -n oficina --sort-by='.lastTimestamp'
```

### Problemas comuns

- **`ImagePullBackOff` ao usar imagem local:** certifique-se de que a imagem foi construída no Docker do Minikube (`eval "$(minikube -p oficina docker-env)"` ou `minikube -p oficina image load`) e que `imagePullPolicy` em `k8s/app-deployment.yaml` está como `IfNotPresent` ou `Never`.
- **HPA exibe `<unknown>` em `TARGETS`:** aguarde ~1 minuto após criar o cluster (o Terraform já habilita o `metrics-server`) e valide com `kubectl top pods -n oficina`.
- **`namespaces "oficina" not found` ou `secret "postgres-secret" not found`:** o `terraform apply` ainda não foi executado ou o contexto do `kubectl` está errado (Passo 3).
- **Pod `oficina-api` em `Init:0/1`:** o `initContainer` está aguardando o PostgreSQL ficar pronto. Verifique `kubectl logs statefulset/postgres -n oficina` e `kubectl describe pod -n oficina -l app.kubernetes.io/name=postgres`.
- **Pods em `Pending` por falta de CPU/memória:** aumente `cluster_cpus` e `cluster_memory` em `infra/terraform.tfvars` e recrie o cluster com `terraform destroy` e `apply` (**apaga os dados do banco**) ou reduza o número inicial de réplicas em `k8s/app-deployment.yaml`.

---

## 12. Remover os recursos e encerrar o Minikube

```bash
# Remover monitoramento (se implantado)
kubectl delete -k k8s/monitoring/

# Remover a aplicação (o banco e o namespace continuam)
kubectl delete -k k8s/
```

Para pausar o cluster (preserva estado e imagens):

```bash
minikube stop -p oficina
```

Para remover o cluster, o namespace e o banco, veja [Remover tudo](../infra/README.md#remover-tudo).
