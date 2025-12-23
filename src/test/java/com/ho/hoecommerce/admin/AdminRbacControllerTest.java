package com.ho.hoecommerce.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.admin.api.AdminRbacController;
import com.ho.hoecommerce.admin.api.dto.AdminUserListResponse;
import com.ho.hoecommerce.admin.api.dto.AdminUserSummary;
import com.ho.hoecommerce.admin.api.dto.RoleListResponse;
import com.ho.hoecommerce.admin.service.AdminRbacService;
import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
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

@WebMvcTest(controllers = AdminRbacController.class)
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
class AdminRbacControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AdminRbacService adminRbacService;

    @Test
    void roles_staff_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/roles")
                        .with(jwt().jwt(j -> j.subject("2").claim("roles", List.of("ROLE_STAFF_ORDER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_ORDER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void roles_admin_ok() throws Exception {
        org.mockito.Mockito.when(adminRbacService.listRoles())
                .thenReturn(new RoleListResponse(List.of("ROLE_USER")));

        mockMvc.perform(get("/api/v1/admin/roles")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0]").value("ROLE_USER"));
    }

    @Test
    void users_admin_ok() throws Exception {
        org.mockito.Mockito.when(adminRbacService.listUsers(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new AdminUserListResponse(List.of(new AdminUserSummary(1L, "u@hoe.com", List.of("ROLE_USER")))));

        mockMvc.perform(get("/api/v1/admin/users")
                        .with(jwt().jwt(j -> j.subject("1").claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0].email").value("u@hoe.com"));
    }

    @Test
    void updateRoles_staff_forbidden() throws Exception {
        mockMvc.perform(put("/api/v1/admin/users/1/roles")
                        .with(jwt().jwt(j -> j.subject("2").claim("roles", List.of("ROLE_STAFF_CATALOG")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_CATALOG")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"ROLE_USER\"]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }
}

