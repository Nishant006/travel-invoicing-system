package com.travel.invoicing.service.impl;

import com.travel.invoicing.dto.request.CreateInvoiceRequest;
import com.travel.invoicing.dto.response.InvoiceResponse;
import com.travel.invoicing.entity.InvoiceEntity;
import com.travel.invoicing.entity.InvoiceLineEmbeddable;
import com.travel.invoicing.entity.TransactionEntity;
import com.travel.invoicing.exception.CurrencyMismatchException;
import com.travel.invoicing.exception.DuplicateInvoiceTransactionException;
import com.travel.invoicing.exception.ResourceNotFoundException;
import com.travel.invoicing.mapper.InvoiceMapper;
import com.travel.invoicing.repository.InvoiceRepository;
import com.travel.invoicing.repository.TransactionRepository;
import com.travel.invoicing.service.InvoiceCalculator;
import com.travel.invoicing.service.InvoiceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private static final String INVOICE = "Invoice";
    private static final String TRANSACTION = "Transaction";

    private final InvoiceRepository invoiceRepository;
    private final TransactionRepository transactionRepository;
    private final InvoiceCalculator calculator;
    private final InvoiceMapper mapper;

    public InvoiceServiceImpl(
            InvoiceRepository invoiceRepository,
            TransactionRepository transactionRepository,
            InvoiceCalculator calculator,
            InvoiceMapper mapper) {
        this.invoiceRepository = invoiceRepository;
        this.transactionRepository = transactionRepository;
        this.calculator = calculator;
        this.mapper = mapper;
    }

    private static void rejectRepeatedIds(List<String> ids) {
        Set<String> seen = new HashSet<>();
        for (String id : ids) {
            if (!seen.add(id)) {
                throw new DuplicateInvoiceTransactionException(id);
            }
        }
    }

    private static String sharedCurrency(List<InvoiceLineEmbeddable> lines) {
        Set<String> currencies = lines.stream()
                .map(InvoiceLineEmbeddable::currency)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (currencies.size() > 1) {
            throw new CurrencyMismatchException(currencies);
        }
        return currencies.iterator().next();
    }

    @Override
    @Transactional
    public InvoiceResponse create(CreateInvoiceRequest request) {
        List<InvoiceLineEmbeddable> lines = snapshot(request.ids());
        String currency = sharedCurrency(lines);
        InvoiceEntity invoice = new InvoiceEntity(currency, calculator.grandTotal(lines), lines);
        return mapper.toResponse(invoiceRepository.saveAndFlush(invoice));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse get(String id) {
        return invoiceRepository
                .findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(INVOICE, id));
    }

    private List<InvoiceLineEmbeddable> snapshot(List<String> ids) {
        rejectRepeatedIds(ids);
        Map<String, TransactionEntity> locked = transactionRepository.findForUpdateByIdInOrderByIdAsc(ids).stream()
                .collect(Collectors.toMap(TransactionEntity::getId, Function.identity()));
        return ids.stream()
                .map(id -> {
                    TransactionEntity transaction = locked.get(id);
                    if (transaction == null) {
                        throw new ResourceNotFoundException(TRANSACTION, id);
                    }
                    return InvoiceLineEmbeddable.snapshotOf(transaction);
                })
                .toList();
    }
}
