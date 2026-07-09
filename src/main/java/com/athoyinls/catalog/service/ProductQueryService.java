package com.athoyinls.catalog.service;

import com.athoyinls.catalog.api.dto.PageProductSummary;
import com.athoyinls.catalog.api.dto.ProductDetail;
import com.athoyinls.catalog.api.dto.ProductSummary;
import com.athoyinls.catalog.entity.ProductEntity;
import com.athoyinls.catalog.model.ProductStatus;
import com.athoyinls.catalog.repo.ProductRepository;
import com.athoyinls.common.exception.NotFoundException;
import com.athoyinls.common.paging.PageableFactory;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductQueryService {
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "price", "price",
            "stock", "stock",
            "id", "id",
            "createdAt", "createdAt"
    );

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PageProductSummary listForCustomer(int page, int size, String q, String sort) {
        Pageable pageable = PageableFactory.of(page, size, sort, SORT_FIELDS);
        Page<ProductEntity> products = (q == null || q.isBlank())
                ? productRepository.findByStatus(ProductStatus.ON_SALE, pageable)
                : productRepository.findByStatusAndNameContainingIgnoreCase(ProductStatus.ON_SALE, q, pageable);
        return toPageProductSummary(products, page, size);
    }

    @Transactional(readOnly = true)
    public ProductDetail getForCustomer(long id) {
        ProductEntity product = productRepository.findById(id)
                .filter(p -> p.getStatus() == ProductStatus.ON_SALE)
                .orElseThrow(() -> new NotFoundException("product not found"));
        return new ProductDetail(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getStock(),
                product.getStatus(),
                product.getImageUrl(),
                ProductTagsCodec.decode(product.getTagsJson()),
                product.getDescription()
        );
    }

    static PageProductSummary toPageProductSummary(Page<ProductEntity> pageData, int page, int size) {
        return new PageProductSummary(
                pageData.getContent().stream().map(ProductQueryService::toProductSummary).toList(),
                page,
                size,
                pageData.getTotalElements()
        );
    }

    static ProductSummary toProductSummary(ProductEntity p) {
        return new ProductSummary(
                p.getId(),
                p.getName(),
                p.getPrice(),
                p.getStock(),
                p.getStatus(),
                p.getImageUrl(),
                ProductTagsCodec.decode(p.getTagsJson())
        );
    }
}
