package com.ho.hoecommerce.customer.api.dto;

import com.ho.hoecommerce.customer.model.CustomerEventType;
import java.time.Instant;

public record CustomerEventDto(
        long id,
        CustomerEventType eventType,
        Instant createdAt,
        Long productId,
        String orderNo,
        String paymentNo,
        Integer quantity
) {
}

