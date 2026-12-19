package com.travel.invoicing.repository;

import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.model.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Valid, fully populated entities for repository tests. */
final class PersistenceTestData {

  static final String FLIGHT_METADATA =
      """
      {"flight_number":"LH1","fare":220.00,"precise":12345678901234567890.123,"coupons":[]}""";

  private PersistenceTestData() {}

  static TransactionEntity flight(String id, String externalId, String currency) {
    var transaction = new TransactionEntity(id, externalId, TransactionType.FLIGHT, currency);
    transaction.setOccurredAt(Instant.parse("2026-03-11T06:40:00Z"));
    transaction.setTotal(new BigDecimal("220.00"));
    transaction.setMetadata(FLIGHT_METADATA);
    transaction.replaceTaxLines(
        List.of(
            new TaxLineEmbeddable("VAT", new BigDecimal("0.07"), new BigDecimal("15.40")),
            new TaxLineEmbeddable("Airport tax", null, new BigDecimal("12.00"))));
    transaction.replaceFeeLines(List.of(new FeeLineEmbeddable("YQ", new BigDecimal("25.00"))));
    return transaction;
  }
}
