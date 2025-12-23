package com.ho.hoecommerce.address.api.dto;

import java.util.List;

public record AddressListResponse(
        List<AddressResponse> items
) {
}

