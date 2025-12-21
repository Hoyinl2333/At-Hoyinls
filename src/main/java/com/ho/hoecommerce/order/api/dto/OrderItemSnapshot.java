package com.ho.hoecommerce.order.api.dto;

import java.math.BigDecimal;

public record OrderItemSnapshot(
        long productId,
        String productName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineAmount
) {
}

