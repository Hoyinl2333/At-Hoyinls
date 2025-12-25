package com.ho.hoecommerce.cart.service;

import com.ho.hoecommerce.cart.api.dto.AddCartItemRequest;
import com.ho.hoecommerce.cart.api.dto.CartItem;
import com.ho.hoecommerce.cart.api.dto.CartResponse;
import com.ho.hoecommerce.cart.api.dto.UpdateCartItemRequest;
import com.ho.hoecommerce.cart.entity.CartItemEntity;
import com.ho.hoecommerce.cart.repo.CartItemRepository;
import com.ho.hoecommerce.catalog.entity.ProductEntity;
import com.ho.hoecommerce.catalog.repo.ProductRepository;
import com.ho.hoecommerce.common.api.ErrorCode;
import com.ho.hoecommerce.common.exception.BadRequestException;
import com.ho.hoecommerce.common.exception.ConflictException;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.customer.service.CustomerEventService;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CustomerEventService customerEventService;

    public CartService(
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            CustomerEventService customerEventService
    ) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.customerEventService = customerEventService;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(CurrentUser user) {
        List<CartItemEntity> items = cartItemRepository.findByUserId(user.id());
        if (items.isEmpty()) {
            return new CartResponse(List.of(), BigDecimal.ZERO);
        }

        Map<Long, ProductEntity> products = productRepository.findAllById(items.stream().map(CartItemEntity::getProductId).toList())
                .stream()
                .collect(java.util.stream.Collectors.toMap(ProductEntity::getId, Function.identity()));

        List<CartItem> dtoItems = items.stream()
                .map(i -> {
                    ProductEntity p = products.get(i.getProductId());
                    if (p == null) {
                        return null;
                    }
                    BigDecimal line = p.getPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
                    return new CartItem(p.getId(), p.getName(), p.getPrice(), i.getQuantity(), line);
                })
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparingLong(CartItem::productId))
                .toList();

        BigDecimal total = dtoItems.stream()
                .map(CartItem::lineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(dtoItems, total);
    }

    @Transactional
    public void add(CurrentUser user, AddCartItemRequest request) {
        ProductEntity product = productRepository.findById(request.productId())
                .orElseThrow(() -> new BadRequestException("productId invalid"));

        int maxAllowed = product.getStock();
        if (request.quantity() > maxAllowed) {
            throw new ConflictException(ErrorCode.BIZ_STOCK_NOT_ENOUGH, "stock not enough");
        }

        CartItemEntity item = cartItemRepository.findByUserIdAndProductId(user.id(), product.getId())
                .orElseGet(() -> {
                    CartItemEntity e = new CartItemEntity();
                    e.setUserId(user.id());
                    e.setProductId(product.getId());
                    e.setQuantity(0);
                    return e;
                });

        int nextQty = item.getQuantity() + request.quantity();
        if (nextQty > maxAllowed) {
            throw new ConflictException(ErrorCode.BIZ_STOCK_NOT_ENOUGH, "stock not enough");
        }
        item.setQuantity(nextQty);
        cartItemRepository.save(item);

        customerEventService.recordAddToCart(user, product.getId(), request.quantity());
    }

    @Transactional
    public void update(CurrentUser user, long productId, UpdateCartItemRequest request) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new BadRequestException("productId invalid"));

        if (request.quantity() > product.getStock()) {
            throw new ConflictException(ErrorCode.BIZ_STOCK_NOT_ENOUGH, "stock not enough");
        }

        CartItemEntity item = cartItemRepository.findByUserIdAndProductId(user.id(), productId)
                .orElseThrow(() -> new BadRequestException("cart item not found"));
        item.setQuantity(request.quantity());
        cartItemRepository.save(item);

        customerEventService.recordAddToCart(user, productId, request.quantity());
    }

    @Transactional
    public void delete(CurrentUser user, long productId) {
        cartItemRepository.deleteByUserIdAndProductId(user.id(), productId);
    }
}
