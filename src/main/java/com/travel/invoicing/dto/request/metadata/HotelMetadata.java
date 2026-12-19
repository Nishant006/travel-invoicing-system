package com.travel.invoicing.dto.request.metadata;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.travel.invoicing.validation.ValidMoneyAmount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelMetadata(
        @NotBlank String name,
        @NotNull @Valid HotelAddress address,
        @NotNull LocalDate checkIn,
        @NotNull LocalDate checkOut,
        @NotNull Integer nights,
        @NotNull @ValidMoneyAmount BigDecimal roomRatePerNight,
        List<@NotNull @Valid HotelExtraCharge> extras,
        @JsonAnySetter @JsonAnyGetter Map<String, Object> additionalProperties)
        implements TransactionMetadata {

    public HotelMetadata {
        additionalProperties = Objects.requireNonNullElseGet(additionalProperties, LinkedHashMap::new);
    }

    @JsonIgnore
    @AssertTrue(message = "check_out must be after check_in")
    public boolean isCheckOutAfterCheckIn() {
        return checkIn == null || checkOut == null || checkOut.isAfter(checkIn);
    }
}
