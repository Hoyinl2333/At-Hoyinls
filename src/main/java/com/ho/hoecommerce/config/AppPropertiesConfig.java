package com.ho.hoecommerce.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        JwtProperties.class,
        SeedProperties.class,
        OutboxProperties.class,
        AppProperties.class,
        MailFromProperties.class
})
public class AppPropertiesConfig {
}
