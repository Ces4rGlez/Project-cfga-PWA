package com.proyecto.servicios.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Configuration
public class MailConfig {

    @Value("${brevo.api.key:}")
    private String brevoApiKey;

    @Bean(name = "brevoRestTemplate")
    public RestTemplate brevoRestTemplate() {
        log.info("Brevo HTTP API configurado (apiKey presente: {})", !brevoApiKey.isBlank());
        return new RestTemplate();
    }
}
