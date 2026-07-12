package com.rizora.core.common.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Proves we produce ciphertext ABDM can actually decrypt: we encrypt with the public key and
 * decrypt with the matching private key using the same transformation ABDM documents.
 * If the padding were wrong, this round trip would fail here instead of as an opaque
 * ABDM rejection in production.
 */
class RsaEncryptorTest {

    private final RsaEncryptor rsaEncryptor = new RsaEncryptor();
    private final RsaPublicKeyParser rsaPublicKeyParser = new RsaPublicKeyParser();

    @Test
    void encryptedAadhaarShouldDecryptBackWithThePrivateKey() throws Exception {

        KeyPair keyPair = keyPair();
        String aadhaar = "999999999999";

        String encrypted = rsaEncryptor.encrypt(aadhaar, keyPair.getPublic());

        assertEquals(aadhaar, decrypt(encrypted, keyPair));
    }

    @Test
    void oaepShouldProduceDifferentCiphertextForTheSameInput() throws Exception {

        KeyPair keyPair = keyPair();

        String first = rsaEncryptor.encrypt("123456", keyPair.getPublic());
        String second = rsaEncryptor.encrypt("123456", keyPair.getPublic());

        // OAEP is randomised — identical ciphertext would mean we fell back to raw/PKCS1 padding.
        assertNotEquals(first, second);
        assertEquals("123456", decrypt(first, keyPair));
        assertEquals("123456", decrypt(second, keyPair));
    }

    @Test
    void shouldEncryptWithAKeyParsedFromPemJustAsAbdmSendsIt() throws Exception {

        KeyPair keyPair = keyPair();
        String pem = toPem(keyPair);

        String encrypted = rsaEncryptor.encrypt("999999999999", rsaPublicKeyParser.parse(pem));

        assertEquals("999999999999", decrypt(encrypted, keyPair));
    }

    private KeyPair keyPair() throws Exception {

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        return generator.generateKeyPair();
    }

    private String toPem(KeyPair keyPair) {

        String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8))
                .encodeToString(keyPair.getPublic().getEncoded());

        return "-----BEGIN PUBLIC KEY-----\n" + base64 + "\n-----END PUBLIC KEY-----";
    }

    private String decrypt(String base64Ciphertext, KeyPair keyPair) throws Exception {

        Cipher cipher = Cipher.getInstance(RsaEncryptor.TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, keyPair.getPrivate());

        byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(base64Ciphertext));

        return new String(decrypted, StandardCharsets.UTF_8);
    }
}
