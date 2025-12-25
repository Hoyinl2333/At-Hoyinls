package com.ho.hoecommerce.catalog.api.dto;

import com.ho.hoecommerce.catalog.model.ProductStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

public record ProductDetail(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal price,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        int stock,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        ProductStatus status,
        @Schema(nullable = true)
        String imageUrl,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> tags,
        @Schema(nullable = true)
        String description
) {
}
