package com.ho.hoecommerce.reporting;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.admin.api.AdminReportingController;
import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
import com.ho.hoecommerce.reporting.api.dto.SalesReportItem;
import com.ho.hoecommerce.reporting.api.dto.SalesReportResponse;
import com.ho.hoecommerce.reporting.service.SalesReportService;
import com.ho.hoecommerce.support.WebMvcTestConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminReportingController.class)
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
class AdminReportingControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SalesReportService salesReportService;

    @Test
    void report_nonAdmin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/reports/sales")
                        .param("from", "2025-12-01")
                        .param("to", "2025-12-01")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void report_admin_ok() throws Exception {
        org.mockito.Mockito.when(salesReportService.report(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new SalesReportResponse(List.of(new SalesReportItem(LocalDate.parse("2025-12-01"), 1, BigDecimal.ONE))));

        mockMvc.perform(get("/api/v1/admin/reports/sales")
                        .param("from", "2025-12-01")
                        .param("to", "2025-12-01")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0].orderCount").value(1));
    }

    @Test
    void report_analyst_ok() throws Exception {
        org.mockito.Mockito.when(salesReportService.report(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new SalesReportResponse(List.of(new SalesReportItem(LocalDate.parse("2025-12-01"), 1, BigDecimal.ONE))));

        mockMvc.perform(get("/api/v1/admin/reports/sales")
                        .param("from", "2025-12-01")
                        .param("to", "2025-12-01")
                        .with(jwt().jwt(j -> j.subject("2").claim("roles", List.of("ROLE_ANALYST")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ANALYST"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0].orderCount").value(1));
    }
}

