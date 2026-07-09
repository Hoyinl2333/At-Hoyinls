package com.athoyinls.shipment.repo;

import com.athoyinls.shipment.entity.ShipmentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<ShipmentEntity, Long> {
    Optional<ShipmentEntity> findByOrderId(long orderId);
}

