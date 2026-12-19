package com.travel.invoicing.mapper;

import com.travel.invoicing.dto.response.InvoiceLineResponse;
import com.travel.invoicing.dto.response.InvoiceResponse;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
import com.travel.invoicing.service.InvoiceCalculator;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Component
public class InvoiceMapper {

    private final InvoiceCalculator calculator;
    private final JsonMapper jsonMapper;

    public InvoiceMapper(InvoiceCalculator calculator, JsonMapper jsonMapper) {
        this.calculator = calculator;
        this.jsonMapper = jsonMapper;
    }

    public InvoiceResponse toResponse(InvoiceEntity invoice) {
        List<InvoiceLineEmbeddable> lines = invoice.getLines();
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getCurrency(),
                invoice.getCreatedAt(),
                lines.stream().map(this::toLineResponse).toList(),
                LineItemMapper.toTaxLineResponses(calculator.taxRollup(lines)),
                LineItemMapper.toFeeLineResponses(calculator.feeRollup(lines)),
                calculator.totals(lines, invoice.getGrandTotal()));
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
