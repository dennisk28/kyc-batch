package com.example.kyc.domain;

import java.util.UUID;

public record SummaryRow(
    UUID kycIdCur,
    double bestScore,
    UUID bestHistKycId,
    int overThresholdCount,
    int totalPairs) {}
