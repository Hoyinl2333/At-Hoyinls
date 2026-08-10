package com.athoyinls.payment.repo;

import com.athoyinls.payment.entity.PaymentEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {
    Optional<PaymentEntity> findByPaymentNo(String paymentNo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PaymentEntity p where p.paymentNo = :paymentNo")
    Optional<PaymentEntity> findByPaymentNoForUpdate(@Param("paymentNo") String paymentNo);

    Optional<PaymentEntity> findByOrderId(long orderId);
}
