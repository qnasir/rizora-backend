package com.rizora.core.modules.abdm.shared.encryption;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.exception.AbdmEncryptionException;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AbdmCertificateGateway {

    /**
     * ABDM has wrapped the key under different names across versions and environments, and
     * sometimes returns bare PEM with no JSON at all. Checking a few names costs nothing and
     * means a rename on their side is a one-line change here instead of an outage.
     */
    private static final String[] PUBLIC_KEY_FIELDS = {"publicKey", "certificate", "key"};

    private final AbdmClient abdmClient;
    private final ObjectMapper objectMapper;

    /** Fetches ABDM's public key as PEM text. Costs a round trip — go through the cache, not here. */
    public String fetchPublicKeyPem(String sessionToken) {

        String body = abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PUBLIC_CERTIFICATE,
                AbdmTokens.session(sessionToken),
                String.class
        );

        return extractPem(body);
    }

    private String extractPem(String body) {

        if (body == null || body.isBlank()) {
            throw new AbdmEncryptionException("ABDM returned an empty certificate response");
        }

        String trimmed = body.trim();

        if (!trimmed.startsWith("{")) {
            return trimmed;
        }

        try {
            JsonNode root = objectMapper.readTree(trimmed);

            for (String field : PUBLIC_KEY_FIELDS) {
                JsonNode value = root.get(field);

                if (value != null && value.isTextual() && !value.asText().isBlank()) {
                    return value.asText();
                }
            }
        } catch (JsonProcessingException ex) {
            throw new AbdmEncryptionException("ABDM's certificate response was not readable", ex);
        }

        throw new AbdmEncryptionException(
                "ABDM's certificate response did not contain a public key in any known field"
        );
    }
}
