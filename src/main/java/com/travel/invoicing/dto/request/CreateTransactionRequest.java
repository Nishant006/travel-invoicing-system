package com.travel.invoicing.dto.request;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;
import com.travel.invoicing.model.TransactionType;
import com.travel.invoicing.model.metadata.TransactionMetadata;
import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** {@code POST /transactions} body (brief L76-85); {@code metadata} is typed by {@code type}. */
public record CreateTransactionRequest(
    @NotNull TransactionType type,
    @NotBlank @Size(max = 255) String externalId,
    @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
    @NotNull OffsetDateTime occurredAt,
    @NotNull @ValidMoneyAmount BigDecimal total,
    @NotNull List<@NotNull @Valid TaxLine> taxLines,
    @NotNull List<@NotNull @Valid FeeLine> feeLines,
    @NotNull
        @Valid
        @JsonTypeInfo(
            use = JsonTypeInfo.Id.NAME,
            include = JsonTypeInfo.As.EXTERNAL_PROPERTY,
            property = "type")
        TransactionMetadata metadata) {}
