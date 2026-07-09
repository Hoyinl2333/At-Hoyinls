package com.athoyinls.cart.api.dto;

import java.math.BigDecimal;

public record CartItem(
        long productId,
        String name,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineAmount
) {
}

