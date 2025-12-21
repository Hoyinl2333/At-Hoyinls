package com.ho.hoecommerce.admin.api;

import com.ho.hoecommerce.catalog.api.dto.PageProductSummary;
import com.ho.hoecommerce.catalog.api.dto.UpsertProductRequest;
import com.ho.hoecommerce.catalog.model.ProductStatus;
import com.ho.hoecommerce.catalog.service.AdminProductService;
import com.ho.hoecommerce.common.api.ApiResponse;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminProductController {
    private final AdminProductService adminProductService;

    public AdminProductController(AdminProductService adminProductService) {
        this.adminProductService = adminProductService;
    }

    @GetMapping("/products")
    public PageProductSummary list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) ProductStatus status
    ) {
        return adminProductService.list(page, size, q, sort, status);
    }

    @PostMapping("/products")
    public ResponseEntity<ApiResponse<Void>> create(@Valid @RequestBody UpsertProductRequest request) {
        adminProductService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null));
    }

    @PutMapping("/products/{id}")
    public ApiResponse<Void> update(@PathVariable long id, @Valid @RequestBody UpsertProductRequest request) {
        adminProductService.update(id, request);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }

    @DeleteMapping("/products/{id}")
    public ApiResponse<Void> delete(@PathVariable long id) {
        adminProductService.delete(id);
        return ApiResponse.ok(TraceIdContext.currentTraceIdOrNull(), null);
    }
}

