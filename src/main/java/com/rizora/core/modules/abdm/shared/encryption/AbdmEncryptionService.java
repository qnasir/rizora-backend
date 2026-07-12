package com.rizora.core.modules.abdm.shared.encryption;

import com.rizora.core.common.crypto.RsaEncryptor;
import com.rizora.core.common.exception.AbdmEncryptionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Encrypts the values ABDM requires in ciphertext — Aadhaar numbers, mobile numbers, OTPs.
 * <p>
 * Every M1 endpoint that sends a sensitive value goes through here, so the transformation and
 * the key lifecycle are decided once rather than per endpoint.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbdmEncryptionService {

    private final AbdmPublicKeyProvider abdmPublicKeyProvider;
    private final RsaEncryptor rsaEncryptor;

    /**
     * @param value        plaintext to encrypt — an Aadhaar number, mobile number or OTP
     * @param sessionToken caller's ABDM token, needed only when the public key is not cached
     */
    public String encrypt(String value, String sessionToken) {

        if (!StringUtils.hasText(value)) {
            throw new AbdmEncryptionException("Cannot encrypt an empty value");
        }

        try {
            return rsaEncryptor.encrypt(value, abdmPublicKeyProvider.publicKey(sessionToken));

        } catch (AbdmEncryptionException ex) {
            // A cached key that stops working is almost always a rotated key: drop it and retry once.
            log.warn("Encryption failed with the cached ABDM key, refetching it and retrying once", ex);
            abdmPublicKeyProvider.invalidate();

            return rsaEncryptor.encrypt(value, abdmPublicKeyProvider.publicKey(sessionToken));
        }
    }
}
