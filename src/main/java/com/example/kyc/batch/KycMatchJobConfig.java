package com.example.kyc.batch;

import com.example.kyc.domain.*;
import com.example.kyc.ports.KycQueryPort;
import com.example.kyc.ports.PhotoSimilarityService;
import com.example.kyc.reader.PagingKycItemReader;
import com.example.kyc.util.CsvAppender;
import com.example.kyc.util.Writers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Configuration
public class KycMatchJobConfig {

  private static final Logger log = LoggerFactory.getLogger(KycMatchJobConfig.class);

  private final JobRepository jobRepository;
  private final PlatformTransactionManager tx;
  private final KycQueryPort kycQueryPort;
  private final PhotoSimilarityService similarityService;

  public KycMatchJobConfig(JobRepository jobRepository,
                           PlatformTransactionManager tx,
                           KycQueryPort kycQueryPort,
                           PhotoSimilarityService similarityService) {
    this.jobRepository = jobRepository;
    this.tx = tx;
    this.kycQueryPort = kycQueryPort;
    this.similarityService = similarityService;
  }

  @Bean
  public Job kycMatchJob(Step compareStep) {
    return new JobBuilder("kycMatchJob", jobRepository)
        .start(compareStep)
        .build();
  }

  @Bean
  public Step compareStep(ItemReader<KycRecord> reader,
                          ItemProcessor<KycRecord, MatchResult> processor,
                          ItemWriter<MatchResult> writer) {
    return new StepBuilder("compareStep", jobRepository)
        .<KycRecord, MatchResult>chunk(100, tx)
        .reader(reader)
        .processor(processor)
        .writer(writer)
        .faultTolerant()
        .retryLimit(3)
        .retry(Exception.class)
        .skipLimit(50)
        .skip(Exception.class)
        .build();
  }

  @Bean
  @StepScope
  public ItemReader<KycRecord> reader(@Value("#{jobParameters['dateFrom']}") String df,
                                      @Value("#{jobParameters['dateTo']}") String dt) {
    Instant from = LocalDate.parse(df).atStartOfDay(ZoneId.systemDefault()).toInstant();
    Instant to   = LocalDate.parse(dt).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
    return new PagingKycItemReader(kycQueryPort, from, to, 200);
  }

  @Bean
  @StepScope
  public ItemProcessor<KycRecord, MatchResult> processor(
      @Value("#{jobParameters['historyDays']}") Long historyDays,
      @Value("#{jobParameters['simThreshold']}") Double threshold) {

    final long histDays = historyDays != null ? historyDays : 365L;
    final double th = threshold != null ? threshold : 0.85d;

    return kyc -> {
      Instant histFrom = kyc.createdAt().minusSeconds(histDays * 86400L);
      Instant histTo = kyc.createdAt();

      List<Photo> cur = kycQueryPort.findPhotosByKycId(kyc.kycId());
      List<Photo> hist = kycQueryPort.findHistoryPhotos(kyc.userId(), histFrom, histTo);

      List<SimilarityRow> rows = hist.isEmpty() || cur.isEmpty()
          ? java.util.Collections.emptyList()
          : similarityService.compareAll(kyc.kycId(), cur, hist, th);

      double bestScore = rows.stream().mapToDouble(SimilarityRow::score).max().orElse(0.0);
      UUID bestHistKycId = rows.stream()
          .max(Comparator.comparingDouble(SimilarityRow::score))
          .map(SimilarityRow::kycIdHist).orElse(null);
      int overCnt = (int) rows.stream().filter(SimilarityRow::overThreshold).count();

      SummaryRow summary = new SummaryRow(kyc.kycId(), bestScore, bestHistKycId, overCnt, rows.size());
      return new MatchResult(kyc, rows, summary);
    };
  }

  @Bean
  @StepScope
  public ItemWriter<MatchResult> writer(
      @Value("#{jobParameters['reportDir']}") String reportDir,
      @Value("#{jobParameters['dateFrom']}") String df,
      @Value("#{jobParameters['dateTo']}") String dt) {

    Path detailPath = Path.of(reportDir, "kyc_similarity_detail_" + df + "_" + dt + ".csv");
    Path summaryPath = Path.of(reportDir, "kyc_similarity_summary_" + df + "_" + dt + ".csv");
    CsvAppender detail = Writers.detailCsv(detailPath);
    CsvAppender summary = Writers.summaryCsv(summaryPath);

    return items -> {
      List<SimilarityRow> allRows = items.getItems().stream().flatMap(m -> m.rows().stream()).toList();
      List<SummaryRow> allSum = items.getItems().stream().map(MatchResult::summary).toList();

      detail.writeLines(Writers.toLines(allRows));
      summary.writeLines(Writers.toLinesSummary(allSum));

      log.info("Wrote {} detail pairs and {} summary rows", allRows.size(), allSum.size());
    };
  }
}
