package com.athoyinls.payment.service;

import com.athoyinls.auth.model.RoleCodes;
import com.athoyinls.auth.entity.UserEntity;
import com.athoyinls.auth.repo.UserRepository;
import com.athoyinls.common.api.ErrorCode;
import com.athoyinls.common.exception.BadRequestException;
import com.athoyinls.common.exception.ConflictException;
import com.athoyinls.common.exception.ForbiddenException;
import com.athoyinls.common.exception.NotFoundException;
import com.athoyinls.common.id.NoGenerator;
import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.customer.service.CustomerEventService;
import com.athoyinls.notification.service.EmailOutboxService;
import com.athoyinls.order.entity.OrderEntity;
import com.athoyinls.order.model.OrderStatus;
import com.athoyinls.order.repo.OrderRepository;
import com.athoyinls.payment.api.dto.CreatePaymentRequest;
import com.athoyinls.payment.api.dto.PaymentSummary;
import com.athoyinls.payment.entity.PaymentEntity;
import com.athoyinls.payment.model.PaymentStatus;
import com.athoyinls.payment.repo.PaymentRepository;
import java.time.Instant;
import java.util.Map;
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
    private final UserRepository userRepository;
    private final EmailOutboxService emailOutboxService;

    public PaymentService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            CustomerEventService customerEventService,
            UserRepository userRepository,
            EmailOutboxService emailOutboxService
    ) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.customerEventService = customerEventService;
        this.userRepository = userRepository;
        this.emailOutboxService = emailOutboxService;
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

        PaymentEntity payment = paymentRepository.findByPaymentNoForUpdate(paymentNo)
                .orElseThrow(() -> new NotFoundException("payment not found"));
        OrderEntity order = orderRepository.findByIdForUpdate(payment.getOrderId())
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

        enqueuePaymentMail(order, payment);
        customerEventService.recordPaymentConfirmed(user, paymentNo, order.getOrderNo());
        return toSummary(payment);
    }

    private void enqueuePaymentMail(OrderEntity order, PaymentEntity payment) {
        UserEntity user = userRepository.findById(order.getUserId())
                .orElseThrow(() -> new NotFoundException("user not found"));
        emailOutboxService.enqueue(
                "PAYMENT_SUCCEEDED",
                payment.getPaymentNo(),
                user.getEmail(),
                "支付成功",
                "payment_succeeded",
                Map.of(
                        "orderNo", order.getOrderNo(),
                        "paymentNo", payment.getPaymentNo(),
                        "payAmount", payment.getAmount()
                )
        );
    }

    private static PaymentSummary toSummary(PaymentEntity payment) {
        return new PaymentSummary(payment.getPaymentNo(), payment.getStatus());
    }
}
