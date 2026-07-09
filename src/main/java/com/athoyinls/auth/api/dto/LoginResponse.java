package com.athoyinls.auth.api.dto;

import java.util.List;

public record LoginResponse(
        String accessToken,
        long expiresIn,
        List<String> roles
) {
}

