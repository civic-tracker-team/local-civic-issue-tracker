param(
    [string]$MavenCommand = 'mvn',
    [string]$MavenRepository = '',
    [string]$PostgresImage = 'postgres:18.6'
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path $PSScriptRoot -Parent
$token = [Guid]::NewGuid().ToString('N')
$container = "lcit-records-test-$token"
$purpose = 'lcit-records-verification'
$outputRoot = Join-Path $repoRoot ".local/testing/$token"
$names = @('POSTGRES_PASSWORD', 'RECORDS_DB_URL', 'RECORDS_DB_USER',
    'RECORDS_DB_PASSWORD', 'RECORDS_MIGRATION_USER', 'RECORDS_MIGRATION_PASSWORD',
    'RECORDS_STORAGE_ROOT', 'ANALYSIS_DB_URL', 'ANALYSIS_DB_USER',
    'ANALYSIS_DB_PASSWORD', 'ANALYSIS_MIGRATION_USER', 'ANALYSIS_MIGRATION_PASSWORD',
    'ANALYSIS_STORAGE_ROOT', 'COORDINATOR_DB_URL', 'COORDINATOR_DB_USER',
    'COORDINATOR_DB_PASSWORD', 'COORDINATOR_MIGRATION_USER', 'COORDINATOR_MIGRATION_PASSWORD',
    'COORDINATOR_MAX_MEETINGS', 'SEARCH_DB_URL', 'SEARCH_DB_USER', 'SEARCH_DB_PASSWORD',
    'SEARCH_MIGRATION_USER', 'SEARCH_MIGRATION_PASSWORD')
$previous = @{}
foreach ($name in $names) {
    $previous[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}

function Invoke-DockerChecked {
    param([string[]]$Arguments)
    $result = & docker @Arguments
    if ($LASTEXITCODE -ne 0) { throw 'Docker command failed.' }
    return $result
}

$created = $false
try {
    Invoke-DockerChecked -Arguments @('info', '--format', '{{.ServerVersion}}') | Out-Null
    New-Item -ItemType Directory -Path $outputRoot -Force | Out-Null
    $env:POSTGRES_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:RECORDS_DB_USER = 'lcit_records_runtime'
    $env:RECORDS_DB_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:RECORDS_MIGRATION_USER = 'lcit_records_migrator'
    $env:RECORDS_MIGRATION_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:ANALYSIS_DB_USER = 'lcit_analysis_runtime'
    $env:ANALYSIS_DB_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:ANALYSIS_MIGRATION_USER = 'lcit_analysis_migrator'
    $env:ANALYSIS_MIGRATION_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:COORDINATOR_DB_USER = 'lcit_coordinator_runtime'
    $env:COORDINATOR_DB_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:COORDINATOR_MIGRATION_USER = 'lcit_coordinator_migrator'
    $env:COORDINATOR_MIGRATION_PASSWORD = [Guid]::NewGuid().ToString('N')
    # Synthetic test configuration, not a production run limit.
    $env:COORDINATOR_MAX_MEETINGS = '10'
    $env:SEARCH_DB_USER = 'lcit_search_runtime'
    $env:SEARCH_DB_PASSWORD = [Guid]::NewGuid().ToString('N')
    $env:SEARCH_MIGRATION_USER = 'lcit_search_migrator'
    $env:SEARCH_MIGRATION_PASSWORD = [Guid]::NewGuid().ToString('N')
    Invoke-DockerChecked -Arguments @('run', '-d', '--name', $container,
        '--label', "lcit.purpose=$purpose", '--env', 'POSTGRES_PASSWORD',
        '--env', 'POSTGRES_DB=lcit_records_test', '-p', '127.0.0.1::5432',
        $PostgresImage) | Out-Null
    $created = $true
    $ready = $false
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        # TCP, not the socket: the image's temporary init server listens only on the socket.
        & docker exec $container psql -h 127.0.0.1 -U postgres -d lcit_records_test -tAc 'SELECT 1' *> $null
        if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        Start-Sleep -Milliseconds 500
    }
    if (-not $ready) { throw 'Isolated PostgreSQL did not become ready.' }

    $bootstrap = Get-Content (Join-Path $repoRoot 'infra/postgres/records-bootstrap.sql') -Raw
    $bootstrap | & docker exec -i $container psql -U postgres -d lcit_records_test `
        -v ON_ERROR_STOP=1 -v "migration_role=$env:RECORDS_MIGRATION_USER" `
        -v "migration_password=$env:RECORDS_MIGRATION_PASSWORD" `
        -v "runtime_role=$env:RECORDS_DB_USER" -v "runtime_password=$env:RECORDS_DB_PASSWORD"
    if ($LASTEXITCODE -ne 0) { throw 'Records database provisioning failed.' }
    $analysisBootstrap = Get-Content (Join-Path $repoRoot 'infra/postgres/analysis-bootstrap.sql') -Raw
    $analysisBootstrap | & docker exec -i $container psql -U postgres -d lcit_records_test `
        -v ON_ERROR_STOP=1 -v "migration_role=$env:ANALYSIS_MIGRATION_USER" `
        -v "migration_password=$env:ANALYSIS_MIGRATION_PASSWORD" `
        -v "runtime_role=$env:ANALYSIS_DB_USER" -v "runtime_password=$env:ANALYSIS_DB_PASSWORD"
    if ($LASTEXITCODE -ne 0) { throw 'Analysis database provisioning failed.' }
    $coordinatorBootstrap = Get-Content (Join-Path $repoRoot 'infra/postgres/coordinator-bootstrap.sql') -Raw
    $coordinatorBootstrap | & docker exec -i $container psql -U postgres -d lcit_records_test `
        -v ON_ERROR_STOP=1 -v "migration_role=$env:COORDINATOR_MIGRATION_USER" `
        -v "migration_password=$env:COORDINATOR_MIGRATION_PASSWORD" `
        -v "runtime_role=$env:COORDINATOR_DB_USER" -v "runtime_password=$env:COORDINATOR_DB_PASSWORD"
    if ($LASTEXITCODE -ne 0) { throw 'Coordinator database provisioning failed.' }
    $searchBootstrap = Get-Content (Join-Path $repoRoot 'infra/postgres/search-bootstrap.sql') -Raw
    $searchBootstrap | & docker exec -i $container psql -U postgres -d lcit_records_test `
        -v ON_ERROR_STOP=1 -v "migration_role=$env:SEARCH_MIGRATION_USER" `
        -v "migration_password=$env:SEARCH_MIGRATION_PASSWORD" `
        -v "runtime_role=$env:SEARCH_DB_USER" -v "runtime_password=$env:SEARCH_DB_PASSWORD"
    if ($LASTEXITCODE -ne 0) { throw 'Search database provisioning failed.' }

    $binding = Invoke-DockerChecked -Arguments @('port', $container, '5432/tcp')
    $port = ($binding.Trim() -split ':')[-1]
    $env:RECORDS_DB_URL = "jdbc:postgresql://127.0.0.1:$port/lcit_records_test"
    $env:RECORDS_STORAGE_ROOT = Join-Path $outputRoot 'storage'
    $env:COORDINATOR_DB_URL = $env:RECORDS_DB_URL
    $env:ANALYSIS_DB_URL = $env:RECORDS_DB_URL
    $env:SEARCH_DB_URL = $env:RECORDS_DB_URL
    $env:ANALYSIS_STORAGE_ROOT = Join-Path $outputRoot 'analysis-storage'
    $mavenArguments = @('--batch-mode', '--no-transfer-progress', 'clean', 'verify')
    if ($MavenRepository) { $mavenArguments += "-Dmaven.repo.local=$MavenRepository" }
    Push-Location $repoRoot
    try {
        & $MavenCommand @mavenArguments
        if ($LASTEXITCODE -ne 0) { throw 'Java verification failed.' }
    } finally {
        Pop-Location
    }
    Write-Output 'Java verification passed against isolated PostgreSQL.'
    Write-Output 'Synthetic storage fixtures remain in the ignored local testing directory.'
} finally {
    try {
        if ($created) {
            $label = Invoke-DockerChecked -Arguments @('inspect', '--format',
                '{{index .Config.Labels "lcit.purpose"}}', $container)
            if ($label.Trim() -ne $purpose) { throw 'Container ownership check failed.' }
            Invoke-DockerChecked -Arguments @('rm', '--force', '--volumes', $container) | Out-Null
        }
    } finally {
        foreach ($name in $names) {
            [Environment]::SetEnvironmentVariable($name, $previous[$name], 'Process')
        }
    }
}
