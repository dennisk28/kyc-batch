#!/usr/bin/env bash
set -euo pipefail

JAR="target/kyc-batch-0.0.1-SNAPSHOT.jar"
if [[ ! -f "$JAR" ]]; then
  echo "Building jar..."
  mvn -q -DskipTests package
fi

mkdir -p out
java -jar "$JAR"   --job.name=kycMatchJob   dateFrom="${1:-2025-09-01}" dateTo="${2:-2025-09-07}"   historyDays="${3:-365}" simThreshold="${4:-0.85}"   reportDir=./out run.id=$(date +%s)
