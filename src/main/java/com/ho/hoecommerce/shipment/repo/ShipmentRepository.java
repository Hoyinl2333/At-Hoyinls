package com.ho.hoecommerce.shipment.repo;

import com.ho.hoecommerce.shipment.entity.ShipmentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<ShipmentEntity, Long> {
    Optional<ShipmentEntity> findByOrderId(long orderId);
}

