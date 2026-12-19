package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.IsoDateTime;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/** One flight coupon (brief L91); {@code carrier} is optional. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlightCoupon(
    @NotBlank String flightNumber,
    String carrier,
    @NotBlank String from,
    @NotBlank String to,
    @NotBlank @IsoDateTime String departure,
    @NotBlank @IsoDateTime String arrival,
    @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

  public FlightCoupon {
    additionalProperties = AdditionalPropertiesUtils.orEmpty(additionalProperties);
  }
}
