package com.ho.hoecommerce.order.api.dto;

import com.ho.hoecommerce.order.model.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDetail(
        String orderNo,
        OrderStatus status,
        BigDecimal payAmount,
        Instant createdAt,
        Instant paidAt,
        Instant shippedAt,
        Instant completedAt,
        Instant canceledAt,
        List<OrderItemSnapshot> items,
        OrderAddressSnapshot shippingAddress,
        String remark
) {
}
