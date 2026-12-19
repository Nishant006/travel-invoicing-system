package com.travel.invoicing.service;

import com.travel.invoicing.dto.request.InvoiceRequest;
import com.travel.invoicing.dto.response.InvoiceResponse;

public interface InvoiceService {

    InvoiceResponse create(InvoiceRequest request);

    InvoiceResponse get(String id);
}
