package com.athoyinls.reporting.api.dto;

import java.util.List;

public record SalesReportResponse(
        List<SalesReportItem> items
) {
}

