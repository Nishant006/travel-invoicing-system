package com.travel.invoicing.model.metadata;

import java.util.LinkedHashMap;
import java.util.Map;

/** Shared default for the {@code @JsonAnySetter} map every metadata record carries (D12). */
final class AdditionalPropertiesUtils {

  private AdditionalPropertiesUtils() {}

  static Map<String, Object> orEmpty(Map<String, Object> properties) {
    return properties == null ? new LinkedHashMap<>() : properties;
  }
}
