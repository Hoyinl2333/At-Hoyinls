package com.ho.hoecommerce.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.outbox")
public record OutboxProperties(
        boolean enabled,
        int batchSize,
        long fixedDelayMs,
        int maxRetries
) {
}

