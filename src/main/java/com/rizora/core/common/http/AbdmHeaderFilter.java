package com.rizora.core.common.http;
import lombok.RequiredArgsConstructor;
import org.springframework.web.reactive.function.client.ClientRequest;
import com.rizora.core.config.properties.AbdmProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AbdmHeaderFilter {

    private final AbdmProperties abdmProperties;

    public ExchangeFilterFunction headers() {

        return (request, next) -> {

            String requestId = UUID.randomUUID().toString();
            String timestamp = DateTimeFormatter.ISO_INSTANT.format(Instant.now().atOffset(ZoneOffset.UTC));

            var updatedRequest = org.springframework.web.reactive.function.client.ClientRequest
                    .from(request)
                    .header("REQUEST-ID", requestId)
                    .header("TIMESTAMP", timestamp)
                    .header("X-CM-ID", abdmProperties.getCmId())
                    .build();

            return next.exchange(updatedRequest);
        };
    }
}