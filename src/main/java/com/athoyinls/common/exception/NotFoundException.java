package com.athoyinls.common.exception;

import com.athoyinls.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {
    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, ErrorCode.BIZ_NOT_FOUND, message);
    }
}

