package com.athoyinls.payment.repo;

import com.athoyinls.payment.entity.PaymentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {
    Optional<PaymentEntity> findByPaymentNo(String paymentNo);

    Optional<PaymentEntity> findByOrderId(long orderId);
}

