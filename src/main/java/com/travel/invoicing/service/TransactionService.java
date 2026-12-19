package com.travel.invoicing.service;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.request.UpdateTransactionRequest;
import com.travel.invoicing.dto.response.PageResponse;
import com.travel.invoicing.dto.response.TransactionResponse;
import com.travel.invoicing.dto.response.TransactionSummaryResponse;
import org.springframework.validation.BindException;

public interface TransactionService {

    TransactionResponse create(CreateTransactionRequest request);

    TransactionResponse get(String id);

    TransactionResponse update(String id, UpdateTransactionRequest request) throws BindException;

    void delete(String id);

    PageResponse<TransactionSummaryResponse> list(int limit, int offset);
}
