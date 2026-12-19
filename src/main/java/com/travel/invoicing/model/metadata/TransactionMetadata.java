package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonSubTypes;

import java.util.Map;

@JsonSubTypes({
    @JsonSubTypes.Type(value = FlightMetadata.class, name = "flight"),
    @JsonSubTypes.Type(value = HotelMetadata.class, name = "hotel"),
    @JsonSubTypes.Type(value = RailMetadata.class, name = "rail"),
    @JsonSubTypes.Type(value = NavanFeeMetadata.class, name = "navan_fee")
})
public sealed interface TransactionMetadata permits FlightMetadata, HotelMetadata, RailMetadata, NavanFeeMetadata {

    Map<String, Object> additionalProperties();
}
