package com.ho.hoecommerce.catalog.api;

import com.ho.hoecommerce.catalog.api.dto.PageProductSummary;
import com.ho.hoecommerce.catalog.api.dto.ProductDetail;
import com.ho.hoecommerce.catalog.service.ProductQueryService;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.customer.service.CustomerEventService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final ProductQueryService productQueryService;
    private final CustomerEventService customerEventService;

    public CatalogController(ProductQueryService productQueryService, CustomerEventService customerEventService) {
        this.productQueryService = productQueryService;
        this.customerEventService = customerEventService;
    }

    @GetMapping("/products")
    public PageProductSummary list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort
    ) {
        return productQueryService.listForCustomer(page, size, q, sort);
    }

    @GetMapping("/products/{id}")
    public ProductDetail detail(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        ProductDetail detail = productQueryService.getForCustomer(id);
        if (jwt != null) {
            customerEventService.recordProductView(CurrentUser.from(jwt), id);
        }
        return detail;
    }
}
