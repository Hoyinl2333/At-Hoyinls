package com.ho.hoecommerce.common.security;

import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;

public record CurrentUser(
        long id,
        String email,
        List<String> roles
) {
    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(
                Long.parseLong(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsStringList("roles")
        );
    }

    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }
}

