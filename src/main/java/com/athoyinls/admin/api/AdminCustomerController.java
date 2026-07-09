package com.athoyinls.admin.api;

import com.athoyinls.customer.api.dto.CustomerDetail;
import com.athoyinls.customer.api.dto.PageCustomerEvent;
import com.athoyinls.customer.api.dto.PageCustomerSummary;
import com.athoyinls.customer.model.CustomerEventType;
import com.athoyinls.customer.service.AdminCustomerService;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCustomerController {
    private final AdminCustomerService adminCustomerService;

    public AdminCustomerController(AdminCustomerService adminCustomerService) {
        this.adminCustomerService = adminCustomerService;
    }

    @GetMapping("/customers")
    public PageCustomerSummary list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort
    ) {
        return adminCustomerService.list(page, size, q, sort);
    }

    @GetMapping("/customers/{id}")
    public CustomerDetail get(@PathVariable long id) {
        return adminCustomerService.get(id);
    }

    @GetMapping("/customers/{id}/events")
    public PageCustomerEvent events(
            @PathVariable long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) CustomerEventType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return adminCustomerService.events(id, page, size, type, from, to);
    }
}

