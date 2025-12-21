package com.ho.hoecommerce.catalog.api.dto;

import java.util.List;

public record PageProductSummary(
        List<ProductSummary> items,
        int page,
        int size,
        long total
) {
}

