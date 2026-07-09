package com.athoyinls.shipment;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.athoyinls.admin.api.AdminShipmentController;
import com.athoyinls.common.api.ApiExceptionHandler;
import com.athoyinls.common.api.ApiResponseAdvice;
import com.athoyinls.common.api.ErrorCode;
import com.athoyinls.common.exception.ConflictException;
import com.athoyinls.common.security.RestAccessDeniedHandler;
import com.athoyinls.common.security.RestAuthenticationEntryPoint;
import com.athoyinls.common.trace.TraceIdFilter;
import com.athoyinls.config.OpenApiConfig;
import com.athoyinls.config.SecurityConfig;
import com.athoyinls.shipment.api.dto.ShipmentResponse;
import com.athoyinls.shipment.model.ShipmentStatus;
import com.athoyinls.shipment.service.ShipmentService;
import com.athoyinls.support.WebMvcTestConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminShipmentController.class)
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
class AdminShipmentControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ShipmentService shipmentService;

    @Test
    void ship_nonAdmin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/admin/orders/O123/ship")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void ship_admin_created_then_ok() throws Exception {
        ShipmentResponse response = new ShipmentResponse("O123", ShipmentStatus.SHIPPED, "C", "T1");
        org.mockito.Mockito.when(shipmentService.adminShip(org.mockito.ArgumentMatchers.eq("O123"), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new ShipmentService.ShipResult(true, response))
                .thenReturn(new ShipmentService.ShipResult(false, response));

        mockMvc.perform(post("/api/v1/admin/orders/O123/ship")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderNo").value("O123"));

        mockMvc.perform(post("/api/v1/admin/orders/O123/ship")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderNo").value("O123"));
    }

    @Test
    void ship_staffOrder_created_then_ok() throws Exception {
        ShipmentResponse response = new ShipmentResponse("O123", ShipmentStatus.SHIPPED, "C", "T1");
        org.mockito.Mockito.when(shipmentService.adminShip(org.mockito.ArgumentMatchers.eq("O123"), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new ShipmentService.ShipResult(true, response))
                .thenReturn(new ShipmentService.ShipResult(false, response));

        mockMvc.perform(post("/api/v1/admin/orders/O123/ship")
                        .with(jwt().jwt(j -> j.subject("2").claim("roles", List.of("ROLE_STAFF_ORDER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_ORDER"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderNo").value("O123"));

        mockMvc.perform(post("/api/v1/admin/orders/O123/ship")
                        .with(jwt().jwt(j -> j.subject("2").claim("roles", List.of("ROLE_STAFF_ORDER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_ORDER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderNo").value("O123"));
    }

    @Test
    void ship_unpaid_conflict_409() throws Exception {
        org.mockito.Mockito.when(shipmentService.adminShip(org.mockito.ArgumentMatchers.eq("O123"), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new ConflictException(ErrorCode.BIZ_ORDER_STATE_INVALID, "order state invalid"));

        mockMvc.perform(post("/api/v1/admin/orders/O123/ship")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BIZ_ORDER_STATE_INVALID"));
    }
}
