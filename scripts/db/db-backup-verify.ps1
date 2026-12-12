param(
    [string]$SourceContainer = "echoarchive-postgres",
    [string]$DbUser = "echoarchive_app",
    [string]$SourceDb = "echoarchive",
    [string]$VerifyDb = "echoarchive_restore_verify",
    [string]$BackupDir = ".\backups"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$dumpFile = Join-Path $BackupDir "echoarchive-$timestamp.dump"

Write-Host "Creating custom-format compressed backup $dumpFile from $SourceDb..."
$sw = [System.Diagnostics.Stopwatch]::StartNew()
docker exec $SourceContainer pg_dump -U $DbUser -d $SourceDb -Fc -f "/tmp/verify.dump"
docker cp "$SourceContainer`:/tmp/verify.dump" $dumpFile

Write-Host "Restoring into isolated verification database $VerifyDb (never touching primary data)..."
docker exec $SourceContainer psql -U $DbUser -d postgres -c "DROP DATABASE IF EXISTS $VerifyDb;"
docker exec $SourceContainer psql -U $DbUser -d postgres -c "CREATE DATABASE $VerifyDb;"
docker exec $SourceContainer pg_restore -U $DbUser -d $VerifyDb --no-owner "/tmp/verify.dump"
$count = docker exec $SourceContainer psql -U $DbUser -d $VerifyDb -tAc "SELECT COUNT(*) FROM archive_records;"
$sw.Stop()

Write-Host "Restore verification complete: records=$count elapsedMs=$($sw.ElapsedMilliseconds)"
