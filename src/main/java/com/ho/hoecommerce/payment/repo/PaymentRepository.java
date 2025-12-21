package com.ho.hoecommerce.payment.repo;

import com.ho.hoecommerce.payment.entity.PaymentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {
    Optional<PaymentEntity> findByPaymentNo(String paymentNo);

    Optional<PaymentEntity> findByOrderId(long orderId);
}

