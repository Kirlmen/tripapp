# SSH Tunnel Starter Script for TripApp Backend
# Opens a tunnel from localhost:5433 to PostgreSQL on a remote host, so the
# `dev` profile can reach a database that is not exposed to the public internet.
#
# Configure the target through environment variables (or edit the defaults):
#   TRIPAPP_SSH_HOST  - hostname or IP of the database server
#   TRIPAPP_SSH_USER  - SSH user on that server
#   TRIPAPP_SSH_KEY   - path to the private key used for the connection

param(
    [string]$SshHost = $env:TRIPAPP_SSH_HOST,
    [string]$SshUser = $env:TRIPAPP_SSH_USER,
    [string]$KeyPath = $env:TRIPAPP_SSH_KEY
)

Write-Host "=== TripApp SSH Tunnel Starter ===" -ForegroundColor Cyan
Write-Host ""

if (-not $SshHost -or -not $SshUser) {
    Write-Host "ERROR: set TRIPAPP_SSH_HOST and TRIPAPP_SSH_USER first." -ForegroundColor Red
    Write-Host "Example: `$env:TRIPAPP_SSH_HOST='db.example.com'; `$env:TRIPAPP_SSH_USER='devops'" -ForegroundColor Yellow
    exit 1
}

if (-not $KeyPath) {
    $KeyPath = Join-Path $HOME ".ssh/id_ed25519_tripapp"
}

if (-not (Test-Path $KeyPath)) {
    Write-Host "ERROR: SSH key not found at $KeyPath" -ForegroundColor Red
    Write-Host "Set TRIPAPP_SSH_KEY to the correct path." -ForegroundColor Red
    exit 1
}

Write-Host "This will start an SSH tunnel from localhost:5433 to the remote database" -ForegroundColor Yellow
Write-Host "Keep this window OPEN while running the application" -ForegroundColor Yellow
Write-Host ""
Write-Host "Connecting to $SshUser@$SshHost..." -ForegroundColor Green
Write-Host "Using key: $KeyPath" -ForegroundColor Cyan
Write-Host ""

# Local port 5433 avoids a conflict with a PostgreSQL already on 5432
ssh -i $KeyPath -L 5433:localhost:5432 -N "$SshUser@$SshHost"

Write-Host ""
Write-Host "SSH tunnel closed." -ForegroundColor Red
