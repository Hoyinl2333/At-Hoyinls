package com.ho.hoecommerce.catalog.api.dto;

import com.ho.hoecommerce.catalog.model.ProductStatus;
import java.math.BigDecimal;

public record ProductDetail(
        long id,
        String name,
        BigDecimal price,
        int stock,
        ProductStatus status,
        String description
) {
}

