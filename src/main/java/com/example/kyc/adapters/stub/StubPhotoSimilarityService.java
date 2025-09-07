package com.example.kyc.adapters.stub;

import com.example.kyc.domain.Photo;
import com.example.kyc.domain.SimilarityRow;
import com.example.kyc.ports.PhotoSimilarityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stub similarity: returns deterministic scores for demo.
 * Replace with a real embedding/vector similarity service.
 */
@Component
@Primary
public class StubPhotoSimilarityService implements PhotoSimilarityService {
  private static final Logger log = LoggerFactory.getLogger(StubPhotoSimilarityService.class);

  @Override
  public List<SimilarityRow> compareAll(UUID kycIdCur,
                                        List<Photo> currentPhotos,
                                        List<Photo> historyPhotos,
                                        double threshold) {
    List<SimilarityRow> out = new ArrayList<>();
    for (Photo c : currentPhotos) {
      for (Photo h : historyPhotos) {
        double base = hashToScore(c.photoId(), h.photoId());
        boolean over = base >= threshold;
        out.add(new SimilarityRow(
            kycIdCur,
            c.photoId(),
            h.kycId(),
            h.photoId(),
            base,
            over,
            Instant.now()  // demo only; replace with the hist KYC createdAt if you have it
        ));
      }
    }
    log.info("Stub similarity produced {} pairs (threshold={})", out.size(), threshold);
    return out;
  }

  // Stable pseudo-score in [0.3, 0.97] based on two UUIDs
  private double hashToScore(UUID a, UUID b) {
    long v = Math.abs(a.getLeastSignificantBits() ^ b.getLeastSignificantBits());
    double n = (v % 680) / 1000.0; // 0..0.679
    return 0.3 + n + 0.0; // 0.3..0.979
  }
}
