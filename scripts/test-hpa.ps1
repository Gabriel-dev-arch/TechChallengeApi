<#
.SYNOPSIS
    Script para testar o HorizontalPodAutoscaler (HPA) da Oficina API no Kubernetes (Windows / PowerShell).

.DESCRIPTION
    Gera carga HTTP a partir de um pod temporário dentro do cluster apontando para
    o Service ClusterIP (distribuindo tráfego entre todas as réplicas, evitando o
    gargalo de 1 único pod causado por kubectl port-forward).

.EXAMPLE
    .\scripts\test-hpa.ps1

.EXAMPLE
    .\scripts\test-hpa.ps1 -Workers 24 -Duration 240 -WaitScaledown
#>

param(
    [Alias("n")]
    [string]$Namespace = $(if ($env:NAMESPACE) { $env:NAMESPACE } else { "oficina" }),

    [Alias("d")]
    [string]$Deployment = $(if ($env:DEPLOYMENT) { $env:DEPLOYMENT } else { "oficina-api" }),

    [Alias("a", "Hpa")]
    [string]$HpaName = $(if ($env:HPA_NAME) { $env:HPA_NAME } else { "oficina-api" }),

    [Alias("s", "Service")]
    [string]$ServiceName = $(if ($env:SERVICE_NAME) { $env:SERVICE_NAME } else { "oficina-api" }),

    [int]$ServicePort = $(if ($env:SERVICE_PORT) { [int]$env:SERVICE_PORT } else { 80 }),

    [Alias("e")]
    [string]$Endpoint = $(if ($env:ENDPOINT) { $env:ENDPOINT } else { "/actuator/prometheus" }),

    [Alias("w")]
    [int]$Workers = $(if ($env:WORKERS) { [int]$env:WORKERS } else { 16 }),

    [Alias("t")]
    [int]$Duration = $(if ($env:DURATION) { [int]$env:DURATION } else { 180 }),

    [Alias("i")]
    [int]$Interval = $(if ($env:INTERVAL) { [int]$env:INTERVAL } else { 10 }),

    [string]$LoadImage = $(if ($env:LOAD_IMAGE) { $env:LOAD_IMAGE } else { "busybox:1.36" }),

    [switch]$WaitScaledown,

    [Alias("h")]
    [switch]$Help
)

$ErrorActionPreference = "Stop"
$LoadPodName = "hpa-load-generator"

function Show-Usage {
    $scriptName = Split-Path -Leaf $PSCommandPath
    @"
Uso: .\$scriptName [opções]

Opções:
  -Namespace, -n NOME      Namespace do Kubernetes (padrão: $Namespace)
  -Deployment, -d NOME     Nome do Deployment (padrão: $Deployment)
  -HpaName, -a NOME        Nome do HPA (padrão: $HpaName)
  -ServiceName, -s NOME    Nome do Service alvo (padrão: $ServiceName)
  -ServicePort PORTA       Porta do Service alvo (padrão: $ServicePort)
  -Endpoint, -e CAMINHO    Endpoint HTTP para carga (padrão: $Endpoint)
  -Workers, -w QTD         Workers concorrentes no gerador de carga (padrão: $Workers)
  -Duration, -t SEGUNDOS   Duração da geração de carga em segundos (padrão: $Duration)
  -Interval, -i SEGUNDOS   Intervalo de atualização do status (padrão: $Interval)
  -LoadImage IMAGEM        Imagem usada no pod gerador de carga (padrão: $LoadImage)
  -WaitScaledown           Após parar a carga, acompanha o scale-down (até 5 min)
  -Help, -h                Exibe esta ajuda

Exemplos:
  .\scripts\test-hpa.ps1
  .\scripts\test-hpa.ps1 -Workers 24 -Duration 240 -WaitScaledown
"@ | Write-Host
}

