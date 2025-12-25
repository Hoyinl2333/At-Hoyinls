package com.ho.hoecommerce.customer.api.dto;

import java.time.Instant;
import java.util.List;

public record CustomerDetail(
        long id,
        String email,
        List<String> roles,
        long orderCount,
        Instant lastActiveAt
) {
}

