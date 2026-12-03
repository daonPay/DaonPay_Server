package com.daon.daonpay.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Provides the Jackson 3 mapper used by the security error-response writer.
 *
 * <p>Spring Boot 4 uses Jackson 3 while the JWT dependency still brings
 * Jackson 2 for its own runtime support. Defining the application mapper
 * explicitly keeps those two types from being confused during injection.</p>
 */
@Configuration
public class JacksonConfig {

    @Bean
    ObjectMapper objectMapper() {
        return JsonMapper.builder().build();
    }
}
