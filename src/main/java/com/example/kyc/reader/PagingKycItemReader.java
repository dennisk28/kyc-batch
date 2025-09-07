package com.example.kyc.reader;

import com.example.kyc.domain.KycRecord;
import com.example.kyc.ports.KycQueryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemReader;

import java.time.Instant;
import java.util.Iterator;
import java.util.List;

/**
 * A simple paging reader that fetches KYC records page by page via KycQueryPort.
 * (For brevity, this implementation is not restartable.)
 */
public class PagingKycItemReader implements ItemReader<KycRecord> {

  private static final Logger log = LoggerFactory.getLogger(PagingKycItemReader.class);

  private final KycQueryPort port;
  private final Instant from;
  private final Instant to;
  private final int pageSize;

  private int page = 0;
  private Iterator<KycRecord> current = List.<KycRecord>of().iterator();
  private boolean noMore = false;

  public PagingKycItemReader(KycQueryPort port, Instant from, Instant to, int pageSize) {
    this.port = port;
    this.from = from;
    this.to = to;
    this.pageSize = pageSize;
  }

  @Override
  public KycRecord read() {
    if (noMore) return null;
    if (current == null || !current.hasNext()) {
      List<KycRecord> batch = port.findKycsInRange(from, to, page, pageSize);
      page++;
      if (batch == null || batch.isEmpty()) {
        noMore = true;
        return null;
      }
      current = batch.iterator();
      log.debug("Fetched KYC page #{} size={}", page - 1, batch.size());
    }
    return current.hasNext() ? current.next() : null;
  }
}
