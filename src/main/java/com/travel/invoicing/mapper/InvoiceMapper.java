package com.travel.invoicing.mapper;

import com.travel.invoicing.dto.response.InvoiceLineResponse;
import com.travel.invoicing.dto.response.InvoiceResponse;
import com.travel.invoicing.dto.response.InvoiceSummaryResponse;
import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class InvoiceMapper {

    private final JsonMapper jsonMapper;

    public InvoiceMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public InvoiceResponse toResponse(
            InvoiceEntity invoice,
            List<TaxLineEmbeddable> taxRollup,
            List<FeeLineEmbeddable> feeRollup,
            Map<String, BigDecimal> totals) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getCurrency(),
                invoice.getCreatedAt(),
                invoice.getLines().stream().map(this::toLineResponse).toList(),
                LineItemMapper.toTaxLineResponses(taxRollup),
                LineItemMapper.toFeeLineResponses(feeRollup),
                totals);
    }

    public InvoiceSummaryResponse toSummary(InvoiceEntity invoice) {
        return new InvoiceSummaryResponse(
                invoice.getId(), invoice.getCurrency(), invoice.getGrandTotal(), invoice.getCreatedAt());
    }

    private InvoiceLineResponse toLineResponse(InvoiceLineEmbeddable line) {
        return new InvoiceLineResponse(
                line.transactionId(),
                line.type(),
                line.externalId(),
                line.currency(),
                line.occurredAt(),
                line.total(),
                LineItemMapper.toTaxLineResponses(line.taxLines()),
                LineItemMapper.toFeeLineResponses(line.feeLines()),
                jsonMapper.readTree(line.metadata()));
    }
}
