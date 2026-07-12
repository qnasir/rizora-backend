package com.rizora.core.common.http;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@RequiredArgsConstructor
public class WebClientConfig {

    /**
     * WebClient buffers a whole response in memory and defaults to a 256KB ceiling, past which it
     * throws rather than truncating. JSON never comes close; the ABHA card is an image and could,
     * so the ceiling is raised to something a card cannot plausibly exceed.
     */
    private static final DataSize MAX_RESPONSE_SIZE = DataSize.ofMegabytes(10);

    private final AbdmHeaderFilter abdmHeaderFilter;

    @Bean
    public WebClient webClient() {

        return WebClient.builder()
                .filter(abdmHeaderFilter.headers())
                .codecs(codecs -> codecs
                        .defaultCodecs()
                        .maxInMemorySize((int) MAX_RESPONSE_SIZE.toBytes()))
                .build();
    }
}
