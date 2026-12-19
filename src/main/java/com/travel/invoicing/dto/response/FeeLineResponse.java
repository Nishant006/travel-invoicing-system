package com.travel.invoicing.dto.response;

import java.math.BigDecimal;

public record FeeLineResponse(String name, BigDecimal amount) {}
