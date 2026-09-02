param(
  [string]$PostgresHost = "localhost",
  # 0 = détection automatique parmi les ports PostgreSQL usuels.
  [int]$PostgresPort = 0,
  [string]$DatabaseName = "leather_factory",
  [switch]$SkipDatabaseInitialization
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root "backend"

Write-Host "=== LeatherFactory ERP - Megisserie North Africa (MNA) ===" -ForegroundColor Cyan

# PostgreSQL est un service Windows externe : le démarrer s'il est installé mais arrêté.
$postgresServices = @(Get-Service -ErrorAction SilentlyContinue | Where-Object {
  $_.Name -like "postgresql-x64-*" -or $_.DisplayName -like "PostgreSQL Server *"
})
if ($postgresServices.Count -eq 0) {
  throw "Aucun service PostgreSQL trouvé. Installez PostgreSQL avant de lancer LeatherFactory ERP."
}

$postgresService = $postgresServices | Select-Object -First 1
if ($postgresService.Status -ne "Running") {
  Write-Host "Démarrage du service PostgreSQL : $($postgresService.Name)"
  Start-Service -Name $postgresService.Name
  (Get-Service -Name $postgresService.Name).WaitForStatus('Running', '00:00:30')
}

function Test-PostgresPort([string]$TargetHost, [int]$Port) {
  for ($attempt = 0; $attempt -lt 15; $attempt++) {
    if ((Test-NetConnection -ComputerName $TargetHost -Port $Port -WarningAction SilentlyContinue).TcpTestSucceeded) {
      return $true
    }
    Start-Sleep -Seconds 1
  }
  return $false
}

if ($PostgresPort -eq 0) {
  $candidates = @(5432, 5433, 5434)
  $PostgresPort = $candidates | Where-Object {
    (Test-NetConnection -ComputerName $PostgresHost -Port $_ -WarningAction SilentlyContinue).TcpTestSucceeded
  } | Select-Object -First 1
  if (-not $PostgresPort) {
    throw "Aucun port PostgreSQL à l'écoute parmi $($candidates -join ', ') sur $PostgresHost. Relancez avec -PostgresPort <port>."
  }
  Write-Host "Port PostgreSQL détecté : $PostgresPort" -ForegroundColor DarkGray
}
elseif (-not (Test-PostgresPort $PostgresHost $PostgresPort)) {
  throw "PostgreSQL n'écoute pas sur $PostgresHost`:$PostgresPort. Vérifiez postgresql.conf ou indiquez le port réellement configuré."
}

Write-Host "PostgreSQL : $PostgresHost`:$PostgresPort"
Write-Host "Base       : $DatabaseName"

if (-not $SkipDatabaseInitialization) {
  & (Join-Path $PSScriptRoot "setup_database.ps1") `
    -PostgresHost $PostgresHost `
    -PostgresPort $PostgresPort `
    -DatabaseName $DatabaseName
  if ($LASTEXITCODE -ne 0) {
    throw "L'initialisation de PostgreSQL a échoué."
  }
}

$env:DATABASE_URL = "jdbc:postgresql://$PostgresHost`:$PostgresPort/$DatabaseName"
if (-not $env:DATABASE_USERNAME) { $env:DATABASE_USERNAME = "leather_admin" }
if (-not $env:DATABASE_PASSWORD) { $env:DATABASE_PASSWORD = "leather_admin" }

# Flyway est la seule source de vérité du schéma : il s'exécute à chaque démarrage,
# base neuve comme base existante. Une base ne doit jamais dériver du dépôt.
Remove-Item Env:SPRING_FLYWAY_ENABLED -ErrorAction SilentlyContinue

Set-Location $backend
Write-Host "Démarrage de LeatherFactory ERP..." -ForegroundColor Green
& .\mvnw.cmd spring-boot:run
exit $LASTEXITCODE
