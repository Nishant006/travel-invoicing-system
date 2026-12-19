package com.travel.invoicing.service;

import com.travel.invoicing.dto.request.CreateInvoiceRequest;
import com.travel.invoicing.dto.response.InvoiceResponse;

public interface InvoiceService {

    InvoiceResponse create(CreateInvoiceRequest request);

    InvoiceResponse get(String id);
}
