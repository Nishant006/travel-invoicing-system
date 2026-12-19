package com.travel.invoicing.mapper;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.response.TransactionResponse;
import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.model.FeeLine;
import com.travel.invoicing.model.TaxLine;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class TransactionMapper {

    private static final int MONEY_SCALE = 2;

    private final JsonMapper jsonMapper;

    public TransactionMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    private static List<TaxLineEmbeddable> toTaxLineEmbeddables(List<TaxLine> lines) {
        return lines.stream()
                .map(line -> new TaxLineEmbeddable(line.name(), line.rate(), toMoneyScale(line.amount())))
                .toList();
    }

    private static List<FeeLineEmbeddable> toFeeLineEmbeddables(List<FeeLine> lines) {
        return lines.stream()
                .map(line -> new FeeLineEmbeddable(line.name(), toMoneyScale(line.amount())))
                .toList();
    }

    private static BigDecimal toMoneyScale(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
    }

    public TransactionEntity toNewEntity(String id, CreateTransactionRequest request) {
        TransactionEntity entity = new TransactionEntity(id, request.externalId(), request.type(), request.currency());
        entity.setOccurredAt(request.occurredAt().toInstant());
        entity.setTotal(toMoneyScale(request.total()));
        entity.setMetadata(jsonMapper.writeValueAsString(request.metadata()));
        entity.replaceTaxLines(toTaxLineEmbeddables(request.taxLines()));
        entity.replaceFeeLines(toFeeLineEmbeddables(request.feeLines()));
        return entity;
    }

    public TransactionResponse toResponse(TransactionEntity entity) {
        return new TransactionResponse(
                entity.getId(),
                entity.getType(),
                entity.getExternalId(),
                entity.getCurrency(),
                entity.getOccurredAt(),
                entity.getTotal(),
                entity.getTaxLines().stream()
                        .map(line -> new TaxLine(line.name(), line.rate(), line.amount()))
                        .toList(),
                entity.getFeeLines().stream()
                        .map(line -> new FeeLine(line.name(), line.amount()))
                        .toList(),
                jsonMapper.readTree(entity.getMetadata()),
                entity.getCreatedAt());
    }
}
