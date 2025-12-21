package com.ho.hoecommerce.reporting.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SalesReportItem(
        LocalDate date,
        long orderCount,
        BigDecimal salesAmount
) {
}

