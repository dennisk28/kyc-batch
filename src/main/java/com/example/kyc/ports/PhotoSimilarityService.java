package com.example.kyc.ports;

import com.example.kyc.domain.Photo;
import com.example.kyc.domain.SimilarityRow;

import java.util.List;
import java.util.UUID;

public interface PhotoSimilarityService {
  List<SimilarityRow> compareAll(UUID kycIdCur,
                                 List<Photo> currentPhotos,
                                 List<Photo> historyPhotos,
                                 double threshold);
}
