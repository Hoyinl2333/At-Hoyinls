package com.ho.hoecommerce.common.api;

public record ApiResponse<T>(
        String code,
        String message,
        String traceId,
        T data
) {
    public static <T> ApiResponse<T> ok(String traceId, T data) {
        return new ApiResponse<>(ErrorCode.OK.code(), "ok", traceId, data);
    }

    public static <T> ApiResponse<T> error(String traceId, ErrorCode errorCode, String message) {
        return new ApiResponse<>(errorCode.code(), message, traceId, null);
    }

    public static <T> ApiResponse<T> error(String traceId, ErrorCode errorCode, String message, T data) {
        return new ApiResponse<>(errorCode.code(), message, traceId, data);
    }
}
