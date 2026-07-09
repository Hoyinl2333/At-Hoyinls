package com.athoyinls.auth.api.dto;

import java.util.List;

public record MeResponse(
        long id,
        String email,
        List<String> roles
) {
}

