package com.ho.hoecommerce.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ho.hoecommerce.common.api.ApiResponse;
import com.ho.hoecommerce.common.api.ErrorCode;
import com.ho.hoecommerce.common.trace.TraceIdContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        String traceId = ensureTraceId(response);
        ApiResponse<Void> body = ApiResponse.error(traceId, ErrorCode.AUTH_401_UNAUTHORIZED, "unauthorized");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }

    private static String ensureTraceId(HttpServletResponse response) {
        String traceId = TraceIdContext.currentTraceIdOrNull();
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }
        response.setHeader(TraceIdContext.HEADER, traceId);
        return traceId;
    }
}
