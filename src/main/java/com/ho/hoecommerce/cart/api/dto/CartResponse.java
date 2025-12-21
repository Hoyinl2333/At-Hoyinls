package com.ho.hoecommerce.cart.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        List<CartItem> items,
        BigDecimal totalAmount
) {
}

