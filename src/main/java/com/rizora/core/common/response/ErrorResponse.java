package com.rizora.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * @param code    stable machine-readable code hospitals can branch on
 * @param message human-readable summary
 * @param details whatever ABDM sent back, verbatim — we never swallow their diagnostics
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, Object details) {

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, null);
    }
}
