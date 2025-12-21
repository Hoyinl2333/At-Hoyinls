package com.ho.hoecommerce.common.api;

import com.ho.hoecommerce.common.exception.ApiException;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleApiException(ApiException ex) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(ex.httpStatus())
                .body(ApiResponse.error(traceId, ex.errorCode(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(ApiExceptionHandler::fieldErrorMessage)
                .collect(Collectors.joining("; "));
        return validationFailed(message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + " " + v.getMessage())
                .collect(Collectors.joining("; "));
        return validationFailed(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleNotReadable(HttpMessageNotReadableException ex) {
        return validationFailed("request body unreadable");
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleMissingHeader(MissingRequestHeaderException ex) {
        return validationFailed(ex.getHeaderName() + " required");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return validationFailed(ex.getName() + " invalid");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(traceId, ErrorCode.BIZ_IDEMPOTENCY_CONFLICT, "conflict"));
    }

    @ExceptionHandler(Exception.class)
    public org.springframework.http.ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(traceId, ErrorCode.SYS_INTERNAL_ERROR, "internal error"));
    }

    private static org.springframework.http.ResponseEntity<ApiResponse<Void>> validationFailed(String message) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(traceId, ErrorCode.BIZ_VALIDATION_FAILED, message));
    }

    private static String fieldErrorMessage(FieldError fieldError) {
        String field = fieldError.getField();
        String defaultMessage = fieldError.getDefaultMessage();
        if (defaultMessage == null) {
            return field + " invalid";
        }
        return field + " " + defaultMessage;
    }
}
