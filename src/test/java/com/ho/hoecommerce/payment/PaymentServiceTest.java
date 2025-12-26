package com.ho.hoecommerce.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ho.hoecommerce.auth.model.RoleCodes;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.customer.service.CustomerEventService;
import com.ho.hoecommerce.order.entity.OrderEntity;
import com.ho.hoecommerce.order.model.OrderStatus;
import com.ho.hoecommerce.order.repo.OrderRepository;
import com.ho.hoecommerce.payment.api.dto.PaymentSummary;
import com.ho.hoecommerce.payment.entity.PaymentEntity;
import com.ho.hoecommerce.payment.model.PaymentStatus;
import com.ho.hoecommerce.payment.repo.PaymentRepository;
import com.ho.hoecommerce.payment.service.PaymentService;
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
        PaymentService service = new PaymentService(orderRepository, paymentRepository, customerEventService);

        CurrentUser admin = new CurrentUser(1L, "admin@hoe.com", List.of(RoleCodes.ROLE_ADMIN, RoleCodes.ROLE_USER));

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

        when(paymentRepository.findByPaymentNo("P123")).thenReturn(Optional.of(payment));
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

        PaymentSummary summary = service.mockConfirm(admin, "P123");
        assertEquals(PaymentStatus.SUCCESS, summary.status());

        verify(paymentRepository).save(payment);
        verify(orderRepository).save(order);
        verify(customerEventService).recordPaymentConfirmed(eq(admin), eq("P123"), eq("O123"));
        verify(customerEventService, never()).recordPaymentConfirmed(any(), eq("P999"), any());
    }
}
