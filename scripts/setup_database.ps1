param(
  [string]$PostgresUser = "postgres",
  [string]$PostgresHost = "localhost",
  [int]$PostgresPort = 5432,
  [string]$DatabaseName = "leather_factory",
  [string]$ApplicationUser = "leather_admin",
  [string]$ApplicationPassword = "leather_admin"
)

# Prépare uniquement le rôle applicatif et la base vide.
# Le schéma est créé et maintenu exclusivement par Flyway au démarrage de Spring Boot.

$ErrorActionPreference = "Stop"

if (-not (Get-Command psql -ErrorAction SilentlyContinue)) {
  throw "psql est introuvable. Installez PostgreSQL et ajoutez son dossier bin au PATH."
}

$securePassword = Read-Host "Mot de passe PostgreSQL de l'utilisateur '$PostgresUser'" -AsSecureString
$secureBstr = [IntPtr]::Zero

try {
  $secureBstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
  $env:PGPASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($secureBstr)

  & psql -h $PostgresHost -p $PostgresPort -U $PostgresUser -d postgres -v ON_ERROR_STOP=1 -c "SELECT 1;" | Out-Null
  if ($LASTEXITCODE -ne 0) {
    throw "Impossible de se connecter à PostgreSQL sur $PostgresHost`:$PostgresPort avec l'utilisateur '$PostgresUser'."
  }

  $escapedPassword = $ApplicationPassword.Replace("'", "''")
  $roleExists = (& psql -h $PostgresHost -p $PostgresPort -U $PostgresUser -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname='$ApplicationUser';").Trim()
  if ($roleExists -ne "1") {
    & psql -h $PostgresHost -p $PostgresPort -U $PostgresUser -d postgres -v ON_ERROR_STOP=1 -c "CREATE ROLE $ApplicationUser LOGIN PASSWORD '$escapedPassword';"
  } else {
    & psql -h $PostgresHost -p $PostgresPort -U $PostgresUser -d postgres -v ON_ERROR_STOP=1 -c "ALTER ROLE $ApplicationUser WITH LOGIN PASSWORD '$escapedPassword';"
  }
  if ($LASTEXITCODE -ne 0) { throw "Échec de création du rôle '$ApplicationUser'." }

  $databaseExists = (& psql -h $PostgresHost -p $PostgresPort -U $PostgresUser -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='$DatabaseName';").Trim()
  if ($databaseExists -eq "1") {
    Write-Host "Base '$DatabaseName' déjà présente : Flyway appliquera les migrations manquantes."
  }
  else {
    Write-Host "Création de la base '$DatabaseName'..."
    & createdb -h $PostgresHost -p $PostgresPort -U $PostgresUser -O $ApplicationUser $DatabaseName
    if ($LASTEXITCODE -ne 0) { throw "Échec de création de la base '$DatabaseName'." }
    Write-Host "Base '$DatabaseName' créée."
  }
}
finally {
  Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
  if ($secureBstr -ne [IntPtr]::Zero) {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($secureBstr)
  }
}
