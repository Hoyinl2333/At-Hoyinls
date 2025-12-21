package com.ho.hoecommerce.admin.api;

import com.ho.hoecommerce.reporting.api.dto.SalesReportResponse;
import com.ho.hoecommerce.reporting.service.SalesReportService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminReportingController {
    private final SalesReportService salesReportService;

    public AdminReportingController(SalesReportService salesReportService) {
        this.salesReportService = salesReportService;
    }

    @GetMapping("/reports/sales")
    public SalesReportResponse report(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false, defaultValue = "day") String groupBy,
            @RequestParam(required = false, defaultValue = "10") int topN
    ) {
        return salesReportService.report(from, to, groupBy);
    }
}

