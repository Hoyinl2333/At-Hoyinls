package com.ho.hoecommerce.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.admin.api.AdminOrderController;
import com.ho.hoecommerce.admin.service.AdminOrderService;
import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
import com.ho.hoecommerce.order.api.dto.PageOrderSummary;
import com.ho.hoecommerce.support.WebMvcTestConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminOrderController.class)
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
class AdminOrderControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AdminOrderService adminOrderService;

    @Test
    void listOrders_nonAdmin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/orders")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void listOrders_admin_ok() throws Exception {
        org.mockito.Mockito.when(adminOrderService.list(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageOrderSummary(List.of(), 1, 20, 0));

        mockMvc.perform(get("/api/v1/admin/orders")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
    }

    @Test
    void listOrders_staffOrder_ok() throws Exception {
        org.mockito.Mockito.when(adminOrderService.list(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageOrderSummary(List.of(), 1, 20, 0));

        mockMvc.perform(get("/api/v1/admin/orders")
                        .with(jwt().jwt(j -> j.subject("2").claim("roles", List.of("ROLE_STAFF_ORDER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_ORDER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
    }
}
