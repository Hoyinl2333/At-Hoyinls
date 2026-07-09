package com.athoyinls.shipment.api.dto;

import com.athoyinls.shipment.model.ShipmentStatus;

public record ShipmentResponse(
        String orderNo,
        ShipmentStatus status,
        String carrier,
        String trackingNo
) {
}

