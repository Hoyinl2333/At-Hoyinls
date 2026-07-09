package com.athoyinls.payment;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.athoyinls.common.api.ApiExceptionHandler;
import com.athoyinls.common.api.ApiResponseAdvice;
import com.athoyinls.common.exception.ForbiddenException;
import com.athoyinls.common.security.RestAccessDeniedHandler;
import com.athoyinls.common.security.RestAuthenticationEntryPoint;
import com.athoyinls.common.trace.TraceIdFilter;
import com.athoyinls.config.OpenApiConfig;
import com.athoyinls.config.SecurityConfig;
import com.athoyinls.payment.api.PaymentMockController;
import com.athoyinls.payment.service.PaymentService;
import com.athoyinls.support.WebMvcTestConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("dev")
@WebMvcTest(controllers = PaymentMockController.class)
@Import({
        WebMvcTestConfig.class,
        SecurityConfig.class,
        OpenApiConfig.class,
        TraceIdFilter.class,
        ApiResponseAdvice.class,
        ApiExceptionHandler.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class PaymentMockControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PaymentService paymentService;

    @Test
    void mockConfirm_notOwner_forbidden_403() throws Exception {
        org.mockito.Mockito.when(paymentService.mockConfirm(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("P123")))
                .thenThrow(new ForbiddenException("forbidden"));

        mockMvc.perform(post("/api/v1/payments/P123/mock-confirm")
                        .with(jwt().jwt(j -> j.subject("2").claim("email", "b@athoyinls.local").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }
}

