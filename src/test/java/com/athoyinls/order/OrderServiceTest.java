package com.athoyinls.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.athoyinls.address.entity.AddressEntity;
import com.athoyinls.address.repo.AddressRepository;
import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.cart.entity.CartItemEntity;
import com.athoyinls.cart.repo.CartItemRepository;
import com.athoyinls.catalog.entity.ProductEntity;
import com.athoyinls.catalog.model.ProductStatus;
import com.athoyinls.catalog.repo.ProductRepository;
import com.athoyinls.common.exception.ConflictException;
import com.athoyinls.common.exception.ForbiddenException;
import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.customer.service.CustomerEventService;
import com.athoyinls.notification.service.EmailOutboxService;
import com.athoyinls.order.api.dto.CreateOrderRequest;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.entity.OrderItemEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderItemRepository;
import com.athoyinls.order.repo.OrderRepository;
import com.athoyinls.order.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class OrderServiceTest {
    private final CartItemRepository cartItemRepository = Mockito.mock(CartItemRepository.class);
    private final ProductRepository productRepository = Mockito.mock(ProductRepository.class);
    private final OrderRepository orderRepository = Mockito.mock(OrderRepository.class);
    private final OrderItemRepository orderItemRepository = Mockito.mock(OrderItemRepository.class);
    private final AddressRepository addressRepository = Mockito.mock(AddressRepository.class);
    private final CustomerEventService customerEventService = Mockito.mock(CustomerEventService.class);
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final EmailOutboxService emailOutboxService = Mockito.mock(EmailOutboxService.class);
    private final OrderService service = new OrderService(
            cartItemRepository,
            productRepository,
            orderRepository,
            orderItemRepository,
            addressRepository,
            customerEventService,
            userRepository,
            emailOutboxService
    );
    private final CurrentUser owner = new CurrentUser(7L, "owner@example.com", List.of("ROLE_USER"));
    private OrderEntity order;
    private OrderItemEntity item;

    @BeforeEach
    void setUp() {
        order = new OrderEntity();
        ReflectionTestUtils.setField(order, "id", 11L);
        order.setOrderNo("O123");
        order.setUserId(owner.id());
        order.setStatus(OrderStatus.CREATED);
        order.setPayAmount(new BigDecimal("99.00"));

        item = new OrderItemEntity();
        item.setOrderId(11L);
        item.setProductId(23L);
        item.setQuantity(3);
    }

    @Test
    void cancelCreatedOrder_restoresItemsInAscendingProductIdOrder() {
        OrderItemEntity lowerProductItem = new OrderItemEntity();
        lowerProductItem.setOrderId(11L);
        lowerProductItem.setProductId(19L);
        lowerProductItem.setQuantity(2);
        when(orderRepository.findByOrderNoForUpdate("O123")).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(11L)).thenReturn(List.of(item, lowerProductItem));
        when(productRepository.increaseStock(19L, 2)).thenReturn(1);
        when(productRepository.increaseStock(23L, 3)).thenReturn(1);

        service.cancelMyOrder(owner, "O123");

        assertEquals(OrderStatus.CANCELED, order.getStatus());
        InOrder stockUpdates = Mockito.inOrder(productRepository);
        stockUpdates.verify(productRepository).increaseStock(19L, 2);
        stockUpdates.verify(productRepository).increaseStock(23L, 3);
        verify(orderRepository).save(order);
        verify(orderRepository).findByOrderNoForUpdate("O123");
    }

    @Test
    void cancelSequentialRetry_doesNotRestoreStockTwice() {
        when(orderRepository.findByOrderNoForUpdate("O123")).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(11L)).thenReturn(List.of(item));
        when(productRepository.increaseStock(23L, 3)).thenReturn(1);

        service.cancelMyOrder(owner, "O123");
        assertThrows(ConflictException.class, () -> service.cancelMyOrder(owner, "O123"));

        verify(productRepository).increaseStock(23L, 3);
    }

    @Test
    void createOrder_decreasesStockInAscendingProductIdOrder() {
        AddressEntity address = new AddressEntity();
        ReflectionTestUtils.setField(address, "id", 5L);
        address.setUserId(owner.id());
        address.setReceiverName("Owner");
        address.setReceiverPhone("13800000000");
        address.setProvince("Guangdong");
        address.setCity("Guangzhou");
        address.setDistrict("Tianhe");
        address.setDetail("SCUT");

        CartItemEntity higherCartItem = new CartItemEntity();
        higherCartItem.setUserId(owner.id());
        higherCartItem.setProductId(30L);
        higherCartItem.setQuantity(1);
        CartItemEntity lowerCartItem = new CartItemEntity();
        lowerCartItem.setUserId(owner.id());
        lowerCartItem.setProductId(20L);
        lowerCartItem.setQuantity(2);

        ProductEntity higherProduct = product(30L, "Higher", "30.00");
        ProductEntity lowerProduct = product(20L, "Lower", "20.00");
        when(addressRepository.findById(5L)).thenReturn(Optional.of(address));
        when(cartItemRepository.findByUserId(owner.id())).thenReturn(List.of(higherCartItem, lowerCartItem));
        when(productRepository.findAllById(List.of(20L, 30L))).thenReturn(List.of(higherProduct, lowerProduct));
        when(productRepository.decreaseStock(20L, 2)).thenReturn(1);
        when(productRepository.decreaseStock(30L, 1)).thenReturn(1);
        when(orderRepository.save(Mockito.any(OrderEntity.class))).thenAnswer(invocation -> {
            OrderEntity saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 12L);
            return saved;
        });

        service.createFromCart(owner, "create-order-key", new CreateOrderRequest(5L, null));

        InOrder stockUpdates = Mockito.inOrder(productRepository);
        stockUpdates.verify(productRepository).decreaseStock(20L, 2);
        stockUpdates.verify(productRepository).decreaseStock(30L, 1);
    }

    @Test
    void cancelPaidOrder_rejectedWithoutStockChange() {
        order.setStatus(OrderStatus.PAID);
        when(orderRepository.findByOrderNoForUpdate("O123")).thenReturn(Optional.of(order));

        assertThrows(ConflictException.class, () -> service.cancelMyOrder(owner, "O123"));

        verify(productRepository, never()).increaseStock(eq(23L), eq(3));
        verify(orderItemRepository, never()).findByOrderId(11L);
    }

    @Test
    void cancelOtherUsersOrder_rejectedWithoutStockChange() {
        when(orderRepository.findByOrderNoForUpdate("O123")).thenReturn(Optional.of(order));
        CurrentUser other = new CurrentUser(8L, "other@example.com", List.of("ROLE_USER"));

        assertThrows(ForbiddenException.class, () -> service.cancelMyOrder(other, "O123"));

        verify(productRepository, never()).increaseStock(eq(23L), eq(3));
    }

    @Test
    void confirmReceipt_enqueuesCompletedMailOnlyOnFirstTransition() {
        order.setStatus(OrderStatus.SHIPPED);
        UserEntity user = new UserEntity();
        user.setEmail("owner@example.com");
        when(orderRepository.findByOrderNoForUpdate("O123")).thenReturn(Optional.of(order));
        when(userRepository.findById(owner.id())).thenReturn(Optional.of(user));

        service.confirmReceipt(owner, "O123", "receipt-key");
        service.confirmReceipt(owner, "O123", "receipt-key");

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        verify(emailOutboxService).enqueue(
                eq("ORDER_COMPLETED"),
                eq("O123"),
                eq("owner@example.com"),
                eq("订单已完成"),
                eq("order_completed"),
                eq(java.util.Map.of("orderNo", "O123"))
        );
    }

    private ProductEntity product(long id, String name, String price) {
        ProductEntity product = new ProductEntity();
        ReflectionTestUtils.setField(product, "id", id);
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setStock(10);
        product.setStatus(ProductStatus.ON_SALE);
        return product;
    }
}
