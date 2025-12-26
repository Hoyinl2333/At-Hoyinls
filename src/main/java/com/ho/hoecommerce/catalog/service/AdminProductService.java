package com.ho.hoecommerce.catalog.service;

import com.ho.hoecommerce.catalog.api.dto.PageProductSummary;
import com.ho.hoecommerce.catalog.api.dto.UpsertProductRequest;
import com.ho.hoecommerce.catalog.entity.ProductEntity;
import com.ho.hoecommerce.catalog.model.ProductStatus;
import com.ho.hoecommerce.catalog.repo.ProductRepository;
import com.ho.hoecommerce.cart.repo.CartItemRepository;
import com.ho.hoecommerce.common.exception.NotFoundException;
import com.ho.hoecommerce.common.paging.PageableFactory;
import java.time.Instant;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminProductService {
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "price", "price",
            "stock", "stock",
            "id", "id",
            "createdAt", "createdAt"
    );

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;

    public AdminProductService(ProductRepository productRepository, CartItemRepository cartItemRepository) {
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
    }

    @Transactional(readOnly = true)
    public PageProductSummary list(int page, int size, String q, String sort, ProductStatus status) {
        Pageable pageable = PageableFactory.of(page, size, sort, SORT_FIELDS);
        Page<ProductEntity> products;
        if (q == null || q.isBlank()) {
            products = (status == null) ? productRepository.findAll(pageable) : productRepository.findByStatus(status, pageable);
        } else {
            products = (status == null)
                    ? productRepository.findByNameContainingIgnoreCase(q, pageable)
                    : productRepository.findByStatusAndNameContainingIgnoreCase(status, q, pageable);
        }
        return ProductQueryService.toPageProductSummary(products, page, size);
    }

    @Transactional
    public void create(UpsertProductRequest request) {
        ProductEntity p = new ProductEntity();
        apply(p, request);
        p.setDescription(request.description());
        Instant now = Instant.now();
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        productRepository.save(p);
    }

    @Transactional
    public void update(long id, UpsertProductRequest request) {
        ProductEntity p = productRepository.findById(id).orElseThrow(() -> new NotFoundException("product not found"));
        apply(p, request);
        if (request.description() != null) {
            p.setDescription(request.description());
        }
        productRepository.save(p);
    }

    @Transactional
    public void delete(long id) {
        if (!productRepository.existsById(id)) {
            throw new NotFoundException("product not found");
        }
        cartItemRepository.deleteByProductId(id);
        productRepository.deleteById(id);
    }

    private static void apply(ProductEntity p, UpsertProductRequest request) {
        p.setName(request.name());
        p.setPrice(request.price());
        p.setStock(request.stock());
        p.setStatus(request.status());
        p.setImageUrl(request.imageUrl());
        p.setTagsJson(ProductTagsCodec.encode(request.tags()));
    }
}
