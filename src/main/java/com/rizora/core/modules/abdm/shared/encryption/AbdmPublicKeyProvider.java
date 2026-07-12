package com.rizora.core.modules.abdm.shared.encryption;

import com.rizora.core.common.crypto.RsaPublicKeyParser;
import com.rizora.core.modules.abdm.shared.encryption.source.AbdmPublicKeySource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.PublicKey;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Parses ABDM's public key once and holds it in memory, so an OTP request never pays for
 * reading a PEM or a certificate round trip.
 * <p>
 * The key is ABDM's, not a caller's secret, so one process-wide cache serves every hospital.
 * Where the key comes from is the {@link AbdmPublicKeySource}'s problem, not this class's.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AbdmPublicKeyProvider {

    private final AbdmPublicKeySource abdmPublicKeySource;
    private final RsaPublicKeyParser rsaPublicKeyParser;

    private final AtomicReference<CachedKey> cache = new AtomicReference<>();

    public PublicKey publicKey(String sessionToken) {
        return cached(sessionToken).key();
    }

    public String publicKeyPem(String sessionToken) {
        return cached(sessionToken).pem();
    }

    /** Drops the cached key so the next call re-reads it — used when ABDM rotates the key. */
    public void invalidate() {
        log.info("Discarding the cached ABDM public key");
        cache.set(null);
    }

    private CachedKey cached(String sessionToken) {

        CachedKey current = cache.get();

        if (current != null && current.isLive()) {
            return current;
        }

        synchronized (this) {
            // Another thread may have refreshed it while we waited on the lock.
            CachedKey refreshed = cache.get();

            if (refreshed != null && refreshed.isLive()) {
                return refreshed;
            }

            String pem = abdmPublicKeySource.fetchPem(sessionToken);
            PublicKey key = rsaPublicKeyParser.parse(pem);

            CachedKey loaded = new CachedKey(
                    key,
                    pem,
                    Instant.now().plus(abdmPublicKeySource.cacheTtl())
            );

            cache.set(loaded);

            return loaded;
        }
    }

    private record CachedKey(PublicKey key, String pem, Instant expiresAt) {

        boolean isLive() {
            return Instant.now().isBefore(expiresAt);
        }
    }
}
