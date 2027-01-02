#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# Script para testar o HorizontalPodAutoscaler (HPA) da Oficina API no Kubernetes
#
# Gera carga HTTP a partir de um pod temporário dentro do cluster apontando para
# o Service ClusterIP (distribuindo tráfego entre todas as réplicas, evitando o
# gargalo de 1 único pod causado por kubectl port-forward).
# ==============================================================================

NAMESPACE="${NAMESPACE:-oficina}"
DEPLOYMENT="${DEPLOYMENT:-oficina-api}"
HPA_NAME="${HPA_NAME:-oficina-api}"
SERVICE_NAME="${SERVICE_NAME:-oficina-api}"
SERVICE_PORT="${SERVICE_PORT:-80}"
ENDPOINT="${ENDPOINT:-/actuator/prometheus}"
WORKERS="${WORKERS:-16}"
DURATION="${DURATION:-180}"
INTERVAL="${INTERVAL:-10}"
LOAD_IMAGE="${LOAD_IMAGE:-busybox:1.36}"
LOAD_POD_NAME="hpa-load-generator"
WAIT_SCALEDOWN=false

usage() {
  cat <<EOF
Uso: $(basename "$0") [opções]

Opções:
  -n, --namespace NOME     Namespace do Kubernetes (padrão: ${NAMESPACE})
  -d, --deployment NOME    Nome do Deployment (padrão: ${DEPLOYMENT})
  -a, --hpa NOME           Nome do HPA (padrão: ${HPA_NAME})
  -s, --service NOME       Nome do Service alvo (padrão: ${SERVICE_NAME})
  -e, --endpoint CAMINHO   Endpoint HTTP para carga (padrão: ${ENDPOINT})
  -w, --workers QTD        Workers concorrentes no gerador de carga (padrão: ${WORKERS})
  -t, --duration SEGUNDOS  Duração da geração de carga em segundos (padrão: ${DURATION})
  -i, --interval SEGUNDOS  Intervalo de atualização do status (padrão: ${INTERVAL})
      --wait-scaledown     Após parar a carga, acompanha o scale-down (até 5 min)
  -h, --help               Exibe esta ajuda

Exemplos:
  ./scripts/test-hpa.sh
  ./scripts/test-hpa.sh --workers 24 --duration 240 --wait-scaledown
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -n|--namespace) NAMESPACE="$2"; shift 2 ;;
    -d|--deployment) DEPLOYMENT="$2"; shift 2 ;;
    -a|--hpa) HPA_NAME="$2"; shift 2 ;;
    -s|--service) SERVICE_NAME="$2"; shift 2 ;;
    -e|--endpoint) ENDPOINT="$2"; shift 2 ;;
    -w|--workers) WORKERS="$2"; shift 2 ;;
    -t|--duration) DURATION="$2"; shift 2 ;;
    -i|--interval) INTERVAL="$2"; shift 2 ;;
    --wait-scaledown) WAIT_SCALEDOWN=true; shift ;;
    -h|--help) usage; exit 0 ;;
    *)
      echo "Opção desconhecida: $1" >&2
      usage
      exit 1
      ;;
  esac
done

cleanup() {
  echo ""
  echo "==> Removendo pod gerador de carga (${LOAD_POD_NAME})..."
  kubectl delete pod "${LOAD_POD_NAME}" -n "${NAMESPACE}" --ignore-not-found --now >/dev/null 2>&1 || true
}
trap cleanup EXIT INT TERM

if ! command -v kubectl >/dev/null 2>&1; then
  echo "ERRO: kubectl não encontrado no PATH." >&2
  exit 1
fi

echo "==> Verificando recursos no namespace '${NAMESPACE}'..."
kubectl get namespace "${NAMESPACE}" >/dev/null
kubectl get deployment "${DEPLOYMENT}" -n "${NAMESPACE}" >/dev/null
kubectl get service "${SERVICE_NAME}" -n "${NAMESPACE}" >/dev/null
kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}" >/dev/null

echo "==> Verificando Metrics Server (kubectl top pods)..."
if ! kubectl top pods -n "${NAMESPACE}" >/dev/null 2>&1; then
  echo "AVISO: 'kubectl top pods' ainda não retornou métricas."
  echo "       No Minikube, verifique se o addon está ativo: minikube -p oficina addons enable metrics-server"
fi

TARGET_URL="http://${SERVICE_NAME}.${NAMESPACE}.svc.cluster.local:${SERVICE_PORT}${ENDPOINT}"
INITIAL_REPLICAS="$(kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}" -o jsonpath='{.status.currentReplicas}')"
INITIAL_REPLICAS="${INITIAL_REPLICAS:-0}"
MAX_OBSERVED_REPLICAS="${INITIAL_REPLICAS}"

echo ""
echo "======================================================================"
echo " Teste de HPA — Oficina API"
echo "======================================================================"
echo " Namespace  : ${NAMESPACE}"
echo " Deployment : ${DEPLOYMENT}"
echo " HPA        : ${HPA_NAME}"
echo " Alvo       : ${TARGET_URL}"
echo " Workers    : ${WORKERS}"
echo " Duração    : ${DURATION}s"
echo " Réplicas   : ${INITIAL_REPLICAS} (inicial)"
echo "======================================================================"
echo ""

# Garante que não exista um pod gerador anterior
kubectl delete pod "${LOAD_POD_NAME}" -n "${NAMESPACE}" --ignore-not-found --now >/dev/null 2>&1 || true

