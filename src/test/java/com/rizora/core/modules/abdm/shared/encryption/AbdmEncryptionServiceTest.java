package com.rizora.core.modules.abdm.shared.encryption;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wires the real bundled PEM through the real encryption path — proving the key we ship
 * actually loads and produces ciphertext of the size ABDM's key implies. We cannot decrypt
 * it back (ABDM holds the private key), so the checks are on shape, not on a round trip;
 * {@link com.rizora.core.common.crypto.RsaEncryptorTest} covers correctness of the padding.
 */
@SpringBootTest
@ActiveProfiles("local")
class AbdmEncryptionServiceTest {

    /** A 4096-bit RSA key always emits exactly 512 bytes of ciphertext. */
    private static final int EXPECTED_CIPHERTEXT_BYTES = 512;

    private static final String ANY_TOKEN = "not-used-by-the-local-key-source";

    @Autowired
    private AbdmEncryptionService abdmEncryptionService;

    @Autowired
    private AbdmPublicKeyProvider abdmPublicKeyProvider;

    @Test
    void shouldEncryptAnAadhaarNumberWithTheBundledKey() {

        String encrypted = abdmEncryptionService.encrypt("999999999999", ANY_TOKEN);

        assertEquals(EXPECTED_CIPHERTEXT_BYTES, Base64.getDecoder().decode(encrypted).length);
    }

    @Test
    void shouldEncryptAnOtpWithTheBundledKey() {

        String encrypted = abdmEncryptionService.encrypt("123456", ANY_TOKEN);

        assertEquals(EXPECTED_CIPHERTEXT_BYTES, Base64.getDecoder().decode(encrypted).length);
        assertNotEquals("123456", encrypted);
    }

    @Test
    void shouldServeTheBundledPemAndSurviveAnInvalidation() {

        String pem = abdmPublicKeyProvider.publicKeyPem(ANY_TOKEN);
        assertTrue(pem.contains("BEGIN PUBLIC KEY"));

        abdmPublicKeyProvider.invalidate();

        assertEquals(pem, abdmPublicKeyProvider.publicKeyPem(ANY_TOKEN));
    }
}
