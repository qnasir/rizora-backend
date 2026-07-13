package com.rizora.core.modules.abdm.m1.scanandshare.discovery.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * ABDM's two public discovery documents. Neither is authenticated.
 * <p>
 * <strong>{@code /certs} is not the certificate API Rizora already has, and the names are a trap.</strong>
 * <pre>
 *   GET /profile/public/certificate  (ABHA host)     the RSA key we ENCRYPT Aadhaar numbers and OTPs with
 *   GET /certs                       (gateway host)  the JWK set ABDM SIGNS its tokens with
 * </pre>
 * One is for keeping a citizen's data secret on the way to ABDM. The other is for checking that a JWT ABDM
 * handed you is really theirs. Neither will do the other's job, and reaching for the wrong one is an easy
 * mistake to make from the name alone.
 * <p>
 * Both calls here are unauthenticated — they are public documents, and ABDM's own samples send no bearer
 * token. The {@code X-CM-ID} header still goes, because it goes on everything the gateway serves.
 */
@Component
@RequiredArgsConstructor
public class AbdmGatewayDiscoveryGateway {

    private final AbdmClient abdmClient;

    /**
     * ABDM's <strong>signing</strong> keys — the JWK set their JWTs are verified against.
     * <p>
     * Use this to check a token ABDM gave you. Do <em>not</em> use it to encrypt anything: the key that
     * seals an Aadhaar number lives on the ABHA host, under {@code /profile/public/certificate}, and is
     * served by {@code /api/v1/certificate/public-key}.
     */
    public JsonNode certs() {

        return abdmClient.get(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.CERTS,
                AbdmTokens.none(),
                JsonNode.class
        );
    }

    /** The OIDC discovery document — where ABDM says what its own endpoints are. */
    public JsonNode openidConfiguration() {

        return abdmClient.get(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.OPENID_CONFIGURATION,
                AbdmTokens.none(),
                JsonNode.class
        );
    }
}
