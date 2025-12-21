package com.ho.hoecommerce.payment;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
import com.ho.hoecommerce.payment.api.PaymentController;
import com.ho.hoecommerce.payment.api.dto.PaymentSummary;
import com.ho.hoecommerce.payment.model.PaymentStatus;
import com.ho.hoecommerce.payment.service.PaymentService;
import com.ho.hoecommerce.support.WebMvcTestConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = PaymentController.class)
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
class PaymentControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PaymentService paymentService;

    @Test
    void createPayment_idempotent_201_then_200() throws Exception {
        PaymentSummary summary = new PaymentSummary("P123", PaymentStatus.INIT);
        org.mockito.Mockito.when(paymentService.create(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PaymentService.CreatePaymentResult(true, summary))
                .thenReturn(new PaymentService.CreatePaymentResult(false, summary));

        mockMvc.perform(post("/api/v1/payments")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"O123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.paymentNo").value("P123"));

        mockMvc.perform(post("/api/v1/payments")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"O123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentNo").value("P123"));
    }
}