function Invoke-KubectlQuiet {
    param([string[]]$Arguments)
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        & kubectl @Arguments *> $null
        return $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Get-KubectlValue {
    param(
        [string[]]$Arguments,
        [string]$DefaultValue = "0"
    )
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $output = & kubectl @Arguments 2>$null
        if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace(($output -join ""))) {
            return $DefaultValue
        }
        return ($output -join "").Trim()
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Remove-LoadPod {
    Write-Host ""
    Write-Host "==> Removendo pod gerador de carga ($LoadPodName)..."
    [void](Invoke-KubectlQuiet -Arguments @("delete", "pod", $LoadPodName, "-n", $Namespace, "--ignore-not-found", "--now"))
}

if ($Help) {
    Show-Usage
    exit 0
}

if (-not (Get-Command kubectl -ErrorAction SilentlyContinue)) {
    Write-Error "ERRO: kubectl não encontrado no PATH."
    exit 1
}

Write-Host "==> Verificando recursos no namespace '$Namespace'..."
$checks = @(
    @("get", "namespace", $Namespace),
    @("get", "deployment", $Deployment, "-n", $Namespace),
    @("get", "service", $ServiceName, "-n", $Namespace),
    @("get", "hpa", $HpaName, "-n", $Namespace)
)
foreach ($cmd in $checks) {
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    & kubectl @cmd | Out-Null
    $code = $LASTEXITCODE
    $ErrorActionPreference = $prev
    if ($code -ne 0) {
        Write-Error "ERRO: Falha ao verificar recurso: kubectl $($cmd -join ' ')"
        exit 1
    }
}

Write-Host "==> Verificando Metrics Server (kubectl top pods)..."
if ((Invoke-KubectlQuiet -Arguments @("top", "pods", "-n", $Namespace)) -ne 0) {
    Write-Host "AVISO: 'kubectl top pods' ainda não retornou métricas."
    Write-Host "       No Minikube, verifique se o addon está ativo: minikube addons enable metrics-server"
}

$targetUrl = "http://${ServiceName}.${Namespace}.svc.cluster.local:${ServicePort}${Endpoint}"
$initialReplicas = [int](Get-KubectlValue -Arguments @("get", "hpa", $HpaName, "-n", $Namespace, "-o", "jsonpath={.status.currentReplicas}") -DefaultValue "0")
$maxObservedReplicas = $initialReplicas

Write-Host ""
Write-Host "======================================================================"
Write-Host " Teste de HPA - Oficina API"
Write-Host "======================================================================"
Write-Host " Namespace  : $Namespace"
Write-Host " Deployment : $Deployment"
Write-Host " HPA        : $HpaName"
Write-Host " Alvo       : $targetUrl"
Write-Host " Workers    : $Workers"
Write-Host " Duração    : ${Duration}s"
Write-Host " Réplicas   : $initialReplicas (inicial)"
Write-Host "======================================================================"
Write-Host ""

$exitCode = 1
$podRemoved = $false

try {
    # Garante que não exista um pod gerador anterior
    [void](Invoke-KubectlQuiet -Arguments @("delete", "pod", $LoadPodName, "-n", $Namespace, "--ignore-not-found", "--now"))

    Write-Host "==> Iniciando pod gerador de carga ($LoadPodName)..."
    $loadCmd = "echo 'Iniciando $Workers workers contra $targetUrl...'; i=1; while [ `$i -le $Workers ]; do (while true; do wget -q -O /dev/null '$targetUrl' || true; done) & i=`$((i + 1)); done; wait"

    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    & kubectl run $LoadPodName `
        -n $Namespace `
        --image=$LoadImage `
        --restart=Never `
        --labels="app.kubernetes.io/name=$LoadPodName,app.kubernetes.io/part-of=oficina" `
        -- /bin/sh -c $loadCmd | Out-Null
    $runExit = $LASTEXITCODE
    $ErrorActionPreference = $prev

    if ($runExit -ne 0) {
        throw "Falha ao iniciar o pod gerador de carga '$LoadPodName'."
    }

    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    & kubectl wait --for=condition=Ready "pod/$LoadPodName" -n $Namespace --timeout=60s | Out-Null
    $waitExit = $LASTEXITCODE
    $ErrorActionPreference = $prev

    if ($waitExit -ne 0) {
        throw "O pod gerador de carga '$LoadPodName' não ficou Ready dentro de 60s."
    }

    Write-Host "==> Carga ativa! Monitorando HPA a cada ${Interval}s por ${Duration}s..."
    Write-Host ""

    $startTime = Get-Date
    $endTime = $startTime.AddSeconds($Duration)

    while ($true) {
        $now = Get-Date
        $elapsed = [int][Math]::Floor(($now - $startTime).TotalSeconds)

        $currentReplicas = [int](Get-KubectlValue -Arguments @("get", "hpa", $HpaName, "-n", $Namespace, "-o", "jsonpath={.status.currentReplicas}") -DefaultValue "0")
        $desiredReplicas = [int](Get-KubectlValue -Arguments @("get", "hpa", $HpaName, "-n", $Namespace, "-o", "jsonpath={.status.desiredReplicas}") -DefaultValue "0")

        if ($currentReplicas -gt $maxObservedReplicas) {
            $maxObservedReplicas = $currentReplicas
        }
        if ($desiredReplicas -gt $maxObservedReplicas) {
            $maxObservedReplicas = $desiredReplicas
        }

        Write-Host ("--- [{0}s / {1}s] {2} ---" -f $elapsed, $Duration, $now.ToString("HH:mm:ss"))

        $prev = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        & kubectl get hpa $HpaName -n $Namespace
        $topOutput = & kubectl top pods -n $Namespace -l "app.kubernetes.io/name=$Deployment" 2>$null
        if ($LASTEXITCODE -eq 0) {
            $topOutput | ForEach-Object { Write-Host $_ }
        } else {
            Write-Host "(aguardando métricas do metrics-server...)"
        }
        $ErrorActionPreference = $prev
        Write-Host ""

        if ($now -ge $endTime) {
            break
        }
        Start-Sleep -Seconds $Interval
    }

    Write-Host "==> Encerrando geração de carga..."
    [void](Invoke-KubectlQuiet -Arguments @("delete", "pod", $LoadPodName, "-n", $Namespace, "--ignore-not-found", "--now"))
    $podRemoved = $true

    if ($WaitScaledown) {
        Write-Host ""
        Write-Host "==> Acompanhando scale-down (janela de estabilização do HPA: 30s, limite: 300s)..."
        $sdStart = Get-Date
        $sdEnd = $sdStart.AddSeconds(300)
        $minReplicas = [int](Get-KubectlValue -Arguments @("get", "hpa", $HpaName, "-n", $Namespace, "-o", "jsonpath={.spec.minReplicas}") -DefaultValue "2")

        while ($true) {
            $now = Get-Date
            $elapsed = [int][Math]::Floor(($now - $sdStart).TotalSeconds)
            $currentReplicas = [int](Get-KubectlValue -Arguments @("get", "hpa", $HpaName, "-n", $Namespace, "-o", "jsonpath={.status.currentReplicas}") -DefaultValue "0")

            Write-Host ("--- [scale-down {0}s] {1} ---" -f $elapsed, $now.ToString("HH:mm:ss"))
            $prev = $ErrorActionPreference
            $ErrorActionPreference = "Continue"
            & kubectl get hpa $HpaName -n $Namespace
            $ErrorActionPreference = $prev

            if ($currentReplicas -le $minReplicas) {
                Write-Host "==> Scale-down concluído: retornou para $currentReplicas réplica(s)."
                break
            }
            if ($now -ge $sdEnd) {
                Write-Host "==> Tempo limite de acompanhamento do scale-down atingido."
                break
            }
            Start-Sleep -Seconds 15
        }
    }

    Write-Host ""
    Write-Host "======================================================================"
    Write-Host " Resumo do teste de HPA"
    Write-Host "======================================================================"
    Write-Host " Réplicas iniciais        : $initialReplicas"
    Write-Host " Máximo observado/desejado: $maxObservedReplicas"
    Write-Host ""

    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    & kubectl get pods -n $Namespace -l "app.kubernetes.io/name=$Deployment"
    Write-Host ""
    Write-Host "Eventos recentes do HPA:"
    $describeLines = & kubectl describe hpa $HpaName -n $Namespace 2>$null
    $ErrorActionPreference = $prev

    $inEvents = $false
    foreach ($line in $describeLines) {
        if (-not $inEvents -and $line -match '^Events:') {
            $inEvents = $true
        }
        if ($inEvents) {
            Write-Host $line
        }
    }
    Write-Host "======================================================================"

    if ($maxObservedReplicas -gt $initialReplicas) {
        Write-Host "RESULTADO: SUCESSO - HPA escalou de $initialReplicas para $maxObservedReplicas réplicas."
        $exitCode = 0
    } else {
        Write-Host "RESULTADO: SEM ESCALONAMENTO - réplicas permaneceram em $initialReplicas."
        Write-Host "Dica: tente aumentar -Workers (ex.: -Workers 32) ou -Duration (ex.: -Duration 240)."
        $exitCode = 1
    }
} finally {
    if (-not $podRemoved) {
        Remove-LoadPod
    }
}

exit $exitCode
