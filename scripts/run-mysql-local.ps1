param(
  [string]$DateFrom = "2025-09-01",
  [string]$DateTo = "2025-09-07",
  [int]$HistoryDays = 365,
  [double]$SimThreshold = 0.85,
  [string]$ReportDir = ".\out"
)

# Start MySQL via Docker Compose
docker compose up -d mysql

# Build jar if needed
$jar = "target\kyc-batch-0.0.1-SNAPSHOT.jar"
if (!(Test-Path $jar)) {
  mvn -q -DskipTests package
}

if (!(Test-Path $ReportDir)) { New-Item -ItemType Directory -Path $ReportDir | Out-Null }

$epoch = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

# Prefer JAVA_HOME if PATH has no java
$java = "java.exe"
if (-not (Get-Command $java -ErrorAction SilentlyContinue)) {
  if ($env:JAVA_HOME) { $java = Join-Path $env:JAVA_HOME "bin\java.exe" }
}

& $java -jar $jar `
  --spring.profiles.active=mysql `
  --job.name=kycMatchJob `
  "dateFrom=$DateFrom" "dateTo=$DateTo" `
  "historyDays=$HistoryDays" "simThreshold=$SimThreshold" `
  "reportDir=$ReportDir" "run.id=$epoch"
