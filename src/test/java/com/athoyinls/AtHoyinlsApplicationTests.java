package com.athoyinls;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.notNullValue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.athoyinls.auth.api.AuthController;
import com.athoyinls.auth.api.dto.RegisterResponse;
import com.athoyinls.auth.service.AuthService;
import com.athoyinls.common.api.ApiExceptionHandler;
import com.athoyinls.common.api.ApiResponseAdvice;
import com.athoyinls.common.security.RestAccessDeniedHandler;
import com.athoyinls.common.security.RestAuthenticationEntryPoint;
import com.athoyinls.common.trace.TraceIdContext;
import com.athoyinls.common.trace.TraceIdFilter;
import com.athoyinls.config.JwtProperties;
import com.athoyinls.config.OpenApiConfig;
import com.athoyinls.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@WebMvcTest(controllers = AuthController.class)
@Import({
        SecurityConfig.class,
        OpenApiConfig.class,
        TraceIdFilter.class,
        ApiResponseAdvice.class,
        ApiExceptionHandler.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        AtHoyinlsApplicationTests.EnableWebSecurityForTest.class
})
class AtHoyinlsApplicationTests {

    @TestConfiguration
    @EnableWebSecurity
    static class EnableWebSecurityForTest {
    }

    @TestConfiguration
    static class TestProps {
        @Bean
        JwtProperties jwtProperties() {
            return new JwtProperties("athoyinls", 3600, "test-secret-test-secret-test-secret-32b");
        }

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockitoBean
    AuthService authService;

    @Test
    void register_ok_wrappedOnce() throws Exception {
        org.mockito.Mockito.when(authService.register(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new RegisterResponse(1L, "u@athoyinls.local", "u"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"u@athoyinls.local\",\"password\":\"Admin123!\",\"nickname\":\"u\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.email").value("u@athoyinls.local"));
    }

    @Test
    void register_validationError_notWrappedIntoOk() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BIZ_VALIDATION_FAILED"))
                .andExpect(jsonPath("$.data").value(notNullValue()))
                .andExpect(jsonPath("$.data.fieldErrors").isArray());
    }

    @Test
    void me_unauthorized_hasTraceIdAndHeader() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(TraceIdContext.HEADER))
                .andExpect(jsonPath("$.code").value("AUTH_401_UNAUTHORIZED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String headerTraceId = result.getResponse().getHeader(TraceIdContext.HEADER);
        org.junit.jupiter.api.Assertions.assertEquals(headerTraceId, json.get("traceId").asText());
    }

    @Test
    void admin_forbidden_hasTraceIdAndHeader() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/admin/anything")
                        .with(jwt().jwt(j -> j
                                .subject("1")
                                .claim("email", "u@athoyinls.local")
                                .claim("roles", List.of("ROLE_USER")))))
                .andExpect(status().isForbidden())
                .andExpect(header().exists(TraceIdContext.HEADER))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String headerTraceId = result.getResponse().getHeader(TraceIdContext.HEADER);
        org.junit.jupiter.api.Assertions.assertEquals(headerTraceId, json.get("traceId").asText());
    }

}
