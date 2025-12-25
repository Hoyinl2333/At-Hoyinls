package com.ho.hoecommerce.customer.service;

import com.ho.hoecommerce.common.security.CurrentUser;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import com.ho.hoecommerce.customer.entity.CustomerEventEntity;
import com.ho.hoecommerce.customer.model.CustomerEventType;
import com.ho.hoecommerce.customer.repo.CustomerEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CustomerEventService {
    private static final Logger log = LoggerFactory.getLogger(CustomerEventService.class);

    private final CustomerEventRepository customerEventRepository;
    private final TransactionTemplate requiresNewTx;

    public CustomerEventService(CustomerEventRepository customerEventRepository, PlatformTransactionManager txManager) {
        this.customerEventRepository = customerEventRepository;
        TransactionTemplate template = new TransactionTemplate(txManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.requiresNewTx = template;
    }

    public static boolean shouldTrack(CurrentUser user) {
        return user != null && user.roles() != null && user.roles().contains("ROLE_USER") && !user.roles().contains("ROLE_ADMIN");
    }

    public void recordProductView(CurrentUser user, long productId) {
        if (!shouldTrack(user)) {
            return;
        }
        CustomerEventEntity e = base(user.id(), CustomerEventType.PRODUCT_VIEW);
        e.setProductId(productId);
        saveIgnore(e);
    }

    public void recordAddToCart(CurrentUser user, long productId, int quantity) {
        if (!shouldTrack(user)) {
            return;
        }
        CustomerEventEntity e = base(user.id(), CustomerEventType.ADD_TO_CART);
        e.setProductId(productId);
        e.setQuantity(quantity);
        saveIgnore(e);
    }

    public void recordOrderCreated(CurrentUser user, String orderNo) {
        if (!shouldTrack(user)) {
            return;
        }
        CustomerEventEntity e = base(user.id(), CustomerEventType.ORDER_CREATED);
        e.setOrderNo(orderNo);
        saveIgnore(e);
    }

    public void recordPaymentConfirmed(CurrentUser user, String paymentNo, String orderNo) {
        if (!shouldTrack(user)) {
            return;
        }
        CustomerEventEntity e = base(user.id(), CustomerEventType.PAYMENT_CONFIRMED);
        e.setPaymentNo(paymentNo);
        e.setOrderNo(orderNo);
        saveIgnore(e);
    }

    public void recordOrderCompleted(CurrentUser user, String orderNo) {
        if (!shouldTrack(user)) {
            return;
        }
        CustomerEventEntity e = base(user.id(), CustomerEventType.ORDER_COMPLETED);
        e.setOrderNo(orderNo);
        saveIgnore(e);
    }

    private CustomerEventEntity base(long userId, CustomerEventType type) {
        CustomerEventEntity e = new CustomerEventEntity();
        e.setUserId(userId);
        e.setEventType(type);
        return e;
    }

    private void saveIgnore(CustomerEventEntity e) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        try {
            requiresNewTx.executeWithoutResult(status -> {
                try {
                    customerEventRepository.saveAndFlush(e);
                    log.info(
                            "customer_event recorded type={}, userId={}, productId={}, orderNo={}, paymentNo={}, traceId={}",
                            e.getEventType(),
                            e.getUserId(),
                            e.getProductId(),
                            e.getOrderNo(),
                            e.getPaymentNo(),
                            traceId
                    );
                } catch (DataIntegrityViolationException ex) {
                    status.setRollbackOnly();
                    log.debug(
                            "customer_event duplicate ignored type={}, userId={}, orderNo={}, paymentNo={}, traceId={}",
                            e.getEventType(),
                            e.getUserId(),
                            e.getOrderNo(),
                            e.getPaymentNo(),
                            traceId
                    );
                } catch (Exception ex) {
                    status.setRollbackOnly();
                    log.warn(
                            "customer_event record failed type={}, userId={}, orderNo={}, paymentNo={}, traceId={}",
                            e.getEventType(),
                            e.getUserId(),
                            e.getOrderNo(),
                            e.getPaymentNo(),
                            traceId,
                            ex
                    );
                }
            });
        } catch (Exception ex) {
            log.debug(
                    "customer_event tx failed ignored type={}, userId={}, orderNo={}, paymentNo={}, traceId={}",
                    e.getEventType(),
                    e.getUserId(),
                    e.getOrderNo(),
                    e.getPaymentNo(),
                    traceId,
                    ex
            );
        }
    }
}
