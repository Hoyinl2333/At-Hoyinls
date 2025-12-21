package com.ho.hoecommerce.common.exception;

import com.ho.hoecommerce.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {
    public ConflictException(ErrorCode errorCode, String message) {
        super(HttpStatus.CONFLICT, errorCode, message);
    }
}

