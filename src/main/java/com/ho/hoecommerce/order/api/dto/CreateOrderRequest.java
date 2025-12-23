package com.ho.hoecommerce.order.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotNull Long addressId,
        @Size(max = 200) String remark
) {
}
