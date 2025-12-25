package com.ho.hoecommerce.customer.api.dto;

import java.time.Instant;
import java.util.List;

public record CustomerSummary(
        long id,
        String email,
        List<String> roles,
        Instant lastActiveAt
) {
}

