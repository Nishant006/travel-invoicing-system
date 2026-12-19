package com.travel.invoicing.service;

import com.travel.invoicing.dto.request.InvoiceRequest;
import com.travel.invoicing.dto.response.InvoiceResponse;
import com.travel.invoicing.dto.response.InvoiceSummaryResponse;
import com.travel.invoicing.dto.response.PageResponse;

public interface InvoiceService {

    InvoiceResponse create(InvoiceRequest request);

    InvoiceResponse get(String id);

    InvoiceResponse update(String id, InvoiceRequest request);

    void delete(String id);

    PageResponse<InvoiceSummaryResponse> list(int limit, int offset);
}
