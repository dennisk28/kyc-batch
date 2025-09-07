# kyc-batch-mysql-parent 项目文件逐一解释

下面把你拿到的 **kyc-batch-mysql-parent** 项目逐文件讲清楚：目录结构 → 每个文件干啥 → 你通常会改哪几处。

---

## 顶层
- **`pom.xml`**  
  使用 `spring-boot-starter-parent 3.3.3` 做父 POM，自动管理依赖/插件版本。已包含：
  - `spring-boot-starter`、`spring-boot-starter-batch`、`spring-boot-starter-jdbc`
  - 数据库驱动：`h2`（开发内存库）、`mysql-connector-j`（联调/生产）
  - 测试：`spring-boot-starter-test`、`spring-batch-test`  
  你几乎只需要在这里添加业务依赖（如 Mongo/JPA），或改 `java.version`、Boot 版本。

- **`README.md`**  
  项目简介、构建/运行命令；包含 **MySQL / Docker Compose** 的两种跑法说明与 IDEA 配置要点。

- **`Dockerfile`**  
  极简生产镜像：把 `target/kyc-batch-*.jar` 拷入容器并 `java -jar` 启动。用于 Compose/K8s。

- **`docker-compose.yml`**  
  两个服务：  
  - `mysql`：MySQL 8.4，初始化数据库/用户；端口 3306 映射到宿主。  
  - `kyc-batch`：构建当前目录镜像并运行 Job，使用 `--spring.profiles.active=mysql` 连接到上面的 mysql。把容器内 `/data/out` 挂载到宿主 `./out`。

- **`.gitignore`**  
  忽略 `target/`、IDE 文件、日志等。

- **`k8s/kyc-match-cronjob.yaml`**  
  一个 **Kubernetes CronJob** 模板：每天 02:15 触发容器运行 Job（参数里传 `dateFrom/dateTo/historyDays/...`）。你需要把 `image:` 改成你的镜像仓库地址，并挂载持久卷保存报表。

- **`scripts/`**  
  - `run-local.sh`：本机（*nix bash）直接跑 H2 版本（开发内存库），自动构建并将报表输出到 `./out/`。  
  - `run-windows.ps1`：Windows 下直接跑 H2 版本，自动生成 `run.id`。  
  - `run-mysql-local.sh`：一键启动 **Compose 里的 MySQL**，然后用本机 JAR 以 `mysql` Profile 连接它。  
  - `run-mysql-local.ps1`：Windows 版本的同功能脚本；如果 PATH 没有 `java`，会尝试 `$env:JAVA_HOME\bin\java.exe`。

---

## 应用入口
- **`src/main/java/com/example/kyc/KycBatchApplication.java`**  
  Spring Boot 启动类。默认启动时会执行 `--job.name=...` 指定的 Job。想每次运行自动“新实例”，可在 Job 配置里加 `RunIdIncrementer`（见下）。

---

## 批处理装配（最核心）
- **`src/main/java/com/example/kyc/batch/KycMatchJobConfig.java`**  
  定义了 1 个 **Job** 和 1 个 **Step（Chunk 型）**：
  - **Job `kycMatchJob`**：目前是 `start(compareStep)`；你可以在这里加  
    ```java
    .incrementer(new RunIdIncrementer())
    ```
    这样每次点击运行都自动生成新的 `run.id`。
  - **Step `compareStep`**：
    - `chunk(100, tx)`：每 100 条提交一次事务。
    - `reader`：分页读取指定日期区间的 KYC（调用下文的 `PagingKycItemReader`）。
    - `processor`：对每个 KYC 取“当前照片”与“历史照片”，调用相似度服务生成 **明细 rows + 汇总 summary**。
    - `writer`：把本 Chunk 的 rows/summary 批量写入 CSV（见 `util/Writers`、`util/CsvAppender`）。
    - **容错**（你当前 zip 很可能还处于“仅设置了 `retryLimit/skipLimit`，没声明异常”的状态）：  
      Spring Batch 5 规定——**配置了 `skipLimit` 必须 `.skip(...)`，配置了 `retryLimit` 必须 `.retry(...)`**。  
      建议把 Step 里的容错段改成下面这个“先跑通”的版本，再按需收紧异常类型：
      ```java
      .faultTolerant()
      .skip(Exception.class).skipLimit(50)
      .retry(Exception.class).retryLimit(3)
      ```
      这样就不会在容器启动阶段报错（否则会出现你之前看到的两条 IllegalStateException）。

---

## Reader / 端口与适配器
- **`src/main/java/com/example/kyc/reader/PagingKycItemReader.java`**  
  一个自定义 **分页 Reader**：通过 `KycQueryPort` 分页拉取 `[dateFrom,dateTo)` 的 KYC 列表（每页 200）。演示用；生产中更建议：
  - MySQL/Postgres 直接用 `JdbcPagingItemReader`；
  - 或 Spring Data 的 `RepositoryItemReader`。
  关键点：分页必须有稳定的排序（如按主键升序），确保续跑可定位。

- **`src/main/java/com/example/kyc/ports/KycQueryPort.java`**  
  领域端口（接口）：定义查询 KYC、照片的方法。  
  - `findKycsInRange(from,to,page,size)`  
  - `findPhotosByKycId(kycId)`  
  - `findHistoryPhotos(userId, historyFrom, historyTo)`

