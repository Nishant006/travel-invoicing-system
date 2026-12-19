package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import java.util.Map;

/**
 * Type-specific breakdown (brief L87-94). The subtype is chosen by the transaction's {@code type},
 * so a flight can never be stored as a hotel blob (L96). Fields beyond the minimum are kept (D12).
 */
@JsonSubTypes({
  @JsonSubTypes.Type(value = FlightMetadata.class, name = "flight"),
  @JsonSubTypes.Type(value = HotelMetadata.class, name = "hotel"),
  @JsonSubTypes.Type(value = RailMetadata.class, name = "rail"),
  @JsonSubTypes.Type(value = NavanFeeMetadata.class, name = "navan_fee")
})
public sealed interface TransactionMetadata
    permits FlightMetadata, HotelMetadata, RailMetadata, NavanFeeMetadata {

  /** Extra client fields, preserved and returned unchanged (D12). */
  Map<String, Object> additionalProperties();
}
