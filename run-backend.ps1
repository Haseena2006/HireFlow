$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$EnvFile = Join-Path $ProjectRoot '.env'

if (-not (Test-Path -LiteralPath $EnvFile)) {
    Write-Host 'ERROR: .env file not found.' -ForegroundColor Red
    Write-Host 'First run: Copy-Item .env.example .env, then edit .env with your PostgreSQL and JWT values.' -ForegroundColor Yellow
    exit 1
}

# Spring Boot does not automatically read .env. Load each entry into this PowerShell process.
Get-Content -LiteralPath $EnvFile | ForEach-Object {
    $line = $_.Trim()
    if (-not $line -or $line.StartsWith('#')) { return }
    if ($line -match '^([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
        $name = $matches[1]
        $value = $matches[2].Trim()
        if ($value.Length -ge 2) {
            if (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'"))) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }
        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}

$required = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'JWT_SECRET')
$missing = @()
foreach ($name in $required) {
    $value = [Environment]::GetEnvironmentVariable($name, 'Process')
    if ([string]::IsNullOrWhiteSpace($value) -or $value -like 'replace-with-*') { $missing += $name }
}
if ($missing.Count -gt 0) {
    Write-Host ("ERROR: Configure these values in .env: " + ($missing -join ', ')) -ForegroundColor Red
    exit 1
}
if ($env:JWT_SECRET.Length -lt 32) {
    Write-Host 'ERROR: JWT_SECRET must contain at least 32 characters.' -ForegroundColor Red
    exit 1
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host 'ERROR: Maven (mvn) was not found in PATH. Install Maven 3.9+ or configure its PATH.' -ForegroundColor Red
    exit 1
}

Write-Host 'Environment loaded from .env.' -ForegroundColor Green
Write-Host 'Starting HireFlow backend on http://localhost:8080 ...' -ForegroundColor Cyan
Set-Location (Join-Path $ProjectRoot 'backend')
mvn spring-boot:run
