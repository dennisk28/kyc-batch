package com.example.kyc.domain;

import java.time.Instant;
import java.util.UUID;

public record SimilarityRow(
    UUID kycIdCur,
    UUID photoIdCur,
    UUID kycIdHist,
    UUID photoIdHist,
    double score,
    boolean overThreshold,
    Instant histKycCreatedAt) {}
