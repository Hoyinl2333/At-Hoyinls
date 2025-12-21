package com.ho.hoecommerce.order.api.dto;

import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @Size(max = 200) String remark
) {
}

