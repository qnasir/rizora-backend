package com.rizora.core.modules.abdm.shared.encryption.source;

import java.time.Duration;

/**
 * Where ABDM's RSA public key comes from.
 * <p>
 * ABDM's certificate API is not reachable from our environment yet, so today the key is read
 * from a PEM we ship. Nothing above this interface knows that — switching to the live API is
 * {@code abdm.public-key.source=remote} and no code change.
 */
public interface AbdmPublicKeySource {

    /**
     * @param sessionToken the caller's ABDM token; ignored by sources that do not call ABDM
     * @return ABDM's public key, PEM encoded
     */
    String fetchPem(String sessionToken);

    /**
     * How long a key from this source may be reused. Lets the caching layer stay ignorant of
     * which source it is talking to — a bundled PEM cannot go stale, an API-fetched one can.
     */
    Duration cacheTtl();
}
