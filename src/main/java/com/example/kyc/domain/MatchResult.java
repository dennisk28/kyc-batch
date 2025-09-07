package com.example.kyc.domain;

public record MatchResult(
    KycRecord kyc,
    java.util.List<SimilarityRow> rows,
    SummaryRow summary) {}
