package com.ho.hoecommerce.common.api;

import com.ho.hoecommerce.common.exception.ApiException;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleApiException(ApiException ex) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(ex.httpStatus())
                .body(ApiResponse.error(traceId, ex.errorCode(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldError(e.getField(), e.getDefaultMessage() == null ? "invalid" : e.getDefaultMessage()))
                .toList();
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(ApiExceptionHandler::fieldErrorMessage)
                .collect(Collectors.joining("; "));
        return validationFailed(message, new ErrorData(fieldErrors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + " " + v.getMessage())
                .collect(Collectors.joining("; "));
        return validationFailed(message, null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleNotReadable(HttpMessageNotReadableException ex) {
        return validationFailed("request body unreadable", null);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleMissingHeader(MissingRequestHeaderException ex) {
        return validationFailed(ex.getHeaderName() + " required", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return validationFailed(ex.getName() + " invalid", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(traceId, ErrorCode.BIZ_IDEMPOTENCY_CONFLICT, "conflict"));
    }

    @ExceptionHandler(Exception.class)
    public org.springframework.http.ResponseEntity<ApiResponse<?>> handleUnexpected(Exception ex) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(traceId, ErrorCode.SYS_INTERNAL_ERROR, "internal error"));
    }

    private static org.springframework.http.ResponseEntity<ApiResponse<?>> validationFailed(String message, ErrorData data) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        return org.springframework.http.ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(traceId, ErrorCode.BIZ_VALIDATION_FAILED, message, data));
    }

    private static String fieldErrorMessage(org.springframework.validation.FieldError fieldError) {
        String field = fieldError.getField();
        String defaultMessage = fieldError.getDefaultMessage();
        if (defaultMessage == null) {
            return field + " invalid";
        }
        return field + " " + defaultMessage;
    }
}
