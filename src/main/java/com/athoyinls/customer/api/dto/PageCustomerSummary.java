package com.athoyinls.customer.api.dto;

import java.util.List;

public record PageCustomerSummary(
        List<CustomerSummary> items,
        int page,
        int size,
        long total
) {
}

