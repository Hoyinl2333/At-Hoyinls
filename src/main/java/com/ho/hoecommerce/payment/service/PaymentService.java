package com.ho.hoecommerce.payment.service;

import com.ho.hoecommerce.auth.model.RoleCodes;
import com.ho.hoecommerce.common.api.ErrorCode;
import com.ho.hoecommerce.common.exception.BadRequestException;
import com.ho.hoecommerce.common.exception.ConflictException;
import com.ho.hoecommerce.common.exception.ForbiddenException;
import com.ho.hoecommerce.common.exception.NotFoundException;
import com.ho.hoecommerce.common.id.NoGenerator;
import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.customer.service.CustomerEventService;
import com.ho.hoecommerce.order.entity.OrderEntity;
import com.ho.hoecommerce.order.model.OrderStatus;
import com.ho.hoecommerce.order.repo.OrderRepository;
import com.ho.hoecommerce.payment.api.dto.CreatePaymentRequest;
import com.ho.hoecommerce.payment.api.dto.PaymentSummary;
import com.ho.hoecommerce.payment.entity.PaymentEntity;
import com.ho.hoecommerce.payment.model.PaymentStatus;
import com.ho.hoecommerce.payment.repo.PaymentRepository;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    public record CreatePaymentResult(boolean created, PaymentSummary payment) {
    }

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final CustomerEventService customerEventService;

    public PaymentService(OrderRepository orderRepository, PaymentRepository paymentRepository, CustomerEventService customerEventService) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.customerEventService = customerEventService;
    }

    @Transactional
    public CreatePaymentResult create(CurrentUser user, CreatePaymentRequest request) {
        OrderEntity order = orderRepository.findByOrderNo(request.orderNo())
                .orElseThrow(() -> new BadRequestException("orderNo invalid"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid");
        }

        PaymentEntity existing = paymentRepository.findByOrderId(order.getId()).orElse(null);
        if (existing != null) {
            return new CreatePaymentResult(false, toSummary(existing));
        }

        try {
            PaymentEntity p = new PaymentEntity();
            p.setPaymentNo(NoGenerator.paymentNo());
            p.setOrderId(order.getId());
            p.setStatus(PaymentStatus.INIT);
            p.setAmount(order.getPayAmount());
            p.setProvider("MOCK");
            PaymentEntity saved = paymentRepository.save(p);
            return new CreatePaymentResult(true, toSummary(saved));
        } catch (DataIntegrityViolationException ex) {
            PaymentEntity byOrder = paymentRepository.findByOrderId(order.getId()).orElse(null);
            if (byOrder == null) {
                throw ex;
            }
            return new CreatePaymentResult(false, toSummary(byOrder));
        }
    }

    @Transactional(readOnly = true)
    public PaymentSummary get(CurrentUser user, String paymentNo) {
        PaymentEntity payment = paymentRepository.findByPaymentNo(paymentNo)
                .orElseThrow(() -> new NotFoundException("payment not found"));
        OrderEntity order = orderRepository.findById(payment.getOrderId())
                .orElseThrow(() -> new NotFoundException("order not found"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }
        return toSummary(payment);
    }

    @Transactional
    public PaymentSummary mockConfirm(CurrentUser user, String paymentNo) {
        if (!user.hasRole(RoleCodes.ROLE_USER) && !user.hasRole(RoleCodes.ROLE_ADMIN)) {
            throw new ForbiddenException("forbidden");
        }

        PaymentEntity payment = paymentRepository.findByPaymentNo(paymentNo)
                .orElseThrow(() -> new NotFoundException("payment not found"));
        OrderEntity order = orderRepository.findById(payment.getOrderId())
                .orElseThrow(() -> new NotFoundException("order not found"));
        if (order.getUserId() != user.id()) {
            throw new ForbiddenException("forbidden");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            customerEventService.recordPaymentConfirmed(user, paymentNo, order.getOrderNo());
            return toSummary(payment);
        }
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid");
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.save(payment);

        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(Instant.now());
        orderRepository.save(order);

        customerEventService.recordPaymentConfirmed(user, paymentNo, order.getOrderNo());
        return toSummary(payment);
    }

    private static PaymentSummary toSummary(PaymentEntity payment) {
        return new PaymentSummary(payment.getPaymentNo(), payment.getStatus());
    }
}
