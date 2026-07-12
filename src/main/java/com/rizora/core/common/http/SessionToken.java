package com.rizora.core.common.http;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Binds the caller's ABDM session token from the {@code X-ABDM-Session-Token} header.
 * <p>
 * Every endpoint that reaches an authenticated ABDM API declares one of these:
 * <pre>{@code
 * public ApiResponse<JsonNode> sendOtp(@SessionToken String sessionToken,
 *                                      @Valid @RequestBody SendOtpRequest request)
 * }</pre>
 * Missing and blank tokens are rejected the same way for every endpoint by
 * {@link SessionTokenArgumentResolver}, so no controller repeats that check.
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface SessionToken {
}
