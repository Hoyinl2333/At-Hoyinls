package com.ho.hoecommerce.customer;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.admin.api.AdminCustomerController;
import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
import com.ho.hoecommerce.customer.api.dto.PageCustomerEvent;
import com.ho.hoecommerce.customer.api.dto.PageCustomerSummary;
import com.ho.hoecommerce.customer.service.AdminCustomerService;
import com.ho.hoecommerce.support.WebMvcTestConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminCustomerController.class)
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
class AdminCustomerControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AdminCustomerService adminCustomerService;

    @Test
    void listCustomers_analyst_ok() throws Exception {
        org.mockito.Mockito.when(adminCustomerService.list(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageCustomerSummary(List.of(), 1, 20, 0));

        mockMvc.perform(get("/api/v1/admin/customers")
                        .with(jwt().jwt(j -> j
                                        .subject("1")
                                        .claim("email", "analyst@hoe.com")
                                        .claim("roles", List.of("ROLE_ANALYST")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
    }

    @Test
    void listCustomers_staffCatalog_forbidden_403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/customers")
                        .with(jwt().jwt(j -> j
                                        .subject("2")
                                        .claim("email", "catalog@hoe.com")
                                        .claim("roles", List.of("ROLE_STAFF_CATALOG")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_CATALOG"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void events_analyst_ok() throws Exception {
        org.mockito.Mockito.when(adminCustomerService.events(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.anyInt(),
                        org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageCustomerEvent(List.of(), 1, 20, 0));

        mockMvc.perform(get("/api/v1/admin/customers/1/events")
                        .with(jwt().jwt(j -> j
                                        .subject("1")
                                        .claim("email", "analyst@hoe.com")
                                        .claim("roles", List.of("ROLE_ANALYST")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));
    }
}

