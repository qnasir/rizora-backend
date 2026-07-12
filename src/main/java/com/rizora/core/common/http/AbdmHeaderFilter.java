package com.rizora.core.common.http;

import com.rizora.core.config.properties.AbdmProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Stamps the headers ABDM demands on every request, so no gateway has to remember them.
 */
@Component
@RequiredArgsConstructor
public class AbdmHeaderFilter {

    /**
     * ABDM wants millisecond precision and a literal Z. {@code DateTimeFormatter.ISO_INSTANT}
     * emits whatever precision the clock has (micros on Linux/macOS), which their validator rejects.
     */
    private static final DateTimeFormatter ABDM_TIMESTAMP = DateTimeFormatter
            .ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            .withZone(ZoneOffset.UTC);

    private final AbdmProperties abdmProperties;

    public ExchangeFilterFunction headers() {

        return (request, next) -> {

            ClientRequest updatedRequest = ClientRequest
                    .from(request)
                    .header("REQUEST-ID", UUID.randomUUID().toString())
                    .header("TIMESTAMP", ABDM_TIMESTAMP.format(Instant.now()))
                    .header("X-CM-ID", abdmProperties.getCmId())
                    .build();

            return next.exchange(updatedRequest);
        };
    }
}
