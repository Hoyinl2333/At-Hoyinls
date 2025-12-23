package com.ho.hoecommerce.admin.api.dto;

import java.util.List;

public record AdminUserListResponse(
        List<AdminUserSummary> items
) {
}