- **`src/main/java/com/example/kyc/ports/PhotoSimilarityService.java`**  
  领域端口：把“当前照片 vs 历史照片”交给一个相似度服务去计算（可以是你已有的 Python/向量库/云服务）。返回一批 `SimilarityRow`。

- **`src/main/java/com/example/kyc/adapters/stub/StubKycQueryAdapter.java`**  
  `KycQueryPort` 的 **演示实现**：用内存里的少量样本数据，方便你不连真实库就能跑起来。  
  生产环境请用你自己的 **JDBC/JPA/Mongo** 实现替换它（可以在 `adapters/jdbc` 或 `adapters/mongo` 新建包）。

- **`src/main/java/com/example/kyc/adapters/stub/StubPhotoSimilarityService.java`**  
  `PhotoSimilarityService` 的 **演示实现**：伪造一个稳定的“相似度分数”，让流程可跑通。  
  生产中替换为调用你的相似度 API / 向量库检索（可批量对比，返回 TopK，避免 N×M 暴力全比较）。

---

## 领域模型（DTO）
- **`src/main/java/com/example/kyc/domain/KycRecord.java`**  
  KYC 基本信息（`kycId/userId/createdAt`）。

- **`src/main/java/com/example/kyc/domain/Photo.java`**  
  照片元数据（`photoId/kycId/url`）。

- **`src/main/java/com/example/kyc/domain/SimilarityRow.java`**  
  “当前照片 × 历史照片” 的一条对比明细（得分、是否超过阈值、历史 KYC 时间等）。

- **`src/main/java/com/example/kyc/domain/SummaryRow.java`**  
  单个 KYC 级别的汇总（最佳分、命中数量、总对比对数）。

- **`src/main/java/com/example/kyc/domain/MatchResult.java`**  
  Processor 输出载体：包含 `KycRecord`、`List<SimilarityRow>`、`SummaryRow`，Writer 用它来写 CSV。

---

## CSV 工具
- **`src/main/java/com/example/kyc/util/CsvAppender.java`**  
  线程安全的“带表头”CSV 追加写工具：  
  - `initIfNeeded()`：文件不存在时创建并写表头；  
  - `writeLines(List<String>)`：批量追加行。

- **`src/main/java/com/example/kyc/util/Writers.java`**  
  把 `SimilarityRow`/`SummaryRow` 转为 CSV 字符串行；并提供 `detailCsv()/summaryCsv()` 创建相应的 `CsvAppender`。  
  Writer（Step 里那个）会把一次 Chunk 中的所有明细/汇总转成字符串后批量写入。

---

## 配置文件（resources）
- **`src/main/resources/application.yml`**  
  **开发默认**（H2 内存库）：  
  - `spring.datasource.url=jdbc:h2:mem:batchdb...`  
  - `spring.batch.jdbc.initialize-schema=always`（开发时自动建 `BATCH_*` 表；生产要改成 `never`）  
  - `spring.batch.job.enabled=true`（启动即跑）  
  想不自动跑：把上面改为 `false`。

- **`src/main/resources/application-mysql.yml`**  
  **MySQL Profile**（`--spring.profiles.active=mysql` 时生效）：
  - `spring.datasource.url` 默认 `jdbc:mysql://localhost:3306/batchdb?...`，可用 `DB_URL/DB_USER/DB_PASS` 环境变量覆盖（Compose 已设置）。  
  - 同样 `initialize-schema: always`，首次跑会自动建表，之后建议改回 `never`，把建表脚本交给 Flyway/Liquibase。

- **`src/main/resources/logback.xml`**  
  控制台日志格式。你可以把 `com.example.kyc` 的日志级别在 `application.yml` 里单独调到 `DEBUG` 便于排查。

---

## 你最常会改的地方
1) **真实数据接入**：在 `adapters/` 下实现 `KycQueryPort`（JDBC/JPA/Mongo），并把 `@Primary` 从 `stub` 实现挪到你的实现上。  
2) **相似度实现**：实现 `PhotoSimilarityService` 调后端服务/向量库检索，尽量**批量化**、**TopK 限流**，避免 O(N×M)。  
3) **容错策略**：在 `KycMatchJobConfig.compareStep` 里把  
   ```java
   .skip(Exception.class).skipLimit(50)
   .retry(Exception.class).retryLimit(3)
   ```  
   收紧为你需要的异常类型（例如 `SQLTransientException` 重试、`BadKycDataException` 跳过）。  
4) **分区/并行**（数据量大时）：按日期或 `user_id` 取模做 Partitioning；或 Remote Chunking。  
5) **报表/落库**：目前写 CSV；也可改为批量 UPSERT 到结果表（注意幂等唯一键）。

---

## 运行方式速记
- **H2（最快本地）**  
  ```
  mvn -DskipTests package
  java -jar target\kyc-batch-0.0.1-SNAPSHOT.jar ^
    --job.name=kycMatchJob dateFrom=2025-09-01 dateTo=2025-09-07 ^
    historyDays=365 simThreshold=0.85 reportDir=.\out run.id=1
  ```
- **MySQL（本机 IDEA + Docker MySQL）**  
  ```
  docker compose up -d mysql
  （IDEA 配 program arguments 加 --spring.profiles.active=mysql）
  ```
- **Compose 同时跑**：`docker compose up --build`
