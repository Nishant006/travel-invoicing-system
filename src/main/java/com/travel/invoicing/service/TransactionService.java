package com.travel.invoicing.service;

import com.travel.invoicing.dto.request.CreateTransactionRequest;
import com.travel.invoicing.dto.response.TransactionResponse;

public interface TransactionService {

    TransactionResponse create(CreateTransactionRequest request);

    TransactionResponse get(String id);
}
