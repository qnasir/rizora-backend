package com.rizora.core.modules.abdm.shared.encryption.source;

import com.rizora.core.config.properties.AbdmProperties;
import com.rizora.core.modules.abdm.shared.encryption.AbdmCertificateGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Fetches the key from ABDM's certificate API. Enable with {@code abdm.public-key.source=remote}
 * once that endpoint is reachable — {@link com.rizora.core.modules.abdm.shared.encryption.AbdmPublicKeyProvider}
 * already caches the result, so nothing else has to change.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "abdm.public-key.source", havingValue = "remote")
public class RemoteAbdmPublicKeySource implements AbdmPublicKeySource {

    private final AbdmCertificateGateway abdmCertificateGateway;
    private final AbdmProperties abdmProperties;

    @Override
    public String fetchPem(String sessionToken) {
        return abdmCertificateGateway.fetchPublicKeyPem(sessionToken);
    }

    /** ABDM can rotate the key, so a fetched one is only good for as long as we are told. */
    @Override
    public Duration cacheTtl() {
        return abdmProperties.getPublicKey().getCacheTtl();
    }
}
