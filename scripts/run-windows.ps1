param(
  [string]$DateFrom = "2025-09-01",
  [string]$DateTo = "2025-09-07",
  [int]$HistoryDays = 365,
  [double]$SimThreshold = 0.85,
  [string]$ReportDir = ".\out"
)

# Build epoch seconds in a PowerShell-safe way (no GNU date).
$epoch = [int][math]::Round((Get-Date -AsUTC).Subtract([datetime]'1970-01-01').TotalSeconds)

$jar = "target\kyc-batch-0.0.1-SNAPSHOT.jar"
if (!(Test-Path $jar)) {
  Write-Host "Building jar..."
  mvn -q -DskipTests package
}

if (!(Test-Path $ReportDir)) { New-Item -ItemType Directory -Path $ReportDir | Out-Null }

Write-Host "Run ID: $epoch"
java -jar $jar --job.name=kycMatchJob `
  "dateFrom=$DateFrom" "dateTo=$DateTo" `
  "historyDays=$HistoryDays" "simThreshold=$SimThreshold" `
  "reportDir=$ReportDir" "run.id=$epoch"
