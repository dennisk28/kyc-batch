#!/usr/bin/env bash
set -euo pipefail

# Start MySQL via Docker Compose
docker compose up -d mysql

# Wait for MySQL to be ready
echo "Waiting for MySQL to be ready..."
for i in {1..30}; do
  if docker exec $(docker ps -qf name=mysql) mysqladmin ping -h"127.0.0.1" --silent; then
    break
  fi
  sleep 2
done

# Build JAR
mvn -q -DskipTests package

# Create output directory
mkdir -p out

# Run the job using MySQL profile
java -jar target/kyc-batch-0.0.1-SNAPSHOT.jar   --spring.profiles.active=mysql   --job.name=kycMatchJob   dateFrom="${1:-2025-09-01}" dateTo="${2:-2025-09-07}"   historyDays="${3:-365}" simThreshold="${4:-0.85}"   reportDir=./out run.id=$(date +%s)
