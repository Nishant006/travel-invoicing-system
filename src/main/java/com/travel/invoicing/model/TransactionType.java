package com.travel.invoicing.model;

import com.fasterxml.jackson.annotation.JsonValue;
import com.travel.invoicing.model.metadata.FlightMetadata;
import com.travel.invoicing.model.metadata.HotelMetadata;
import com.travel.invoicing.model.metadata.NavanFeeMetadata;
import com.travel.invoicing.model.metadata.RailMetadata;
import com.travel.invoicing.model.metadata.TransactionMetadata;

/** Supported transaction types (brief L78); any other value is rejected with 400 (L96). */
public enum TransactionType {
  FLIGHT("flight", FlightMetadata.class),
  HOTEL("hotel", HotelMetadata.class),
  RAIL("rail", RailMetadata.class),
  NAVAN_FEE("navan_fee", NavanFeeMetadata.class);

  private final String value;
  private final Class<? extends TransactionMetadata> metadataType;

  TransactionType(String value, Class<? extends TransactionMetadata> metadataType) {
    this.value = value;
    this.metadataType = metadataType;
  }

  @JsonValue
  public String value() {
    return value;
  }

  /** The only metadata shape a transaction of this type may carry (L96). */
  public Class<? extends TransactionMetadata> metadataType() {
    return metadataType;
  }
}
