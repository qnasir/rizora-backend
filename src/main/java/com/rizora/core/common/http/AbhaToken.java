package com.rizora.core.common.http;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Binds the citizen's ABHA token from the {@code X-ABHA-Token} header.
 * <p>
 * Distinct from {@link SessionToken}, which identifies the integrator. An endpoint that acts on a
 * citizen's own profile declares both:
 * <pre>{@code
 * public ApiResponse<JsonNode> sendEmailVerificationLink(@SessionToken String sessionToken,
 *                                                        @AbhaToken String abhaToken,
 *                                                        @Valid @RequestBody ... request)
 * }</pre>
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface AbhaToken {
}
