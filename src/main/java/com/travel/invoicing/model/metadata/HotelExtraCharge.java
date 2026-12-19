package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Optional hotel extra such as breakfast. The brief gives no shape (L92), so every field is
 * optional (D35); {@code name}/{@code amount} follow the seed, other fields are kept as sent (D12).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelExtraCharge(
    String name,
    @ValidMoneyAmount BigDecimal amount,
    @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

  public HotelExtraCharge {
    additionalProperties = AdditionalPropertiesUtils.orEmpty(additionalProperties);
  }
}
