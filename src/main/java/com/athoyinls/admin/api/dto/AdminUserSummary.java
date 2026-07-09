package com.athoyinls.admin.api.dto;

import java.util.List;

public record AdminUserSummary(
        long id,
        String email,
        List<String> roles
) {
}

