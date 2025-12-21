package com.ho.hoecommerce.shipment.api.dto;

import com.ho.hoecommerce.shipment.model.ShipmentStatus;

public record ShipmentResponse(
        String orderNo,
        ShipmentStatus status,
        String carrier,
        String trackingNo
) {
}

