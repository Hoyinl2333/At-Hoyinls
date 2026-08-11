package com.athoyinls.order.service;

import com.athoyinls.address.entity.AddressEntity;
import com.athoyinls.address.repo.AddressRepository;
import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.cart.entity.CartItemEntity;
import com.athoyinls.cart.repo.CartItemRepository;
import com.athoyinls.catalog.entity.ProductEntity;
import com.athoyinls.catalog.model.ProductStatus;
import com.athoyinls.catalog.repo.ProductRepository;
import com.athoyinls.common.api.ErrorCode;
import com.athoyinls.common.exception.BadRequestException;
import com.athoyinls.common.exception.ConflictException;
import com.athoyinls.common.exception.ForbiddenException;
import com.athoyinls.common.exception.NotFoundException;
import com.athoyinls.common.id.NoGenerator;
import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.order.api.dto.CreateOrderRequest;
import com.athoyinls.order.api.dto.OrderAddressSnapshot;
import com.athoyinls.order.api.dto.OrderDetail;
import com.athoyinls.order.api.dto.OrderItemSnapshot;
import com.athoyinls.order.api.dto.OrderSummary;
import com.athoyinls.order.api.dto.PageOrderSummary;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.entity.OrderItemEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderItemRepository;
import com.athoyinls.order.repo.OrderRepository;
import com.athoyinls.customer.service.CustomerEventService;
import com.athoyinls.notification.service.EmailOutboxService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    public record CreateOrderResult(boolean created, OrderSummary order) {
    }

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final AddressRepository addressRepository;
    private final CustomerEventService customerEventService;
    private final UserRepository userRepository;
    private final EmailOutboxService emailOutboxService;

    public OrderService(
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            AddressRepository addressRepository,
            CustomerEventService customerEventService,
            UserRepository userRepository,
            EmailOutboxService emailOutboxService
    ) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.addressRepository = addressRepository;
        this.customerEventService = customerEventService;
        this.userRepository = userRepository;
        this.emailOutboxService = emailOutboxService;
    }

    @Transactional
    public CreateOrderResult createFromCart(CurrentUser user, String idempotencyKey, CreateOrderRequest request) {
        if (request.addressId() == null) {
            throw new BadRequestException("addressId required");
        }

        OrderEntity existing = orderRepository.findByUserIdAndIdempotencyKey(user.id(), idempotencyKey).orElse(null);
        if (existing != null) {
            if (existing.getAddressId() != null && existing.getAddressId() != request.addressId()) {
                throw new ConflictException(ErrorCode.BIZ_IDEMPOTENCY_CONFLICT, "idempotency key conflict");
            }
            return new CreateOrderResult(false, toSummary(existing));
        }

        try {
            CreateOrderResult result = doCreateFromCart(user, idempotencyKey, request.addressId(), request.remark());
            if (result.created()) {
                customerEventService.recordOrderCreated(user, result.order().orderNo());
            }
            return result;
        } catch (DataIntegrityViolationException ex) {
            OrderEntity byKey = orderRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
            if (byKey == null) {
                throw ex;
            }
            if (byKey.getUserId() != user.id()) {
                throw new ConflictException(ErrorCode.BIZ_IDEMPOTENCY_CONFLICT, "idempotency key conflict");
            }
            if (byKey.getAddressId() != null && byKey.getAddressId() != request.addressId()) {
                throw new ConflictException(ErrorCode.BIZ_IDEMPOTENCY_CONFLICT, "idempotency key conflict");
            }
            return new CreateOrderResult(false, toSummary(byKey));
        }
    }

    private CreateOrderResult doCreateFromCart(CurrentUser user, String idempotencyKey, long addressId, String remark) {
        AddressEntity address = addressRepository.findById(addressId)
                .orElseThrow(() -> new BadRequestException("addressId invalid"));
        if (address.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }

        List<CartItemEntity> cartItems = cartItemRepository.findByUserId(user.id());
        if (cartItems.isEmpty()) {
            throw new BadRequestException("cart is empty");
        }
        List<CartItemEntity> sortedCartItems = cartItems.stream()
                .sorted(Comparator.comparingLong(CartItemEntity::getProductId))
                .toList();

        Map<Long, ProductEntity> products = productRepository.findAllById(sortedCartItems.stream().map(CartItemEntity::getProductId).toList())
                .stream()
                .collect(java.util.stream.Collectors.toMap(ProductEntity::getId, Function.identity()));

        for (CartItemEntity ci : sortedCartItems) {
            ProductEntity p = products.get(ci.getProductId());
            if (p == null || p.getStatus() != ProductStatus.ON_SALE) {
                throw new ConflictException(ErrorCode.BIZ_STOCK_NOT_ENOUGH, "stock not enough");
            }
            int updated = productRepository.decreaseStock(p.getId(), ci.getQuantity());
            if (updated != 1) {
                throw new ConflictException(ErrorCode.BIZ_STOCK_NOT_ENOUGH, "stock not enough");
            }
        }

        BigDecimal total = sortedCartItems.stream()
                .map(ci -> {
                    ProductEntity p = products.get(ci.getProductId());
                    return p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        OrderEntity order = new OrderEntity();
        order.setOrderNo(NoGenerator.orderNo());
        order.setUserId(user.id());
        order.setStatus(OrderStatus.CREATED);
        order.setTotalAmount(total);
        order.setPayAmount(total);
        order.setIdempotencyKey(idempotencyKey);
        order.setAddressId(address.getId());
        order.setShippingReceiverName(address.getReceiverName());
        order.setShippingReceiverPhone(address.getReceiverPhone());
        order.setShippingProvince(address.getProvince());
        order.setShippingCity(address.getCity());
        order.setShippingDistrict(address.getDistrict());
        order.setShippingDetail(address.getDetail());
        order.setShippingPostalCode(address.getPostalCode());
        order.setRemark(remark);
        OrderEntity saved = orderRepository.save(order);

        for (CartItemEntity ci : sortedCartItems) {
            ProductEntity p = products.get(ci.getProductId());
            OrderItemEntity item = new OrderItemEntity();
            item.setOrderId(saved.getId());
            item.setProductId(p.getId());
            item.setProductNameSnapshot(p.getName());
            item.setUnitPriceSnapshot(p.getPrice());
            item.setQuantity(ci.getQuantity());
            item.setLineAmount(p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            orderItemRepository.save(item);
        }

        cartItemRepository.deleteByUserId(user.id());
        return new CreateOrderResult(true, toSummary(saved));
    }

    @Transactional(readOnly = true)
    public PageOrderSummary listMyOrders(CurrentUser user, int page, int size, OrderStatus status) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        Page<OrderEntity> orders = (status == null)
                ? orderRepository.findByUserId(user.id(), pageable)
                : orderRepository.findByUserIdAndStatus(user.id(), status, pageable);

        return new PageOrderSummary(
                orders.getContent().stream().map(OrderService::toSummary).toList(),
                safePage,
                safeSize,
                orders.getTotalElements()
        );
    }

    @Transactional(readOnly = true)
    public OrderDetail getMyOrderDetail(CurrentUser user, String orderNo) {
        OrderEntity order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new NotFoundException("order not found"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        List<OrderItemSnapshot> items = orderItemRepository.findByOrderId(order.getId()).stream()
                .map(i -> new OrderItemSnapshot(
                        i.getProductId(),
                        i.getProductNameSnapshot(),
                        i.getUnitPriceSnapshot(),
                        i.getQuantity(),
                        i.getLineAmount()
                ))
                .toList();
        return new OrderDetail(
                order.getOrderNo(),
                order.getStatus(),
                order.getPayAmount(),
                order.getCreatedAt(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCompletedAt(),
                order.getCanceledAt(),
                items,
                toAddressSnapshot(order),
                order.getRemark()
        );
    }

    @Transactional
    public void cancelMyOrder(CurrentUser user, String orderNo) {
        OrderEntity order = orderRepository.findByOrderNoForUpdate(orderNo)
                .orElseThrow(() -> new NotFoundException("order not found"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid");
        }

        List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getId()).stream()
                .sorted(Comparator.comparingLong(OrderItemEntity::getProductId))
                .toList();
        for (OrderItemEntity item : items) {
            int updated = productRepository.increaseStock(item.getProductId(), item.getQuantity());
            if (updated != 1) {
                throw new IllegalStateException("product missing while restoring canceled order stock");
            }
        }

        order.setStatus(OrderStatus.CANCELED);
        order.setCanceledAt(Instant.now());
        orderRepository.save(order);
    }

    @Transactional
    public void confirmReceipt(CurrentUser user, String orderNo, String idempotencyKey) {
        OrderEntity order = orderRepository.findByOrderNoForUpdate(orderNo)
                .orElseThrow(() -> new NotFoundException("order not found"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        if (order.getStatus() == OrderStatus.COMPLETED) {
            return;
        }
        if (order.getStatus() != OrderStatus.SHIPPED) {
            throw new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid");
        }
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(Instant.now());
        orderRepository.save(order);

        enqueueCompletedMail(order);
        customerEventService.recordOrderCompleted(user, orderNo);
    }

    private void enqueueCompletedMail(OrderEntity order) {
        UserEntity user = userRepository.findById(order.getUserId())
                .orElseThrow(() -> new NotFoundException("user not found"));
        emailOutboxService.enqueue(
                "ORDER_COMPLETED",
                order.getOrderNo(),
                user.getEmail(),
                "订单已完成",
                "order_completed",
                Map.of("orderNo", order.getOrderNo())
        );
    }

    private static OrderSummary toSummary(OrderEntity order) {
        return new OrderSummary(
                order.getOrderNo(),
                order.getStatus(),
                order.getPayAmount(),
                order.getCreatedAt(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCompletedAt(),
                order.getCanceledAt()
        );
    }

    private static OrderAddressSnapshot toAddressSnapshot(OrderEntity order) {
        if (order.getShippingReceiverName() == null) {
            return null;
        }
        return new OrderAddressSnapshot(
                order.getAddressId(),
                order.getShippingReceiverName(),
                order.getShippingReceiverPhone(),
                order.getShippingProvince(),
                order.getShippingCity(),
                order.getShippingDistrict(),
                order.getShippingDetail(),
                order.getShippingPostalCode()
        );
    }
}
