package com.athoyinls.common.exception;

import com.athoyinls.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class BadRequestException extends ApiException {
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, ErrorCode.BIZ_VALIDATION_FAILED, message);
    }
}
