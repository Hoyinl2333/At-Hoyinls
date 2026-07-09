package com.athoyinls.order.api.dto;

import com.athoyinls.order.model.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record OrderSummary(
        String orderNo,
        OrderStatus status,
        BigDecimal payAmount,
        Instant createdAt,
        Instant paidAt,
        Instant shippedAt,
        Instant completedAt,
        Instant canceledAt
) {
}
