package com.ho.hoecommerce.address.api.dto;

public record AddressResponse(
        long id,
        String receiverName,
        String receiverPhone,
        String province,
        String city,
        String district,
        String detail,
        String postalCode,
        boolean isDefault
) {
}

