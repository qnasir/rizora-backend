package com.rizora.core.common.exception;

/**
 * Thrown when we cannot fetch, parse, or use ABDM's public key to encrypt a value.
 * Always our side of the wire — never a rejection by ABDM.
 */
public class AbdmEncryptionException extends RuntimeException {

    public AbdmEncryptionException(String message) {
        super(message);
    }

    public AbdmEncryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
