package com.ho.hoecommerce.reporting.api.dto;

import java.util.List;

public record SalesReportResponse(
        List<SalesReportItem> items
) {
}

