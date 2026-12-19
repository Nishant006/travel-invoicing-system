package com.travel.invoicing.model.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.model.FeeKind;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/** Navan fee (brief L94). {@code related_external_id} is informational and not checked (D19). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NavanFeeMetadata(
    @NotNull FeeKind feeKind,
    String description,
    String relatedExternalId,
    @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties)
    implements TransactionMetadata {

  public NavanFeeMetadata {
    additionalProperties = AdditionalPropertiesUtils.orEmpty(additionalProperties);
  }
}
