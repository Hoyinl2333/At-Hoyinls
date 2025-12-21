package com.ho.hoecommerce.shipment.api.dto;

public record AdminShipRequest(
        String carrier,
        String trackingNo
) {
}

