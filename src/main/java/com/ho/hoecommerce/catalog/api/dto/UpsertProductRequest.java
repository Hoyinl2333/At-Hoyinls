package com.ho.hoecommerce.catalog.api.dto;

import com.ho.hoecommerce.catalog.model.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpsertProductRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @DecimalMin("0") BigDecimal price,
        @Min(0) int stock,
        @NotNull ProductStatus status,
        String description
) {
}
