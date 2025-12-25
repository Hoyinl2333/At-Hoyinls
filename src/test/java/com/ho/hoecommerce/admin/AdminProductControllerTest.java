package com.ho.hoecommerce.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.admin.api.AdminProductController;
import com.ho.hoecommerce.catalog.service.AdminProductService;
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

@WebMvcTest(controllers = AdminProductController.class)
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
class AdminProductControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AdminProductService adminProductService;

    @Test
    void createProduct_nonAdmin_forbidden() throws Exception {
        mockMvc.perform(post("/api/v1/admin/products")
                        .with(jwt().jwt(j -> j
                                .subject("1")
                                .claim("email", "u@hoe.com")
                                .claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p\",\"price\":1,\"stock\":1,\"status\":\"ON_SALE\",\"tags\":[]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));
    }

    @Test
    void createProduct_admin_created() throws Exception {
        mockMvc.perform(post("/api/v1/admin/products")
                        .with(jwt().jwt(j -> j
                                .subject("1")
                                .claim("email", "admin@hoe.com")
                                .claim("roles", List.of("ROLE_ADMIN")))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p\",\"price\":1,\"stock\":1,\"status\":\"ON_SALE\",\"tags\":[]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"));
    }

    @Test
    void createProduct_staffCatalog_created() throws Exception {
        mockMvc.perform(post("/api/v1/admin/products")
                        .with(jwt().jwt(j -> j
                                .subject("2")
                                .claim("email", "catalog@hoe.com")
                                .claim("roles", List.of("ROLE_STAFF_CATALOG")))
                                .authorities(new SimpleGrantedAuthority("ROLE_STAFF_CATALOG")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p\",\"price\":1,\"stock\":1,\"status\":\"ON_SALE\",\"tags\":[]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"));
    }
}
