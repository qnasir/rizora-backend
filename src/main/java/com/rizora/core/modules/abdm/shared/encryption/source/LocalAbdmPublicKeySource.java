package com.rizora.core.modules.abdm.shared.encryption.source;

import com.rizora.core.common.exception.AbdmEncryptionException;
import com.rizora.core.config.properties.AbdmProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Reads the key from a PEM on disk / classpath. Active while ABDM's certificate API is
 * unreachable — see {@code abdm.public-key.source}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "abdm.public-key.source", havingValue = "local", matchIfMissing = true)
public class LocalAbdmPublicKeySource implements AbdmPublicKeySource {

    private final AbdmProperties abdmProperties;
    private final ResourceLoader resourceLoader;

    @Override
    public String fetchPem(String sessionToken) {

        String location = abdmProperties.getPublicKey().getLocation();
        Resource resource = resourceLoader.getResource(location);

        if (!resource.exists()) {
            throw new AbdmEncryptionException("No ABDM public key found at " + location);
        }

        try (InputStream inputStream = resource.getInputStream()) {

            log.info("Loading the ABDM public key from {}", location);

            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

        } catch (IOException ex) {
            throw new AbdmEncryptionException("Could not read the ABDM public key at " + location, ex);
        }
    }

    /**
     * A PEM we ship cannot change under us, so read it once and keep it for the life of the
     * process. Bounded rather than {@code ChronoUnit.FOREVER}, whose duration overflows an Instant.
     */
    @Override
    public Duration cacheTtl() {
        return Duration.ofDays(3650);
    }
}
