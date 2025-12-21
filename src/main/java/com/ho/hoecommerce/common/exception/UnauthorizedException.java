package com.ho.hoecommerce.common.exception;

import com.ho.hoecommerce.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class UnauthorizedException extends ApiException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, ErrorCode.AUTH_401_UNAUTHORIZED, message);
    }
}

