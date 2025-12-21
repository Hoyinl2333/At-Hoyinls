package com.ho.hoecommerce.common.api;

public enum ErrorCode {
    OK("OK"),

    AUTH_401_UNAUTHORIZED("AUTH_401_UNAUTHORIZED"),
    AUTH_403_FORBIDDEN("AUTH_403_FORBIDDEN"),

    BIZ_VALIDATION_FAILED("BIZ_VALIDATION_FAILED"),
    BIZ_NOT_FOUND("BIZ_NOT_FOUND"),
    BIZ_STOCK_NOT_ENOUGH("BIZ_STOCK_NOT_ENOUGH"),
    BIZ_ORDER_STATE_INVALID("BIZ_ORDER_STATE_INVALID"),
    BIZ_IDEMPOTENCY_CONFLICT("BIZ_IDEMPOTENCY_CONFLICT"),

    SYS_INTERNAL_ERROR("SYS_INTERNAL_ERROR");

    private final String code;

    ErrorCode(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
