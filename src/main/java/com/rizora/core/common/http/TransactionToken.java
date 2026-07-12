package com.rizora.core.common.http;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Binds the login-in-progress token from the {@code X-ABDM-Transaction-Token} header.
 * <p>
 * Distinct from {@link AbhaToken}, and the distinction is easy to miss: ABDM returns both in a field
 * called {@code token} and both are JWTs. A transaction token says <em>an OTP was answered</em>; an ABHA
 * token says <em>this is the citizen</em>. In the mobile flow the first only becomes the second once the
 * caller has said which ABHA they meant, because a mobile number can belong to several.
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface TransactionToken {
}
