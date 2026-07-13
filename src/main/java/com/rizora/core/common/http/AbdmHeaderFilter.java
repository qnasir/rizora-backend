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
 * <p>
 * <strong>Every request, every host.</strong> {@code X-CM-ID} names the Consent Manager environment
 * ({@code sbx} in sandbox) and is what most of ABDM's samples send; the Facility host's sample does not,
 * but an extra header there is far cheaper to be wrong about than a missing one on the gateway — and
 * keeping this filter host-blind is what stops a new gateway from silently forgetting it.
 * <p>
 * Because it all happens here, {@link AbdmClient} has only tokens to think about. Do not add these three
 * there as well: they would be sent twice.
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
