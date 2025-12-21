package com.ho.hoecommerce.catalog.api;

import com.ho.hoecommerce.catalog.api.dto.PageProductSummary;
import com.ho.hoecommerce.catalog.api.dto.ProductDetail;
import com.ho.hoecommerce.catalog.service.ProductQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final ProductQueryService productQueryService;

    public CatalogController(ProductQueryService productQueryService) {
        this.productQueryService = productQueryService;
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
    public ProductDetail detail(@PathVariable long id) {
        return productQueryService.getForCustomer(id);
    }
}

