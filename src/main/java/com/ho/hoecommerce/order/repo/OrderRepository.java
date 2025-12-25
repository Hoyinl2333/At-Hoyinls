package com.ho.hoecommerce.order.repo;

import com.ho.hoecommerce.order.entity.OrderEntity;
import com.ho.hoecommerce.order.model.OrderStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OrderRepository extends JpaRepository<OrderEntity, Long>, JpaSpecificationExecutor<OrderEntity> {
    Optional<OrderEntity> findByUserIdAndIdempotencyKey(long userId, String idempotencyKey);

    Optional<OrderEntity> findByIdempotencyKey(String idempotencyKey);

    Optional<OrderEntity> findByOrderNo(String orderNo);

    Page<OrderEntity> findByUserId(long userId, Pageable pageable);

    Page<OrderEntity> findByUserIdAndStatus(long userId, OrderStatus status, Pageable pageable);

    long countByUserId(long userId);
}
