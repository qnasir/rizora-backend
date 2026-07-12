package com.rizora.core.common.exception;

import lombok.Getter;

/**
 * A request that is well-formed but wrong — a rule annotations cannot express, such as an
 * identifierValue whose shape depends on the identifierType next to it.
 * <p>
 * Surfaces as the same {@code VALIDATION_ERROR} a bean-validation failure does, so a caller sees
 * one error shape no matter which of the two caught it.
 */
@Getter
public class InvalidRequestException extends RuntimeException {

    private final String field;

    public InvalidRequestException(String field, String message) {
        super(message);
        this.field = field;
    }
}
