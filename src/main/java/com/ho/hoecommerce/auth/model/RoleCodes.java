package com.ho.hoecommerce.auth.model;

import java.util.Set;

public final class RoleCodes {
    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_STAFF_CATALOG = "ROLE_STAFF_CATALOG";
    public static final String ROLE_STAFF_ORDER = "ROLE_STAFF_ORDER";
    public static final String ROLE_STAFF_MARKETING = "ROLE_STAFF_MARKETING";
    public static final String ROLE_ANALYST = "ROLE_ANALYST";

    public static final Set<String> ALL = Set.of(
            ROLE_USER,
            ROLE_ADMIN,
            ROLE_STAFF_CATALOG,
            ROLE_STAFF_ORDER,
            ROLE_STAFF_MARKETING,
            ROLE_ANALYST
    );

    private RoleCodes() {
    }
}