echo "==> Iniciando pod gerador de carga (${LOAD_POD_NAME})..."
kubectl run "${LOAD_POD_NAME}" \
  -n "${NAMESPACE}" \
  --image="${LOAD_IMAGE}" \
  --restart=Never \
  --labels="app.kubernetes.io/name=${LOAD_POD_NAME},app.kubernetes.io/part-of=oficina" \
  -- /bin/sh -c "
    echo 'Iniciando ${WORKERS} workers contra ${TARGET_URL}...';
    i=1
    while [ \$i -le ${WORKERS} ]; do
      (while true; do wget -q -O /dev/null '${TARGET_URL}' || true; done) &
      i=\$((i + 1))
    done
    wait
  " >/dev/null

kubectl wait --for=condition=Ready "pod/${LOAD_POD_NAME}" -n "${NAMESPACE}" --timeout=60s >/dev/null
echo "==> Carga ativa! Monitorando HPA a cada ${INTERVAL}s por ${DURATION}s..."
echo ""

START_TS="$(date +%s)"
END_TS=$((START_TS + DURATION))

while true; do
  NOW_TS="$(date +%s)"
  ELAPSED=$((NOW_TS - START_TS))

  CURRENT_REPLICAS="$(kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}" -o jsonpath='{.status.currentReplicas}' 2>/dev/null || echo 0)"
  DESIRED_REPLICAS="$(kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}" -o jsonpath='{.status.desiredReplicas}' 2>/dev/null || echo 0)"
  CURRENT_REPLICAS="${CURRENT_REPLICAS:-0}"
  DESIRED_REPLICAS="${DESIRED_REPLICAS:-0}"

  if [[ "${CURRENT_REPLICAS}" -gt "${MAX_OBSERVED_REPLICAS}" ]]; then
    MAX_OBSERVED_REPLICAS="${CURRENT_REPLICAS}"
  fi
  if [[ "${DESIRED_REPLICAS}" -gt "${MAX_OBSERVED_REPLICAS}" ]]; then
    MAX_OBSERVED_REPLICAS="${DESIRED_REPLICAS}"
  fi

  echo "--- [${ELAPSED}s / ${DURATION}s] $(date '+%H:%M:%S') ---"
  kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}"
  kubectl top pods -n "${NAMESPACE}" -l "app.kubernetes.io/name=${DEPLOYMENT}" 2>/dev/null || echo "(aguardando métricas do metrics-server...)"
  echo ""

  if [[ "${NOW_TS}" -ge "${END_TS}" ]]; then
    break
  fi
  sleep "${INTERVAL}"
done

echo "==> Encerrando geração de carga..."
kubectl delete pod "${LOAD_POD_NAME}" -n "${NAMESPACE}" --ignore-not-found --now >/dev/null 2>&1 || true

if [[ "${WAIT_SCALEDOWN}" == "true" ]]; then
  echo ""
  echo "==> Acompanhando scale-down (janela de estabilização do HPA: 30s, limite: 300s)..."
  SD_START="$(date +%s)"
  SD_END=$((SD_START + 300))
  MIN_REPLICAS="$(kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}" -o jsonpath='{.spec.minReplicas}')"
  MIN_REPLICAS="${MIN_REPLICAS:-2}"

  while true; do
    NOW_TS="$(date +%s)"
    ELAPSED=$((NOW_TS - SD_START))
    CURRENT_REPLICAS="$(kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}" -o jsonpath='{.status.currentReplicas}' 2>/dev/null || echo 0)"
    echo "--- [scale-down ${ELAPSED}s] $(date '+%H:%M:%S') ---"
    kubectl get hpa "${HPA_NAME}" -n "${NAMESPACE}"

    if [[ "${CURRENT_REPLICAS}" -le "${MIN_REPLICAS}" ]]; then
      echo "==> Scale-down concluído: retornou para ${CURRENT_REPLICAS} réplica(s)."
      break
    fi
    if [[ "${NOW_TS}" -ge "${SD_END}" ]]; then
      echo "==> Tempo limite de acompanhamento do scale-down atingido."
      break
    fi
    sleep 15
  done
fi

echo ""
echo "======================================================================"
echo " Resumo do teste de HPA"
echo "======================================================================"
echo " Réplicas iniciais        : ${INITIAL_REPLICAS}"
echo " Máximo observado/desejado: ${MAX_OBSERVED_REPLICAS}"
echo ""
kubectl get pods -n "${NAMESPACE}" -l "app.kubernetes.io/name=${DEPLOYMENT}"
echo ""
echo "Eventos recentes do HPA:"
kubectl describe hpa "${HPA_NAME}" -n "${NAMESPACE}" | sed -n '/Events:/,$p'
echo "======================================================================"

if [[ "${MAX_OBSERVED_REPLICAS}" -gt "${INITIAL_REPLICAS}" ]]; then
  echo "RESULTADO: SUCESSO — HPA escalou de ${INITIAL_REPLICAS} para ${MAX_OBSERVED_REPLICAS} réplicas."
  exit 0
else
  echo "RESULTADO: SEM ESCALONAMENTO — réplicas permaneceram em ${INITIAL_REPLICAS}."
  echo "Dica: tente aumentar --workers (ex.: --workers 32) ou --duration (ex.: --duration 240)."
  exit 1
fi

cleanup() {
  echo ""
  echo "==> Removendo pod gerador de carga (${LOAD_POD_NAME})..."
  kubectl delete pod "${LOAD_POD_NAME}" -n "${NAMESPACE}" --ignore-not-found --now >/dev/null 2>&1 || true
}