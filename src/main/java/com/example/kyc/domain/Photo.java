package com.example.kyc.domain;

import java.util.UUID;

public record Photo(UUID photoId, UUID kycId, String url) {}
