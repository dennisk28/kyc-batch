package com.example.kyc.domain;

import java.time.Instant;
import java.util.UUID;

public record KycRecord(UUID kycId, UUID userId, Instant createdAt) {}
