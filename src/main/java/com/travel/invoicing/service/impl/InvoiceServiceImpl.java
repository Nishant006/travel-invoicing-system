package com.travel.invoicing.service.impl;

import com.travel.invoicing.dto.request.InvoiceRequest;
import com.travel.invoicing.dto.response.InvoiceResponse;
import com.travel.invoicing.dto.response.InvoiceSummaryResponse;
import com.travel.invoicing.dto.response.PageResponse;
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
import org.springframework.data.domain.Window;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedSet;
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
        SequencedSet<String> currencies = lines.stream()
                .map(InvoiceLineEmbeddable::currency)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (currencies.size() > 1) {
            throw new CurrencyMismatchException(currencies);
        }
        return currencies.getFirst();
    }

    @Override
    @Transactional
    public InvoiceResponse create(InvoiceRequest request) {
        List<String> ids = request.ids();
        rejectRepeatedIds(ids);
        List<InvoiceLineEmbeddable> lines = snapshot(ids);
        String currency = sharedCurrency(lines);
        InvoiceEntity invoice = new InvoiceEntity(currency, calculator.grandTotal(lines), lines);
        return toResponse(invoiceRepository.saveAndFlush(invoice));
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public InvoiceResponse get(String id) {
        return invoiceRepository
                .findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(INVOICE, id));
    }

    @Override
    @Transactional
    public InvoiceResponse update(String id, InvoiceRequest request) {
        List<String> ids = request.ids();
        rejectRepeatedIds(ids);
        InvoiceEntity invoice = lock(id);
        List<InvoiceLineEmbeddable> lines = snapshot(ids);
        String currency = sharedCurrency(lines);
        invoice.replaceSnapshot(currency, calculator.grandTotal(lines), lines);
        invoiceRepository.flush();
        return toResponse(invoice);
    }

    @Override
    @Transactional
    public void delete(String id) {
        invoiceRepository.delete(lock(id));
        invoiceRepository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceSummaryResponse> list(int limit, int offset) {
        Window<InvoiceEntity> page = invoiceRepository.findPage(offset, limit);
        return new PageResponse<>(
                page.getContent().stream().map(mapper::toSummary).toList(), limit, offset, page.hasNext());
    }

    private InvoiceEntity lock(String id) {
        return invoiceRepository.findForUpdateById(id).orElseThrow(() -> new ResourceNotFoundException(INVOICE, id));
    }

    private InvoiceResponse toResponse(InvoiceEntity invoice) {
        List<InvoiceLineEmbeddable> lines = invoice.getLines();
        return mapper.toResponse(
                invoice,
                calculator.taxRollup(lines),
                calculator.feeRollup(lines),
                calculator.totals(lines, invoice.getGrandTotal()));
    }

    private List<InvoiceLineEmbeddable> snapshot(List<String> ids) {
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
