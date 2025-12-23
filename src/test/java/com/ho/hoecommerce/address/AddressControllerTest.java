package com.ho.hoecommerce.address;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.address.api.AddressController;
import com.ho.hoecommerce.address.api.dto.AddressListResponse;
import com.ho.hoecommerce.address.api.dto.AddressResponse;
import com.ho.hoecommerce.address.service.AddressService;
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

@WebMvcTest(controllers = AddressController.class)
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
class AddressControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AddressService addressService;

    @Test
    void list_unauthorized_401() throws Exception {
        mockMvc.perform(get("/api/v1/addresses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401_UNAUTHORIZED"));
    }

    @Test
    void create_ok_201() throws Exception {
        org.mockito.Mockito.when(addressService.create(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new AddressResponse(
                        1L,
                        "Zhang San",
                        "13800000000",
                        "Guangdong",
                        "Guangzhou",
                        "Tianhe",
                        "XX Road 1",
                        null,
                        true
                ));

        mockMvc.perform(post("/api/v1/addresses")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverName":"Zhang San",
                                  "receiverPhone":"13800000000",
                                  "province":"Guangdong",
                                  "city":"Guangzhou",
                                  "district":"Tianhe",
                                  "detail":"XX Road 1"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void list_ok_200() throws Exception {
        org.mockito.Mockito.when(addressService.list(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new AddressListResponse(List.of()));

        mockMvc.perform(get("/api/v1/addresses")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void update_validation_failed_400() throws Exception {
        mockMvc.perform(put("/api/v1/addresses/1")
                        .with(jwt().jwt(j -> j.subject("1").claim("email", "u@hoe.com").claim("roles", List.of("ROLE_USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BIZ_VALIDATION_FAILED"));
    }
}

