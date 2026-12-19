package com.travel.invoicing.model;

import com.fasterxml.jackson.annotation.JsonValue;

/** Navan fee kinds (brief L94); any other value is rejected with 400 (L96). */
public enum FeeKind {
  TRIP_FEE("trip_fee"),
  AGENT_CALL_FEE("agent_call_fee");

  private final String value;

  FeeKind(String value) {
    this.value = value;
  }

  @JsonValue
  public String value() {
    return value;
  }
}
