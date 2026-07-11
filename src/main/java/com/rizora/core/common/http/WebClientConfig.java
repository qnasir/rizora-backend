package com.rizora.core.common.http;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@RequiredArgsConstructor
public class WebClientConfig {

    private final AbdmHeaderFilter abdmHeaderFilter;

    @Bean
    public WebClient webClient() {

        return WebClient.builder()
                .filter(abdmHeaderFilter.headers())
                .build();
    }

}