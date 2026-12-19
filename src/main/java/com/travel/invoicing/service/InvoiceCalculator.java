package com.travel.invoicing.service;

import com.travel.invoicing.entity.FeeLineEmbeddable;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
import com.travel.invoicing.entity.TaxLineEmbeddable;
import com.travel.invoicing.exception.InvoiceTotalOutOfRangeException;
import com.travel.invoicing.model.TransactionType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class InvoiceCalculator {

    public static final String GRAND_TOTAL = "grand_total";

    static final BigDecimal MAX_TOTAL = new BigDecimal("99999999999999999.99");

    private static final String FEE_KIND = "fee_kind";

    private final JsonMapper jsonMapper;

    public InvoiceCalculator(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public BigDecimal grandTotal(List<InvoiceLineEmbeddable> lines) {
        BigDecimal grandTotal =
                lines.stream().map(InvoiceLineEmbeddable::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (grandTotal.compareTo(MAX_TOTAL) > 0) {
            throw new InvoiceTotalOutOfRangeException();
        }
        return grandTotal;
    }

    public List<TaxLineEmbeddable> taxRollup(List<InvoiceLineEmbeddable> lines) {
        Map<TaxGroup, BigDecimal> amounts = new LinkedHashMap<>();
        lines.stream()
                .flatMap(line -> line.taxLines().stream())
                .forEach(tax -> amounts.merge(TaxGroup.of(tax), tax.amount(), BigDecimal::add));
        return amounts.entrySet().stream()
                .map(group -> new TaxLineEmbeddable(
                        group.getKey().name(), group.getKey().rate(), group.getValue()))
                .toList();
    }

    public List<FeeLineEmbeddable> feeRollup(List<InvoiceLineEmbeddable> lines) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        lines.stream()
                .flatMap(line -> line.feeLines().stream())
                .forEach(fee -> amounts.merge(fee.name(), fee.amount(), BigDecimal::add));
        return amounts.entrySet().stream()
                .map(group -> new FeeLineEmbeddable(group.getKey(), group.getValue()))
                .toList();
    }

    public Map<String, BigDecimal> totals(List<InvoiceLineEmbeddable> lines, BigDecimal grandTotal) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (TransactionType type : List.of(TransactionType.FLIGHT, TransactionType.HOTEL, TransactionType.RAIL)) {
            lines.stream()
                    .filter(line -> line.type() == type)
                    .forEach(line -> totals.merge(type.value(), line.total(), BigDecimal::add));
        }
        lines.stream()
                .filter(line -> line.type() == TransactionType.NAVAN_FEE)
                .forEach(line -> totals.merge(feeKind(line), line.total(), BigDecimal::add));
        totals.put(GRAND_TOTAL, grandTotal);
        return totals;
    }

    private String feeKind(InvoiceLineEmbeddable line) {
        return jsonMapper.readTree(line.metadata()).path(FEE_KIND).asString();
    }

    private record TaxGroup(String name, BigDecimal rate) {

        static TaxGroup of(TaxLineEmbeddable tax) {
            return new TaxGroup(
                    tax.name(), tax.rate() == null ? null : tax.rate().stripTrailingZeros());
        }
    }
}
