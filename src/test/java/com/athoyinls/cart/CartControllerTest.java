package com.athoyinls.cart;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.athoyinls.cart.api.CartController;
import com.athoyinls.cart.api.dto.CartResponse;
import com.athoyinls.cart.service.CartService;
import com.athoyinls.common.api.ApiExceptionHandler;
import com.athoyinls.common.api.ApiResponseAdvice;
import com.athoyinls.common.security.RestAccessDeniedHandler;
import com.athoyinls.common.security.RestAuthenticationEntryPoint;
import com.athoyinls.common.trace.TraceIdFilter;
import com.athoyinls.config.OpenApiConfig;
import com.athoyinls.config.SecurityConfig;
import com.athoyinls.support.WebMvcTestConfig;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CartController.class)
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
class CartControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CartService cartService;

    @Test
    void getCart_unauthorized_401() throws Exception {
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401_UNAUTHORIZED"));
    }

    @Test
    void getCart_authorized_ok() throws Exception {
        org.mockito.Mockito.when(cartService.getCart(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new CartResponse(List.of(), BigDecimal.ZERO));

        mockMvc.perform(get("/api/v1/cart")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@athoyinls.local").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
    }

    @Test
    void addCart_authorized_created() throws Exception {
        mockMvc.perform(post("/api/v1/cart/items")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@athoyinls.local").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"));
    }
}

