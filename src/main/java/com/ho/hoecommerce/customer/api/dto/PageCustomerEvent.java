package com.ho.hoecommerce.customer.api.dto;

import java.util.List;

public record PageCustomerEvent(
        List<CustomerEventDto> items,
        int page,
        int size,
        long total
) {
}

