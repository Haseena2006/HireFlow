
$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$EnvFile = Join-Path $ProjectRoot '.env'
$BackendDir = Join-Path $ProjectRoot 'backend'

if (-not (Test-Path -LiteralPath $EnvFile)) {
    Write-Host 'ERROR: .env file not found.' -ForegroundColor Red
    Write-Host 'Run: Copy-Item .env.example .env and configure it.' -ForegroundColor Yellow
    exit 1
}

if (-not (Test-Path -LiteralPath $BackendDir)) {
    Write-Host 'ERROR: backend folder not found.' -ForegroundColor Red
    exit 1
}

# Load .env values into this PowerShell process.
Get-Content -LiteralPath $EnvFile | ForEach-Object {
    $line = $_.Trim()

    if (-not $line -or $line.StartsWith('#')) {
        return
    }

    if ($line -match '^([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
        $name = $matches[1]
        $value = $matches[2].Trim()

        if ($value.Length -ge 2) {
            if (($value.StartsWith('"') -and $value.EndsWith('"')) -or
                ($value.StartsWith("'") -and $value.EndsWith("'"))) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }

        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}

# Validate required environment variables.
$required = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'JWT_SECRET')
$missing = @()

foreach ($name in $required) {
    $value = [Environment]::GetEnvironmentVariable($name, 'Process')

    if ([string]::IsNullOrWhiteSpace($value) -or
        $value -match '^(replace-with-|your_)') {
        $missing += $name
    }
}

if ($missing.Count -gt 0) {
    Write-Host "ERROR: Configure these .env values: $($missing -join ', ')" -ForegroundColor Red
    exit 1
}

if ($env:JWT_SECRET.Length -lt 32) {
    Write-Host 'ERROR: JWT_SECRET must contain at least 32 characters.' -ForegroundColor Red
    exit 1
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host 'ERROR: Maven was not found in PATH.' -ForegroundColor Red
    exit 1
}

# Keep Maven downloads on D drive.
$MavenRepo = 'D:\Maven\Repository'
New-Item -ItemType Directory -Force -Path $MavenRepo | Out-Null
$env:MAVEN_OPTS = "-Dmaven.repo.local=$MavenRepo"

# Create upload directory.
$UploadDir = $env:FILE_UPLOAD_DIR
if ([string]::IsNullOrWhiteSpace($UploadDir)) {
    $UploadDir = 'D:\HireFlow\uploads'
}
New-Item -ItemType Directory -Force -Path $UploadDir | Out-Null

Write-Host 'Environment loaded successfully.' -ForegroundColor Green
Write-Host "Maven repository: $MavenRepo" -ForegroundColor Cyan
Write-Host "Upload directory: $UploadDir" -ForegroundColor Cyan
Write-Host 'Starting HireFlow backend...' -ForegroundColor Cyan

Set-Location $BackendDir
mvn spring-boot:run
