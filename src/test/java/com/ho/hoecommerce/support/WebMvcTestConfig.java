package com.ho.hoecommerce.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ho.hoecommerce.config.JwtProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@TestConfiguration
@EnableWebSecurity
public class WebMvcTestConfig {
    @Bean
    public JwtProperties jwtProperties() {
        return new JwtProperties("hoecommerce", 3600, "test-secret-test-secret-test-secret-32b");
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}

