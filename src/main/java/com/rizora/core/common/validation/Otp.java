package com.rizora.core.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The six-digit code ABDM or UIDAI sent the citizen.
 * <p>
 * One rule, in one place — it used to be nine copies of the same regex under three slightly different
 * messages, which is how a caller ends up being told two different things about the same mistake.
 * <p>
 * <strong>Deliberately not applied to everything that happens to be six digits.</strong> A PIN code is also
 * {@code ^\d{6}$} and is not an OTP: if ABDM ever moves to a four-digit code, an annotation that had been
 * put on both would silently start rejecting valid addresses. The regex is a coincidence; the rule is not.
 * <p>
 * Null is valid, as with any {@link Pattern}. Whether the field is required is said with {@code @NotBlank}.
 */
@Documented
@Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the citizen")
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface Otp {

    String message() default "otp must be the 6-digit code sent to the citizen";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
