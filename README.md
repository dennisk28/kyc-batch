# KYC Batch (Spring Batch)

A production-ready skeleton for a KYC photo-similarity batch job.

## Build
```bash
mvn -q -e -U -DskipTests package
```

## Run (stub adapters)
```bash
java -jar target/kyc-batch-0.0.1-SNAPSHOT.jar   --job.name=kycMatchJob   dateFrom=2025-09-01 dateTo=2025-09-07   historyDays=365 simThreshold=0.85   reportDir=./out run.id=$(date +%s)
```
Output CSVs will be placed in `./out/`.

## Where to plug real data & similarity:
- Implement `ports.KycQueryPort` under `adapters/` (e.g., `adapters/mongo` or `adapters/jdbc`).
- Implement `ports.PhotoSimilarityService` to call your Python/Rekognition service or a vector DB.

## Docker
```bash
docker build -t kyc-batch:local .
docker run --rm -v $PWD/out:/data/out kyc-batch:local   --job.name=kycMatchJob dateFrom=2025-09-01 dateTo=2025-09-07 historyDays=365 simThreshold=0.85 reportDir=/data/out run.id=1
```

## Kubernetes (Cron)
See `k8s/kyc-match-cronjob.yaml` and adjust image/args/volumes.


## MySQL (Docker Compose)

### Option 1: Run both MySQL and the app in Docker
```bash
docker compose up --build
```
App connects to `mysql:3306` inside the compose network and writes reports to `./out`.

### Option 2: IntelliJ/Local app + Docker MySQL
1) Start DB only:
   ```bash
   docker compose up -d mysql
   ```
2) In IntelliJ Run/Debug configuration, set *Program arguments*:
   ```
   --spring.profiles.active=mysql
   --job.name=kycMatchJob
   dateFrom=2025-09-01 dateTo=2025-09-07
   historyDays=365 simThreshold=0.85
   reportDir=./out run.id=1
   ```
3) Or run the helper script:
   - Linux/macOS: `./scripts/run-mysql-local.sh`
   - Windows: `./scripts/run-mysql-local.ps1`
