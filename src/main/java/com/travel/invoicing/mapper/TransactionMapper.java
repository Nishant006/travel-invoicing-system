package com.travel.invoicing.mapper;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.request.FeeLineRequest;
import com.travel.invoicing.dto.request.TaxLineRequest;
import com.travel.invoicing.dto.request.UpdateTransactionRequest;
import com.travel.invoicing.dto.request.metadata.TransactionMetadata;
import com.travel.invoicing.dto.response.FeeLineResponse;
import com.travel.invoicing.dto.response.TaxLineResponse;
import com.travel.invoicing.dto.response.TransactionResponse;
import com.travel.invoicing.dto.response.TransactionSummaryResponse;
import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.exception.InvalidMetadataException;
import com.travel.invoicing.model.TransactionType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.JsonNode;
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

    private static List<TaxLineEmbeddable> toTaxLineEmbeddables(List<TaxLineRequest> lines) {
        return lines.stream()
                .map(line -> new TaxLineEmbeddable(line.name(), line.rate(), toMoneyScale(line.amount())))
                .toList();
    }

    private static List<FeeLineEmbeddable> toFeeLineEmbeddables(List<FeeLineRequest> lines) {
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

    public TransactionMetadata toMetadata(TransactionType type, JsonNode metadata) {
        try {
            return jsonMapper.treeToValue(metadata, TransactionMetadata.typeFor(type));
        } catch (DatabindException ex) {
            throw new InvalidMetadataException(ex);
        }
    }

    public void applyUpdate(TransactionEntity entity, UpdateTransactionRequest request, TransactionMetadata metadata) {
        if (request.occurredAt() != null) {
            entity.setOccurredAt(request.occurredAt().toInstant());
        }
        if (request.total() != null) {
            entity.setTotal(toMoneyScale(request.total()));
        }
        if (request.taxLines() != null) {
            entity.replaceTaxLines(toTaxLineEmbeddables(request.taxLines()));
        }
        if (request.feeLines() != null) {
            entity.replaceFeeLines(toFeeLineEmbeddables(request.feeLines()));
        }
        if (metadata != null) {
            entity.setMetadata(jsonMapper.writeValueAsString(metadata));
        }
    }

    public TransactionSummaryResponse toSummary(TransactionEntity entity) {
        return new TransactionSummaryResponse(
                entity.getId(),
                entity.getType(),
                entity.getExternalId(),
                entity.getCurrency(),
                entity.getOccurredAt(),
                entity.getTotal(),
                entity.getCreatedAt());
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
                        .map(line -> new TaxLineResponse(line.name(), line.rate(), line.amount()))
                        .toList(),
                entity.getFeeLines().stream()
                        .map(line -> new FeeLineResponse(line.name(), line.amount()))
                        .toList(),
                jsonMapper.readTree(entity.getMetadata()),
                entity.getCreatedAt());
    }
}
