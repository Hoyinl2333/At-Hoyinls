package com.athoyinls.shipment.api.dto;

public record AdminShipRequest(
        String carrier,
        String trackingNo
) {
}

