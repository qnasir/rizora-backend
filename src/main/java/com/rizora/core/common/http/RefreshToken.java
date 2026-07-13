package com.rizora.core.common.http;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Binds the citizen's refresh token from the {@code X-ABHA-Refresh-Token} header.
 * <p>
 * The fourth JWT, and the fourth thing that looks like the other three. ABDM hands it back beside the
 * citizen's ABHA token when they log in — {@code refreshToken} in the response, where the ABHA token is
 * {@code token}.
 * <p>
 * <strong>It is not a credential for acting on a citizen's behalf.</strong> Exactly one API takes it: the
 * token refresh. And that API takes <em>no</em> {@link AbhaToken}, because a refresh is what you reach for
 * once the ABHA token has expired — asking for it would defeat the endpoint.
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface RefreshToken {
}
