package com.travel.invoicing.mapper;

import com.travel.invoicing.dto.response.FeeLineResponse;
import com.travel.invoicing.dto.response.TaxLineResponse;
import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;

import java.util.List;

final class LineItemMapper {

    private LineItemMapper() {}

    static List<TaxLineResponse> toTaxLineResponses(List<TaxLineEmbeddable> lines) {
        return lines.stream()
                .map(line -> new TaxLineResponse(line.name(), line.rate(), line.amount()))
                .toList();
    }

    static List<FeeLineResponse> toFeeLineResponses(List<FeeLineEmbeddable> lines) {
        return lines.stream()
                .map(line -> new FeeLineResponse(line.name(), line.amount()))
                .toList();
    }
}
