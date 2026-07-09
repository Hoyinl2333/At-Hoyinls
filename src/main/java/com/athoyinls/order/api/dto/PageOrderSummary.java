package com.athoyinls.order.api.dto;

import java.util.List;

public record PageOrderSummary(
        List<OrderSummary> items,
        int page,
        int size,
        long total
) {
}

