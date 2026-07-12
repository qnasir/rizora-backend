package com.rizora.core.modules.abdm.m1.sessionandcert.dto.response;

/**
 * @param publicKey      ABDM's RSA public key, PEM encoded
 * @param algorithm      key algorithm
 * @param transformation cipher transformation ABDM expects, so a hospital that wants to encrypt
 *                       on its own side does not have to guess it
 */
public record PublicKeyResponse(String publicKey, String algorithm, String transformation) {
}
