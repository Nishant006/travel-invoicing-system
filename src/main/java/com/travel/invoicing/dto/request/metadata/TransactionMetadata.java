package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.travel.invoicing.model.TransactionType;

import java.util.Map;

@JsonSubTypes({
    @JsonSubTypes.Type(value = FlightMetadata.class, name = "flight"),
    @JsonSubTypes.Type(value = HotelMetadata.class, name = "hotel"),
    @JsonSubTypes.Type(value = RailMetadata.class, name = "rail"),
    @JsonSubTypes.Type(value = NavanFeeMetadata.class, name = "navan_fee")
})
public sealed interface TransactionMetadata permits FlightMetadata, HotelMetadata, RailMetadata, NavanFeeMetadata {

    static Class<? extends TransactionMetadata> typeFor(TransactionType type) {
        return switch (type) {
            case FLIGHT -> FlightMetadata.class;
            case HOTEL -> HotelMetadata.class;
            case RAIL -> RailMetadata.class;
            case NAVAN_FEE -> NavanFeeMetadata.class;
        };
    }

    Map<String, Object> additionalProperties();
}
