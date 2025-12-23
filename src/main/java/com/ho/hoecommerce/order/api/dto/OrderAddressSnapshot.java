package com.ho.hoecommerce.order.api.dto;

public record OrderAddressSnapshot(
        Long addressId,
        String receiverName,
        String receiverPhone,
        String province,
        String city,
        String district,
        String detail,
        String postalCode
) {
}

