package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Map;

/** Optional hotel extra such as breakfast (brief L92; shape from seed-payloads.json). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelExtraCharge(
    @NotBlank String name,
    @NotNull @ValidMoneyAmount BigDecimal amount,
    @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

  public HotelExtraCharge {
    additionalProperties = AdditionalPropertiesUtils.orEmpty(additionalProperties);
  }
}
