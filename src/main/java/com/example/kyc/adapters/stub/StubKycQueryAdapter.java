package com.example.kyc.adapters.stub;

import com.example.kyc.domain.KycRecord;
import com.example.kyc.domain.Photo;
import com.example.kyc.ports.KycQueryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stub adapter that returns a tiny, in-memory dataset for demonstration.
 * Replace this with a real Mongo/JDBC adapter in production.
 */
@Component
@Primary
public class StubKycQueryAdapter implements KycQueryPort {
  private static final Logger log = LoggerFactory.getLogger(StubKycQueryAdapter.class);

  private final List<KycRecord> kycs = new ArrayList<>();
  private final List<Photo> photos = new ArrayList<>();

  public StubKycQueryAdapter() {
    // Build a tiny sample dataset
    UUID userA = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    UUID userB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    KycRecord k1 = new KycRecord(UUID.fromString("11111111-1111-1111-1111-111111111111"), userA, Instant.now().minus(2, ChronoUnit.DAYS));
    KycRecord k2 = new KycRecord(UUID.fromString("22222222-2222-2222-2222-222222222222"), userA, Instant.now().minus(1, ChronoUnit.DAYS));
    KycRecord k3 = new KycRecord(UUID.fromString("33333333-3333-3333-3333-333333333333"), userB, Instant.now().minus(1, ChronoUnit.DAYS));

    kycs.addAll(List.of(k1, k2, k3));

    photos.add(new Photo(UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001"), k1.kycId(), "https://example.com/uA/k1/1.jpg"));
    photos.add(new Photo(UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002"), k2.kycId(), "https://example.com/uA/k2/1.jpg"));
    photos.add(new Photo(UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001"), k3.kycId(), "https://example.com/uB/k3/1.jpg"));
  }

  @Override
  public List<KycRecord> findKycsInRange(Instant from, Instant to, int page, int size) {
    // VERY naive paging for demo: filter by createdAt, then paginate
    List<KycRecord> filtered = kycs.stream()
        .filter(k -> !k.createdAt().isBefore(from) && k.createdAt().isBefore(to))
        .sorted((a,b) -> a.createdAt().compareTo(b.createdAt()))
        .toList();
    int start = page * size;
    int end = Math.min(filtered.size(), start + size);
    if (start >= filtered.size()) return List.of();
    List<KycRecord> out = filtered.subList(start, end);
    log.info("Stub findKycsInRange page={} size={} -> {}", page, size, out.size());
    return out;
  }

  @Override
  public List<Photo> findPhotosByKycId(UUID kycId) {
    return photos.stream().filter(p -> p.kycId().equals(kycId)).toList();
  }

  @Override
  public List<Photo> findHistoryPhotos(UUID userId, Instant historyFrom, Instant historyTo) {
    // Collect all photos whose KYC belongs to the same user and lies within [historyFrom, historyTo)
    List<UUID> kycIds = kycs.stream()
        .filter(k -> k.userId().equals(userId))
        .filter(k -> !k.createdAt().isBefore(historyFrom) && k.createdAt().isBefore(historyTo))
        .map(KycRecord::kycId).toList();
    return photos.stream().filter(p -> kycIds.contains(p.kycId())).toList();
  }
}
