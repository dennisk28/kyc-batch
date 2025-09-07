package com.example.kyc.ports;

import com.example.kyc.domain.KycRecord;
import com.example.kyc.domain.Photo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface KycQueryPort {
  List<KycRecord> findKycsInRange(Instant from, Instant to, int page, int size);
  List<Photo> findPhotosByKycId(UUID kycId);
  List<Photo> findHistoryPhotos(UUID userId, Instant historyFrom, Instant historyTo);
}
