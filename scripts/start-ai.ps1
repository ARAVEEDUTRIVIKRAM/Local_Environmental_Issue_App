$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
if (-not (Test-Path '.env.local')) {
    throw 'Run scripts/start-local.ps1 once first to create your private local environment.'
}
docker info --format '{{.ServerVersion}}'
if ($LASTEXITCODE -ne 0) { throw 'Start Docker Desktop and try again.' }

$composeArgs = @('--env-file', '.env.local', '-p', 'env-issue-upgrade', '-f', 'compose.local.yml', '-f', 'compose.ai.yml')
Write-Host 'Starting the optional local AI container...'
docker compose @composeArgs up -d ollama
if ($LASTEXITCODE -ne 0) { throw 'Ollama container could not start.' }
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    docker compose @composeArgs exec -T ollama ollama list 2>$null | Out-Null
    if ($LASTEXITCODE -eq 0) { $ready = $true; break }
    Start-Sleep -Seconds 3
}
if (-not $ready) { throw 'Ollama did not become ready. Check Docker Desktop logs.' }
foreach ($model in @('qwen2.5:1.5b', 'nomic-embed-text:v1.5')) {
    Write-Host "Downloading or verifying model: $model"
    docker compose @composeArgs exec -T ollama ollama pull $model
    if ($LASTEXITCODE -ne 0) { throw "Could not download $model. Retry when internet is available." }
}
Write-Host 'Building and starting upgraded backend. Existing DB and upload volumes are preserved.'
docker compose @composeArgs up -d --build backend
if ($LASTEXITCODE -ne 0) { throw 'Backend failed to build or start.' }
for ($i = 0; $i -lt 60; $i++) {
    try {
        $response = Invoke-RestMethod -Uri 'http://127.0.0.1:18080/actuator/health' -TimeoutSec 3
        if ($response.status -eq 'UP') {
            Write-Host 'Backend UP: http://localhost:18080/actuator/health'
            Write-Host 'AI models installed. Open the report form and verify both AI buttons.'
            exit 0
        }
    } catch { }
    Start-Sleep -Seconds 5
}
throw 'Backend did not become healthy. Inspect logs for the backend service.'
