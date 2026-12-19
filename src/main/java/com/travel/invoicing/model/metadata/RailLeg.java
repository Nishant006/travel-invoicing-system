package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.travel.invoicing.validation.IsoDateTime;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/** One rail leg (brief L93); {@code train_number} and {@code class} are optional. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RailLeg(
    @NotBlank String origin,
    @NotBlank String destination,
    @NotBlank @IsoDateTime String departure,
    @NotBlank @IsoDateTime String arrival,
    String trainNumber,
    @JsonProperty("class") String travelClass,
    @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties) {

  public RailLeg {
    additionalProperties = AdditionalPropertiesUtils.orEmpty(additionalProperties);
  }
}
