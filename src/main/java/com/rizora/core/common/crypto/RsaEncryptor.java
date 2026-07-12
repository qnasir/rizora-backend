package com.rizora.core.common.crypto;

import com.rizora.core.common.exception.AbdmEncryptionException;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.util.Base64;

/**
 * RSA-OAEP encryption in the exact shape ABDM expects for Aadhaar numbers, mobile numbers
 * and OTPs: 2048-bit key, {@code RSA/ECB/OAEPWithSHA-1AndMGF1Padding}, Base64-encoded output.
 */
@Component
public class RsaEncryptor {

    /**
     * ABDM's "legacy" transformation. SHA-1 is the digest <em>and</em> the MGF1 digest here, which
     * is what Java's default OAEP parameters already give us — so no OAEPParameterSpec is needed.
     * (That is only a trap for the SHA-256 variant, where Java silently keeps MGF1 on SHA-1.)
     */
    public static final String TRANSFORMATION = "RSA/ECB/OAEPWithSHA-1AndMGF1Padding";

    public String encrypt(String plainText, PublicKey publicKey) {

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);

            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(encrypted);

        } catch (GeneralSecurityException ex) {
            throw new AbdmEncryptionException("Failed to encrypt value with ABDM's public key", ex);
        }
    }
}
