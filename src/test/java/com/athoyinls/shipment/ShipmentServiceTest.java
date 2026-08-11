package com.athoyinls.shipment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.notification.service.EmailOutboxService;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderRepository;
import com.athoyinls.shipment.api.dto.AdminShipRequest;
import com.athoyinls.shipment.entity.ShipmentEntity;
import com.athoyinls.shipment.repo.ShipmentRepository;
import com.athoyinls.shipment.service.ShipmentService;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class ShipmentServiceTest {
    @Test
    void adminShip_enqueuesMailOnceAndReturnsExistingOnRetry() {
        OrderRepository orderRepository = Mockito.mock(OrderRepository.class);
        ShipmentRepository shipmentRepository = Mockito.mock(ShipmentRepository.class);
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        EmailOutboxService emailOutboxService = Mockito.mock(EmailOutboxService.class);
        ShipmentService service = new ShipmentService(
                orderRepository,
                shipmentRepository,
                userRepository,
                emailOutboxService
        );

        OrderEntity order = new OrderEntity();
        ReflectionTestUtils.setField(order, "id", 11L);
        order.setOrderNo("O123");
        order.setUserId(7L);
        order.setStatus(OrderStatus.PAID);
        UserEntity user = new UserEntity();
        user.setEmail("owner@example.com");
        AtomicReference<ShipmentEntity> savedShipment = new AtomicReference<>();

        when(orderRepository.findByOrderNoForUpdate("O123")).thenReturn(Optional.of(order));
        when(shipmentRepository.findByOrderId(11L))
                .thenReturn(Optional.empty())
                .thenAnswer(ignored -> Optional.ofNullable(savedShipment.get()));
        when(shipmentRepository.save(any(ShipmentEntity.class))).thenAnswer(invocation -> {
            ShipmentEntity saved = invocation.getArgument(0);
            savedShipment.set(saved);
            return saved;
        });
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        AdminShipRequest request = new AdminShipRequest("SF", "SF123");
        ShipmentService.ShipResult first = service.adminShip("O123", request);
        ShipmentService.ShipResult retry = service.adminShip("O123", request);

        assertTrue(first.created());
        assertFalse(retry.created());
        verify(emailOutboxService).enqueue(
                eq("ORDER_SHIPPED"),
                eq("O123"),
                eq("owner@example.com"),
                eq("已发货"),
                eq("order_shipped"),
                eq(Map.of("orderNo", "O123", "trackingNo", "SF123", "carrier", "SF"))
        );
    }

}
