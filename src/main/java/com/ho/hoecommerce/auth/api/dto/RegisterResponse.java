package com.ho.hoecommerce.auth.api.dto;

public record RegisterResponse(
        long id,
        String email,
        String nickname
) {
}

