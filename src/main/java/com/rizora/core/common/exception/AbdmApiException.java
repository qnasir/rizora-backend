package com.rizora.core.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

/**
 * Thrown when ABDM answers with a non-2xx status. Carries ABDM's raw body so the
 * error handler can pass their diagnostics straight back to the hospital.
 */
@Getter
public class AbdmApiException extends RuntimeException {

    private final HttpStatusCode status;
    private final String rawBody;

    public AbdmApiException(HttpStatusCode status, String rawBody) {
        super("ABDM responded with status " + status.value());
        this.status = status;
        this.rawBody = rawBody;
    }
}
