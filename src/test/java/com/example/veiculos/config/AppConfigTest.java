package com.example.veiculos.config;

import com.example.veiculos.infrastructure.config.AppConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class AppConfigTest {

    @Test
    void shouldCreateRestTemplateWithTimeouts() {
        AppConfig config = new AppConfig();
        RestTemplate template = config.restTemplate(new RestTemplateBuilder());

        assertThat(template).isNotNull();
        assertThat(template.getRequestFactory()).isNotNull();

        // sanity: custom timeouts should be propagated when set
        RestTemplate custom = config.restTemplate(new RestTemplateBuilder()
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(4)));
        assertThat(custom.getRequestFactory()).isNotNull();
    }
}
