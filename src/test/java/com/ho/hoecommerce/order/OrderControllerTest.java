package com.ho.hoecommerce.order;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.api.ErrorCode;
import com.ho.hoecommerce.common.exception.ConflictException;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
import com.ho.hoecommerce.order.api.OrderController;
import com.ho.hoecommerce.order.api.dto.CreateOrderRequest;
import com.ho.hoecommerce.order.api.dto.OrderSummary;
import com.ho.hoecommerce.order.model.OrderStatus;
import com.ho.hoecommerce.order.service.OrderService;
import com.ho.hoecommerce.support.WebMvcTestConfig;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = OrderController.class)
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
class OrderControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    OrderService orderService;

    @Test
    void createOrder_missingIdempotencyKey_400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BIZ_VALIDATION_FAILED"));
    }

    @Test
    void createOrder_idempotent_201_then_200_sameOrderNo() throws Exception {
        OrderSummary summary = new OrderSummary(
                "O123",
                OrderStatus.CREATED,
                BigDecimal.valueOf(10),
                Instant.parse("2025-12-21T00:00:00Z"),
                null,
                null,
                null,
                null
        );
        org.mockito.Mockito.when(orderService.createFromCart(
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.eq("k"),
                        org.mockito.ArgumentMatchers.any(CreateOrderRequest.class)
                ))
                .thenReturn(new OrderService.CreateOrderResult(true, summary))
                .thenReturn(new OrderService.CreateOrderResult(false, summary));

        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .header("Idempotency-Key", "k")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderNo").value("O123"));

        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .header("Idempotency-Key", "k")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderNo").value("O123"));
    }

    @Test
    void cancelOrder_invalidState_409() throws Exception {
        org.mockito.Mockito.doThrow(new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid"))
                .when(orderService)
                .cancelMyOrder(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("O123"));

        mockMvc.perform(post("/api/v1/orders/O123/cancel")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BIZ_ORDER_STATE_INVALID"));
    }

    @Test
    void confirmReceipt_invalidState_409() throws Exception {
        org.mockito.Mockito.doThrow(new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid"))
                .when(orderService)
                .confirmReceipt(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("O123"), org.mockito.ArgumentMatchers.any());

        mockMvc.perform(post("/api/v1/orders/O123/confirm-receipt")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BIZ_ORDER_STATE_INVALID"));
    }
}
