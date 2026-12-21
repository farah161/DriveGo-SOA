$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
if (!(Test-Path .env)) { Copy-Item .env.example .env }
docker compose up --build -d --wait
if ($LASTEXITCODE -ne 0) { throw "Le démarrage a échoué. Consulter docker compose logs." }
Write-Host "DriveGo: http://localhost:3000"
