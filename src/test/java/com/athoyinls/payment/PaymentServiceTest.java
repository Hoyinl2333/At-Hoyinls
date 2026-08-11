package com.athoyinls.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.athoyinls.auth.model.RoleCodes;
import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.customer.service.CustomerEventService;
import com.athoyinls.notification.service.EmailOutboxService;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderRepository;
import com.athoyinls.payment.api.dto.PaymentSummary;
import com.athoyinls.payment.entity.PaymentEntity;
import com.athoyinls.payment.model.PaymentStatus;
import com.athoyinls.payment.repo.PaymentRepository;
import com.athoyinls.payment.service.PaymentService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PaymentServiceTest {
    @Test
    void mockConfirm_adminOwner_allowed_andTransitionsToSuccess() {
        OrderRepository orderRepository = Mockito.mock(OrderRepository.class);
        PaymentRepository paymentRepository = Mockito.mock(PaymentRepository.class);
        CustomerEventService customerEventService = Mockito.mock(CustomerEventService.class);
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        EmailOutboxService emailOutboxService = Mockito.mock(EmailOutboxService.class);
        PaymentService service = new PaymentService(
                orderRepository,
                paymentRepository,
                customerEventService,
                userRepository,
                emailOutboxService
        );

        CurrentUser admin = new CurrentUser(1L, "admin@athoyinls.local", List.of(RoleCodes.ROLE_ADMIN, RoleCodes.ROLE_USER));

        PaymentEntity payment = new PaymentEntity();
        payment.setPaymentNo("P123");
        payment.setOrderId(10L);
        payment.setStatus(PaymentStatus.INIT);
        payment.setAmount(new BigDecimal("99.00"));
        payment.setProvider("MOCK");

        OrderEntity order = new OrderEntity();
        order.setOrderNo("O123");
        order.setUserId(1L);
        order.setStatus(OrderStatus.CREATED);
        order.setPayAmount(new BigDecimal("99.00"));

        UserEntity userEntity = new UserEntity();
        userEntity.setEmail("admin@athoyinls.local");
        when(paymentRepository.findByPaymentNoForUpdate("P123")).thenReturn(Optional.of(payment));
        when(orderRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(order));
        when(userRepository.findById(1L)).thenReturn(Optional.of(userEntity));

        PaymentSummary summary = service.mockConfirm(admin, "P123");
        assertEquals(PaymentStatus.SUCCESS, summary.status());

        verify(paymentRepository).save(payment);
        verify(orderRepository).save(order);
        verify(emailOutboxService).enqueue(
                eq("PAYMENT_SUCCEEDED"),
                eq("P123"),
                eq("admin@athoyinls.local"),
                eq("支付成功"),
                eq("payment_succeeded"),
                eq(java.util.Map.of("orderNo", "O123", "paymentNo", "P123", "payAmount", new BigDecimal("99.00")))
        );
        verify(customerEventService).recordPaymentConfirmed(eq(admin), eq("P123"), eq("O123"));
        verify(customerEventService, never()).recordPaymentConfirmed(any(), eq("P999"), any());
    }

    @Test
    void mockConfirm_alreadySuccessful_doesNotEnqueueMailAgain() {
        OrderRepository orderRepository = Mockito.mock(OrderRepository.class);
        PaymentRepository paymentRepository = Mockito.mock(PaymentRepository.class);
        CustomerEventService customerEventService = Mockito.mock(CustomerEventService.class);
        UserRepository userRepository = Mockito.mock(UserRepository.class);
        EmailOutboxService emailOutboxService = Mockito.mock(EmailOutboxService.class);
        PaymentService service = new PaymentService(
                orderRepository,
                paymentRepository,
                customerEventService,
                userRepository,
                emailOutboxService
        );
        CurrentUser owner = new CurrentUser(1L, "owner@example.com", List.of(RoleCodes.ROLE_USER));

        PaymentEntity payment = new PaymentEntity();
        payment.setPaymentNo("P123");
        payment.setOrderId(10L);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setAmount(new BigDecimal("99.00"));
        OrderEntity order = new OrderEntity();
        order.setOrderNo("O123");
        order.setUserId(1L);
        order.setStatus(OrderStatus.PAID);

        when(paymentRepository.findByPaymentNoForUpdate("P123")).thenReturn(Optional.of(payment));
        when(orderRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(order));

        PaymentSummary summary = service.mockConfirm(owner, "P123");

        assertEquals(PaymentStatus.SUCCESS, summary.status());
        verify(emailOutboxService, never()).enqueue(any(), any(), any(), any(), any(), any(Object.class));
        verify(paymentRepository, never()).save(payment);
        verify(orderRepository, never()).save(order);
    }
}
