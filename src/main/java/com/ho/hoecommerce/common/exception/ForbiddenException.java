package com.ho.hoecommerce.common.exception;

import com.ho.hoecommerce.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class ForbiddenException extends ApiException {
    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, ErrorCode.AUTH_403_FORBIDDEN, message);
    }
}

