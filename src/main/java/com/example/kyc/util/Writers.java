package com.example.kyc.util;

import com.example.kyc.domain.SimilarityRow;
import com.example.kyc.domain.SummaryRow;

import java.nio.file.Path;
import java.util.List;

public final class Writers {

  private Writers() {}

  public static CsvAppender detailCsv(Path path) {
    return new CsvAppender(path, "kyc_id_cur,photo_id_cur,kyc_id_hist,photo_id_hist,score,over_threshold,hist_kyc_created_at");
  }

  public static CsvAppender summaryCsv(Path path) {
    return new CsvAppender(path, "kyc_id_cur,best_score,best_hist_kyc_id,over_threshold_count,total_pairs");
  }

  public static List<String> toLines(List<SimilarityRow> rows) {
    return rows.stream().map(item -> String.join("," ,
        item.kycIdCur().toString(),
        item.photoIdCur().toString(),
        item.kycIdHist().toString(),
        item.photoIdHist().toString(),
        String.valueOf(item.score()),
        String.valueOf(item.overThreshold()),
        item.histKycCreatedAt() == null ? "" : item.histKycCreatedAt().toString()
    )).toList();
  }

  public static List<String> toLinesSummary(List<SummaryRow> items) {
    return items.stream().map(item -> String.join("," ,
        item.kycIdCur().toString(),
        String.valueOf(item.bestScore()),
        item.bestHistKycId() == null ? "" : item.bestHistKycId().toString(),
        String.valueOf(item.overThresholdCount()),
        String.valueOf(item.totalPairs())
    )).toList();
  }
}
