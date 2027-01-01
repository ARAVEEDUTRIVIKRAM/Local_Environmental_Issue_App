$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
if (-not (Test-Path '.env.local')) {
    $db = [guid]::NewGuid().ToString('N')
    $jwt = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $demo = 'Demo-' + [guid]::NewGuid().ToString('N')
    @("LOCAL_DB_PASSWORD=$db", "LOCAL_JWT_SECRET=$jwt", "LOCAL_DEMO_PASSWORD=$demo") |
        Set-Content -Path '.env.local' -Encoding ascii
    Write-Host 'Created private .env.local. Do not share or commit it.'
}
docker info --format '{{.ServerVersion}}'
if ($LASTEXITCODE -ne 0) { throw 'Start Docker Desktop and try again.' }
docker compose --env-file .env.local -p env-issue-upgrade -f compose.local.yml up -d --build
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose build/start failed. Read the error above.' }
Write-Host 'Waiting for backend health...'
for ($i = 0; $i -lt 60; $i++) {
    try {
        $response = Invoke-RestMethod -Uri 'http://127.0.0.1:18080/actuator/health' -TimeoutSec 3
        if ($response.status -eq 'UP') {
            Write-Host 'Backend UP: http://localhost:18080/actuator/health'
            Write-Host 'Local accounts: admin, official, citizen, user. Find LOCAL_DEMO_PASSWORD privately in .env.local.'
            exit 0
        }
    } catch { }
    Start-Sleep -Seconds 5
}
throw 'Backend did not become healthy. Inspect logs with docker compose --env-file .env.local -p env-issue-upgrade -f compose.local.yml logs --tail=100 backend'
